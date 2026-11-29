package pos.com.catalogservice.dto;


import pos.com.catalogservice.enums.PromotionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

public record PromotionResponse(
        Long id,
        BigDecimal discountAmount,
        PromotionType discountType,
        int quantity,
        LocalDateTime startDate,
        LocalDateTime endDate,
        boolean active,
        Set<String> productOptionCodes
) {
}
