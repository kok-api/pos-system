package pos.com.userservice.dto;

import pos.com.common.constant.MessageConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokenRequest(
        @NotBlank(message = MessageConstant.Validation.REFRESH_TOKEN_REQUIRED)
        @Size(max = 500, message = MessageConstant.Validation.REFRESH_TOKEN_TOO_LONG)
        String refreshToken
) {
}
