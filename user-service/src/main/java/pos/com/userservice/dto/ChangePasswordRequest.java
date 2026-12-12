package pos.com.userservice.dto;

import pos.com.common.constant.MessageConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = MessageConstant.Validation.PASSWORD_REQUIRED)
        String currentPassword,

        @NotBlank(message = MessageConstant.Validation.PASSWORD_REQUIRED)
        @Size(min = 8, max = 200, message = MessageConstant.UserValidation.PASSWORD_TOO_SHORT)
        String newPassword
) {
}
