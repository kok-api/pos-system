package pos.com.catalogservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pos.com.catalogservice.entity.ProductOptionsEntity;

import java.util.List;
import java.util.Optional;

public interface ProductOptionsRepository extends JpaRepository<ProductOptionsEntity, Long> {

    List<ProductOptionsEntity> findByProductIdAndDeletedAtIsNull(Long productId);

    Optional<ProductOptionsEntity> findByIdAndProductIdAndDeletedAtIsNull(Long id, Long productId);

    boolean existsByProductCodeIgnoreCase(String productCode);

    boolean existsByProductCodeIgnoreCaseAndIdNot(String productCode, Long id);

    boolean existsByCaseBarcodeIgnoreCaseAndDeletedAtIsNull(String caseBarcode);

    boolean existsByCaseBarcodeIgnoreCaseAndDeletedAtIsNullAndIdNot(String caseBarcode, Long id);
}
