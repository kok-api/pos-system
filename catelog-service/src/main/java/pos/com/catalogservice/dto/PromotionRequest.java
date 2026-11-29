package pos.com.catalogservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import pos.com.catalogservice.enums.PromotionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

public record PromotionRequest(
        @NotNull(message = "Discount amount is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Discount amount must be greater than zero")
        @Digits(integer = 16, fraction = 2, message = "Discount amount must have at most 16 integer and 2 decimal digits")
        BigDecimal discountAmount,

        @NotNull(message = "Discount type is required")
        PromotionType discountType,

        @Min(value = 0, message = "Quantity cannot be negative")
        Integer quantity,

        @NotNull(message = "Start date is required")
        LocalDateTime startDate,

        @NotNull(message = "End date is required")
        LocalDateTime endDate,

        Boolean active,

        @NotEmpty(message = "At least one product option must be referenced")
        Set<@NotNull Long> productOptionIds
) {
}
