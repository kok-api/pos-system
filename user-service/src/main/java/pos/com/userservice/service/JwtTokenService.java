package pos.com.userservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import pos.com.userservice.config.JwtProperties;
import pos.com.userservice.constant.UserServiceConstant;
import pos.com.userservice.entity.RefreshTokenEntity;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.repository.RefreshTokenRepository;
import pos.com.userservice.util.TokenHashing;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int REFRESH_TOKEN_BYTES = 64;

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;
    private final RefreshTokenRepository refreshTokenRepository;

    public IssuedTokens issueTokens(UserEntity user, List<String> roles, List<String> permissions) {
        Instant now = Instant.now();
        Instant accessExpiresAt = now.plus(properties.getAccessTokenTtl());
        Instant refreshExpiresAt = now.plus(properties.getRefreshTokenTtl());

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.getIssuer())
                .subject(user.getEmail())
                .audience(List.of(properties.getAudience()))
                .issuedAt(now)
                .notBefore(now)
                .expiresAt(accessExpiresAt)
                .claim(UserServiceConstant.Claim.JWT_ID, UUID.randomUUID().toString())
                .claim(UserServiceConstant.Claim.TOKEN_TYPE, UserServiceConstant.ACCESS_TOKEN_TYPE)
                .claim(UserServiceConstant.Claim.USER_ID, user.getId().toString())
                .claim(UserServiceConstant.Claim.ROLES, List.copyOf(roles))
                .claim(UserServiceConstant.Claim.PERMISSIONS, List.copyOf(permissions))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256)
                .type(UserServiceConstant.JWT_HEADER_TYPE)
                .build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        String rawRefreshToken = generateRefreshToken();
        RefreshTokenEntity refreshToken = new RefreshTokenEntity();
        refreshToken.setUserId(user.getId());
        refreshToken.setTokenHash(TokenHashing.sha256(rawRefreshToken));
        refreshToken.setExpiresAt(toLocalDateTime(refreshExpiresAt));
        refreshTokenRepository.save(refreshToken);

        return new IssuedTokens(
                accessToken,
                toLocalDateTime(accessExpiresAt),
                rawRefreshToken,
                toLocalDateTime(refreshExpiresAt)
        );
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private LocalDateTime toLocalDateTime(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    public record IssuedTokens(
            String accessToken,
            LocalDateTime accessTokenExpiresAt,
            String refreshToken,
            LocalDateTime refreshTokenExpiresAt
    ) {
    }
}
