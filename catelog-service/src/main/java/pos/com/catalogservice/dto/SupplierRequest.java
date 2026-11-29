package pos.com.catalogservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
        @NotBlank(message = "Supplier name is required")
        @Size(max = 200, message = "Supplier name must not exceed 200 characters")
        String name,

        @NotBlank(message = "Supplier Khmer name is required")
        @Size(max = 200, message = "Supplier Khmer name must not exceed 200 characters")
        String nameKh,

        @Size(max = 100) String contactName,
        @Email @Size(max = 150) String email,
        @Size(max = 20) String phone,
        @Size(max = 500) String address,
        Long fileMediaId
) {
}
