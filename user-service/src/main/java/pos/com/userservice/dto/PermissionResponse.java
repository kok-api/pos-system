package pos.com.userservice.dto;

import java.time.LocalDateTime;

public record PermissionResponse(
        Long id,
        String name,
        String code,
        String description,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
