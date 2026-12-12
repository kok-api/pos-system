package pos.com.userservice.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import pos.com.common.constant.MessageConstant;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import pos.com.userservice.config.OpenApiConfig;
import pos.com.userservice.constant.UserServiceConstant;
import pos.com.userservice.dto.CurrentUserResponse;
import pos.com.userservice.dto.LoginRequest;
import pos.com.userservice.dto.RefreshTokenRequest;
import pos.com.userservice.dto.RegisterRequest;
import pos.com.userservice.dto.TokenVerificationResponse;
import pos.com.userservice.dto.VerifyAccountRequest;
import pos.com.userservice.security.AuthenticatedUser;
import pos.com.userservice.security.UserJwtAuthenticationToken;
import pos.com.userservice.service.AuthTokenService;
import pos.com.userservice.service.UserVerificationService;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController extends BaseController {

    private final AuthTokenService authTokenService;
    private final UserVerificationService userVerificationService;

    public AuthController(AuthTokenService authTokenService, UserVerificationService userVerificationService) {
        this.authTokenService = authTokenService;
        this.userVerificationService = userVerificationService;
    }

    @PostMapping("/register")
    public ResponseEntity<StructureRS> register(@Valid @RequestBody RegisterRequest request) {
        return response(authTokenService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<StructureRS> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        return response(authTokenService.login(request, servletRequest));
    }

    @PostMapping("/refresh")
    public ResponseEntity<StructureRS> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return response(authTokenService.refresh(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<StructureRS> logout(@Valid @RequestBody RefreshTokenRequest request) {
        return response(authTokenService.logout(request));
    }

    @PostMapping({"/verification/{email}/request", "/verification/{email}/resend"})
    public ResponseEntity<StructureRS> requestVerificationCode(@PathVariable("email") String email) {
        return response(userVerificationService.requestVerificationCode(email));
    }

    @PostMapping("/verification/{email}/confirm")
    public ResponseEntity<StructureRS> confirmVerificationCode(
            @PathVariable("email") String email,
            @Valid @RequestBody VerifyAccountRequest request
    ) {
        return response(userVerificationService.confirmVerificationCode(email, request.code()));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('READ_OWN_PROFILE')")
    public ResponseEntity<StructureRS> me(@AuthenticationPrincipal AuthenticatedUser user) {
        CurrentUserResponse result = new CurrentUserResponse(user.userId(), user.email(), user.roles());
        return response(HttpStatus.OK, MessageConstant.Authentication.CURRENT_USER_RETRIEVED, result);
    }

    /**
     * Consumed by api-gateway's JwtAuthenticationFilter to validate the bearer token on every
     * gated request. Reached only when the JWT resource-server filter chain already accepted the
     * token, so the response body is always the "valid" shape — an invalid/expired token never
     * reaches this method and is rejected upstream with 401 instead.
     */
    @PostMapping("/verify-token")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public TokenVerificationResponse verifyToken(org.springframework.security.core.Authentication authentication) {
        UserJwtAuthenticationToken userAuthentication = (UserJwtAuthenticationToken) authentication;
        Jwt jwt = userAuthentication.getJwt();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put(UserServiceConstant.ResponseField.USER_ID, jwt.getClaimAsString(UserServiceConstant.Claim.USER_ID));
        data.put(UserServiceConstant.ResponseField.EMAIL, jwt.getSubject());
        data.put(UserServiceConstant.ResponseField.ROLES, jwt.getClaimAsStringList(UserServiceConstant.Claim.ROLES));
        data.put(UserServiceConstant.ResponseField.PERMISSIONS, jwt.getClaimAsStringList(UserServiceConstant.Claim.PERMISSIONS));
        data.put(UserServiceConstant.ResponseField.ISSUED_AT, jwt.getIssuedAt());
        data.put(UserServiceConstant.ResponseField.EXPIRES_AT, jwt.getExpiresAt());

        return TokenVerificationResponse.valid(data);
    }
}
