package pos.com.userservice.service;

import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.ConflictException;
import pos.com.common.exception.httpstatus.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pos.com.userservice.config.AuthenticationProperties;
import pos.com.userservice.constant.UserServiceConstant;
import pos.com.userservice.dto.LoginRequest;
import pos.com.userservice.dto.RefreshTokenRequest;
import pos.com.userservice.dto.RegisterRequest;
import pos.com.userservice.dto.TokenResponse;
import pos.com.userservice.entity.RefreshTokenEntity;
import pos.com.userservice.entity.RoleEntity;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.mapper.UserMapper;
import pos.com.userservice.repository.RefreshTokenRepository;
import pos.com.userservice.repository.RoleRepository;
import pos.com.userservice.repository.UserRepository;
import pos.com.userservice.util.TokenHashing;
import pos.com.common.service.BaseService;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Issues, refreshes and revokes the JWT access/refresh token pairs that every
 * other service's security filter (see api-gateway's JwtAuthenticationFilter)
 * ultimately trusts.
 */
@Service
@Transactional(readOnly = true)
public class AuthTokenService extends BaseService {

    /** Reduces username-enumeration timing differences when the email does not exist. */
    private static final String DUMMY_BCRYPT_HASH =
            "$2a$12$YQdPZlrU5Qz6wGWk9YLf5.FKDnqH3bY2ajbQdVlN5xOeHwdVQAb4S";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final LoginAttemptRecorder loginAttemptRecorder;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationProperties authenticationProperties;
    private final JwtTokenService jwtTokenService;
    private final UserVerificationService userVerificationService;
    private final UserMapper userMapper;

    public AuthTokenService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            LoginAttemptRecorder loginAttemptRecorder,
            PasswordEncoder passwordEncoder,
            AuthenticationProperties authenticationProperties,
            JwtTokenService jwtTokenService,
            UserVerificationService userVerificationService,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.loginAttemptRecorder = loginAttemptRecorder;
        this.passwordEncoder = passwordEncoder;
        this.authenticationProperties = authenticationProperties;
        this.jwtTokenService = jwtTokenService;
        this.userVerificationService = userVerificationService;
        this.userMapper = userMapper;
    }

    @Transactional
    public StructureRS register(RegisterRequest request) {
        PasswordLength.requireSupported(request.password());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException(MessageConstant.User.EMAIL_ALREADY_EXISTS);
        }

        RoleEntity defaultRole = roleRepository.findByCodeIgnoreCase(UserServiceConstant.DEFAULT_ROLE_CODE)
                .filter(role -> !role.isDeleted())
                .orElseThrow(() -> new IllegalStateException(
                        "Default role '" + UserServiceConstant.DEFAULT_ROLE_CODE + "' is not seeded"
                ));

        UserEntity user = new UserEntity();
        userMapper.applyRegistrationProfile(request, user);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(defaultRole);
        user.setVerifyUser(false);

        UserEntity saved = userRepository.save(user);
        userVerificationService.requestVerificationCode(saved.getEmail());

        return response(HttpStatus.CREATED, MessageConstant.User.CREATED, saved.getId());
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public StructureRS login(LoginRequest request, HttpServletRequest servletRequest) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String clientIp = servletRequest.getRemoteAddr();
        Optional<UserEntity> optionalUser = userRepository.findByEmailIgnoreCase(email)
                .filter(candidate -> !candidate.isDeleted());

        if (optionalUser.isEmpty()) {
            passwordEncoder.matches(request.password(), DUMMY_BCRYPT_HASH);
            loginAttemptRecorder.recordFailure(null, email, clientIp, UserServiceConstant.FailureReason.BAD_CREDENTIALS);
            throw new UnauthorizedException(MessageConstant.Authentication.INVALID_CREDENTIALS);
        }

        UserEntity user = optionalUser.get();

        if (user.isLocked()) {
            loginAttemptRecorder.recordFailure(user.getId(), email, clientIp,
                    UserServiceConstant.FailureReason.ACCOUNT_LOCKED);
            throw new UnauthorizedException(MessageConstant.Authentication.ACCOUNT_LOCKED);
        }

        if (!user.isVerifyUser()) {
            loginAttemptRecorder.recordFailure(user.getId(), email, clientIp,
                    UserServiceConstant.FailureReason.ACCOUNT_NOT_VERIFIED);
            throw new UnauthorizedException(MessageConstant.UserVerification.ACCOUNT_NOT_VERIFIED);
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            user.registerFailedLogin(
                    authenticationProperties.getMaximumFailedAttempts(),
                    authenticationProperties.getLockDuration()
            );
            userRepository.save(user);
            loginAttemptRecorder.recordFailure(user.getId(), email, clientIp,
                    UserServiceConstant.FailureReason.BAD_CREDENTIALS);
            throw new UnauthorizedException(MessageConstant.Authentication.INVALID_CREDENTIALS);
        }

        user.registerSuccessfulLogin();
        userRepository.save(user);
        loginAttemptRecorder.recordSuccess(user.getId(), email, clientIp);

        TokenResponse tokens = issueTokensFor(user);
        return response(HttpStatus.OK, MessageConstant.Authentication.LOGIN_SUCCESS, tokens);
    }

    @Transactional
    public StructureRS refresh(RefreshTokenRequest request) {
        String tokenHash = TokenHashing.sha256(request.refreshToken().trim());
        RefreshTokenEntity current = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(this::invalidRefreshToken);

        if (!current.isValid()) {
            throw invalidRefreshToken();
        }

        UserEntity user = userRepository.findById(current.getUserId())
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(this::invalidRefreshToken);

        current.revoke();
        refreshTokenRepository.save(current);

        TokenResponse tokens = issueTokensFor(user);
        return response(HttpStatus.OK, MessageConstant.Authentication.REFRESH_SUCCESS, tokens);
    }

    @Transactional
    public StructureRS logout(RefreshTokenRequest request) {
        String tokenHash = TokenHashing.sha256(request.refreshToken().trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.revoke();
                refreshTokenRepository.save(token);
            }
        });
        return response(HttpStatus.OK, MessageConstant.Authentication.LOGOUT_SUCCESS, null);
    }

    private TokenResponse issueTokensFor(UserEntity user) {
        RoleEntity role = user.getRole();
        if (role != null && role.isDeleted()) {
            role = null;
        }
        List<String> roles = role == null ? List.of() : List.of(role.getCode());
        List<String> permissions = role == null ? List.of() : role.getPermissions().stream()
                .filter(permission -> !permission.isDeleted())
                .map(permission -> permission.getCode())
                .distinct()
                .sorted()
                .toList();
        JwtTokenService.IssuedTokens tokens = jwtTokenService.issueTokens(user, roles, permissions);
        return new TokenResponse(
                UserServiceConstant.TOKEN_TYPE_BEARER,
                tokens.accessToken(),
                tokens.accessTokenExpiresAt(),
                tokens.refreshToken(),
                tokens.refreshTokenExpiresAt(),
                user.getId(),
                user.getEmail(),
                roles,
                permissions
        );
    }

    private UnauthorizedException invalidRefreshToken() {
        return new UnauthorizedException(MessageConstant.Authentication.REFRESH_TOKEN_INVALID_OR_EXPIRED);
    }

}
