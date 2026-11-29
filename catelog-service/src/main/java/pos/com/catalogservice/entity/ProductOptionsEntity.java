package pos.com.catalogservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import pos.com.catalogservice.enums.UnitType;
import pos.com.common.entity.BaseEntity;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "product_options")
public class ProductOptionsEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductEntity product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_media_id")
    private FileMediaEntity fileMedia;

    @Column(name = "product_code", nullable = false, length = 50, unique = true)
    private String productCode;

    @Column(name = "unit_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "quantity", nullable = false)
    private int quantity = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit_type", nullable = false)
    private UnitType unitType = UnitType.UNIT;

    @Column(name = "units_per_case", nullable = false)
    private int unitsPerCase = 1;

    @Column(name = "case_price", precision = 18, scale = 2)
    private BigDecimal casePrice;

    @Column(name = "case_barcode", length = 50)
    private String caseBarcode;

    @Column(name = "requires_serial", nullable = false)
    private boolean requiresSerial = false;

    @ManyToMany(mappedBy = "productOptions")
    private Set<PromotionEntity> promotions = new HashSet<>();

    /** Increases stock, e.g. after a purchase/inventory receipt. */
    public void increaseStock(int amount) {
        this.quantity += amount;
    }

    /** Decreases stock, throwing if not enough is available. Caller decides case/unit conversion. */
    public void decreaseStock(int amount) {
        if (amount > this.quantity) {
            throw new IllegalStateException("Not enough stock for product option " + productCode);
        }
        this.quantity -= amount;
    }

    /** Unit price when buying by the case, else the plain unit price. */
    public BigDecimal effectiveUnitPrice(int quantityRequested, boolean isCase) {
        if (isCase && casePrice != null && unitsPerCase > 0) {
            return casePrice.divide(BigDecimal.valueOf(unitsPerCase), 2, java.math.RoundingMode.HALF_UP);
        }
        return unitPrice;
    }
}
