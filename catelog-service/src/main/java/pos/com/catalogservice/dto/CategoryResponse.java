package pos.com.catalogservice.dto;

import java.time.LocalDateTime;

public record CategoryResponse(
        Long id,
        String name,
        String nameKh,
        String description,
        Long fileMediaId,
        String imagePath,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
