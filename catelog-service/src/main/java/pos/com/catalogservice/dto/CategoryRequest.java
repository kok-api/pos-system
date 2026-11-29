package pos.com.catalogservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 100, message = "Category name must not exceed 100 characters")
        String name,

        @NotBlank(message = "Category Khmer name is required")
        @Size(max = 100, message = "Category Khmer name must not exceed 100 characters")
        String nameKh,

        @Size(max = 500, message = "Category description must not exceed 500 characters")
        String description,

        Long fileMediaId
) {
}
