package pos.com.userservice.dto;

import pos.com.common.constant.MessageConstant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @Size(max = 50)
        String firstName,

        @Size(max = 50)
        String lastName,

        @NotBlank(message = MessageConstant.UserValidation.EMAIL_REQUIRED)
        @Email(message = MessageConstant.UserValidation.EMAIL_INVALID)
        @Size(max = 150)
        String email,

        @NotBlank(message = MessageConstant.Validation.PASSWORD_REQUIRED)
        @Size(min = 8, max = 200, message = MessageConstant.UserValidation.PASSWORD_TOO_SHORT)
        String password,

        @Size(max = 20)
        String phoneNumber
) {
}
