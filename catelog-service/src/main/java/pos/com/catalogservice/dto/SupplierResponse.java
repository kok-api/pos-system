package pos.com.catalogservice.dto;

import java.time.LocalDateTime;

public record SupplierResponse(
        Long id,
        String name,
        String nameKh,
        String contactName,
        String email,
        String phone,
        String address,
        boolean active,
        Long fileMediaId,
        String imagePath,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
