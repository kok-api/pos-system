package pos.com.catalogservice.dto;


import pos.com.catalogservice.enums.UnitType;

import java.math.BigDecimal;

public record ProductOptionResponse(
        Long id,
        Long productId,
        String productCode,
        BigDecimal unitPrice,
        int quantity,
        UnitType unitType,
        int unitsPerCase,
        BigDecimal casePrice,
        String caseBarcode,
        boolean requiresSerial,
        Long fileMediaId,
        String imagePath
) {
}
