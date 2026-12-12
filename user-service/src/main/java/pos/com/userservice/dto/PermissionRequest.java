package pos.com.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PermissionRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 100) String code,
        @Size(max = 500) String description
) {
}
