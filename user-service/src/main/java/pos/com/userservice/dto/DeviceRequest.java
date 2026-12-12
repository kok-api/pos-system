package pos.com.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeviceRequest(
        @NotBlank @Size(max = 50) String platform,
        @NotBlank @Size(max = 100) String model,
        @NotBlank @Size(max = 500) String pushToken
) {
}
