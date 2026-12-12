package pos.com.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public record UpdateUserForm(
        @Size(max = 50) String firstName,
        @Size(max = 50) String lastName,
        @Size(max = 20) String phoneNumber,
        @Size(max = 10) String gender,
        @Schema(type = "string", format = "binary", description = "An optional JPG, PNG, GIF, or WebP image up to 5 MB.")
        MultipartFile file
) {
    public UpdateUserRequest profile() {
        return new UpdateUserRequest(firstName, lastName, phoneNumber, gender, null);
    }
}
