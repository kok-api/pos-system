package pos.com.userservice.config;

import pos.com.common.constant.MessageConstant;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "security.authentication")
public class AuthenticationProperties {

    @Min(1)
    private int maximumFailedAttempts = 5;

    @NotNull
    private Duration lockDuration = Duration.ofMinutes(15);

    @AssertTrue(message = MessageConstant.Configuration.AUTH_LOCK_DURATION_POSITIVE)
    public boolean isLockDurationValid() {
        return lockDuration != null && !lockDuration.isZero() && !lockDuration.isNegative();
    }
}
