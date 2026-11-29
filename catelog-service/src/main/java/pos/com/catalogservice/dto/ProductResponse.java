package pos.com.catalogservice.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ProductResponse(
        Long id,
        Long categoryId,
        String categoryName,
        Long supplierId,
        String supplierName,
        String name,
        String nameKh,
        String description,
        Long fileMediaId,
        String imagePath,
        boolean active,
        List<ProductOptionResponse> options,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
