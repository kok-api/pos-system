package pos.com.userservice.config;

import pos.com.common.constant.MessageConstant;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Base64;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "security.jwt")
public class JwtProperties {

    @NotBlank
    private String issuer;

    @NotBlank
    private String audience;

    @NotBlank
    private String secretBase64;

    @NotNull
    private Duration accessTokenTtl = Duration.ofMinutes(15);

    @NotNull
    private Duration refreshTokenTtl = Duration.ofDays(30);

    @NotNull
    private Duration clockSkew = Duration.ofSeconds(30);

    @AssertTrue(message = MessageConstant.Configuration.JWT_ACCESS_TOKEN_TTL_POSITIVE)
    public boolean isAccessTokenTtlValid() {
        return accessTokenTtl != null && !accessTokenTtl.isZero() && !accessTokenTtl.isNegative();
    }

    @AssertTrue(message = MessageConstant.Configuration.JWT_REFRESH_TOKEN_TTL_POSITIVE)
    public boolean isRefreshTokenTtlValid() {
        return refreshTokenTtl != null && !refreshTokenTtl.isZero() && !refreshTokenTtl.isNegative();
    }

    @AssertTrue(message = MessageConstant.Configuration.JWT_CLOCK_SKEW_NON_NEGATIVE)
    public boolean isClockSkewValid() {
        return clockSkew != null && !clockSkew.isNegative();
    }

    @AssertTrue(message = MessageConstant.Configuration.JWT_SECRET_MINIMUM_LENGTH)
    public boolean isSecretLengthValid() {
        if (secretBase64 == null || secretBase64.isBlank()) {
            return true;
        }

        try {
            return Base64.getDecoder().decode(secretBase64.trim()).length >= 32;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
