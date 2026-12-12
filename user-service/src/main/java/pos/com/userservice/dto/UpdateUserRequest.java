package pos.com.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(max = 50)
        String firstName,

        @Size(max = 50)
        String lastName,

        @Size(max = 20)
        String phoneNumber,

        @Size(max = 10)
        String gender,

        @Positive
        @Schema(example = "1", description = "ID of an image you uploaded to user-service. Omit to keep the current image.")
        Long fileMediaId
) {
}
