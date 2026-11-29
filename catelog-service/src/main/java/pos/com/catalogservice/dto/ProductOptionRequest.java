package pos.com.catalogservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pos.com.catalogservice.enums.UnitType;

import java.math.BigDecimal;

public record ProductOptionRequest(
        @NotBlank(message = "Product option code is required")
        @Size(max = 50, message = "Product option code must not exceed 50 characters")
        String productCode,
        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Unit price must be greater than zero")
        @Digits(integer = 16, fraction = 2, message = "Unit price must have at most 16 integer and 2 decimal digits")
        BigDecimal unitPrice,

        @Min(value = 0, message = "Quantity cannot be negative")
        Integer quantity,

        UnitType unitType,

        @Min(value = 1, message = "Units per case must be at least 1")
        Integer unitsPerCase,

        @DecimalMin(value = "0.0", inclusive = false, message = "Case price must be greater than zero")
        @Digits(integer = 16, fraction = 2, message = "Case price must have at most 16 integer and 2 decimal digits")
        BigDecimal casePrice,

        @Size(max = 50, message = "Case barcode must not exceed 50 characters")
        String caseBarcode,

        Boolean requiresSerial,

        Long fileMediaId
) {
}
