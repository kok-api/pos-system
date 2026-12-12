package pos.com.userservice.dto;

import pos.com.common.constant.MessageConstant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = MessageConstant.UserValidation.EMAIL_REQUIRED)
        @Email(message = MessageConstant.UserValidation.EMAIL_INVALID)
        String email,

        @NotBlank(message = MessageConstant.Validation.PASSWORD_REQUIRED)
        @Size(max = 200, message = MessageConstant.Validation.PASSWORD_TOO_LONG)
        String password
) {
}
