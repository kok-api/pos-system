package pos.com.catalogservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import pos.com.catalogservice.enums.PromotionType;
import pos.com.common.entity.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "promotions")
public class PromotionEntity extends BaseEntity {

    @Column(name = "discount_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal discountAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false)
    private PromotionType discountType = PromotionType.FLAT_AMOUNT;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDateTime endDate;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ManyToMany
    @JoinTable(
            name = "promotion_product_options",
            joinColumns = @JoinColumn(name = "promotion_id"),
            inverseJoinColumns = @JoinColumn(name = "option_id"))
    private Set<ProductOptionsEntity> productOptions = new HashSet<>();

    public boolean isCurrentlyValid() {
        LocalDateTime now = LocalDateTime.now();
        return active && !now.isBefore(startDate) && !now.isAfter(endDate);
    }

    /** Computes the discount amount applied to a given base price. */
    public BigDecimal calculateDiscount(BigDecimal basePrice) {
        if (discountType == PromotionType.PERCENTAGE) {
            return basePrice.multiply(discountAmount)
                    .divide(BigDecimal.valueOf(100));
        }
        return discountAmount.min(basePrice);
    }
}
