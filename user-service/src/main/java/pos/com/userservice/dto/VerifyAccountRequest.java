package pos.com.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyAccountRequest(
        @NotBlank
        @Size(max = 10)
        String code
) {
}
