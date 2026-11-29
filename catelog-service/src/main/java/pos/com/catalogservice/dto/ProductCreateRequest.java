package pos.com.catalogservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pos.com.common.constant.MessageConstant;

import java.util.List;

/** Creates a product with optional initial options. */
public record ProductCreateRequest(
        @NotNull(message = MessageConstant.Product.CATEGORY_REQUIRED)
        Long categoryId,

        Long supplierId,

        @NotBlank(message = "Product name is required")
        @Size(max = 200, message = "Product name must not exceed 200 characters")
        String name,

        @NotBlank(message = "Product Khmer name is required")
        @Size(max = 200, message = "Product Khmer name must not exceed 200 characters")
        String nameKh,

        @Size(max = 1000, message = "Product description must not exceed 1000 characters")
        String description,

        Long fileMediaId,

        List<@NotNull @Valid ProductOptionRequest> options
) {
    public ProductCreateRequest {
        if (options == null) {
            options = List.of();
        }
    }
}
