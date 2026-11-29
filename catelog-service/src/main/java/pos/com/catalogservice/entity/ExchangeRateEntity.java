package pos.com.catalogservice.entity;

import pos.com.catalogservice.enums.CurrencyType;
import pos.com.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** How many units of {@code targetCurrency} one unit of {@code baseCurrency} buys, effective from a given time. */
@Getter
@Setter
@Entity
@Table(name = "exchange_rates")
public class ExchangeRateEntity extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "base_currency", nullable = false)
    private CurrencyType baseCurrency = CurrencyType.USD;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_currency", nullable = false)
    private CurrencyType targetCurrency = CurrencyType.KHR;

    @Column(name = "rate", precision = 18, scale = 4, nullable = false)
    private BigDecimal rate;

    @Column(name = "effective_from", nullable = false)
    private LocalDateTime effectiveFrom = LocalDateTime.now();

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    /** Converts an amount from baseCurrency to targetCurrency at this rate. */
    public BigDecimal convert(BigDecimal amount) {
        return amount.multiply(rate);
    }

    public void supersede() {
        this.active = false;
    }
}
