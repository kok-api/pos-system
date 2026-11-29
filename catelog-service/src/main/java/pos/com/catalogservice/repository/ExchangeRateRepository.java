package pos.com.catalogservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pos.com.catalogservice.entity.ExchangeRateEntity;
import pos.com.catalogservice.enums.CurrencyType;

import java.util.Optional;

/** Reference data consumed by pricing/reporting; no dedicated service/controller in this pass. */
public interface ExchangeRateRepository extends JpaRepository<ExchangeRateEntity, Long> {

    Optional<ExchangeRateEntity> findFirstByBaseCurrencyAndTargetCurrencyAndActiveIsTrueOrderByEffectiveFromDesc(
            CurrencyType baseCurrency, CurrencyType targetCurrency);
}
