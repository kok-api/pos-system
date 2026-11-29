package pos.com.catalogservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pos.com.catalogservice.entity.PromotionEntity;

import java.time.LocalDateTime;
import java.util.List;

public interface PromotionRepository extends JpaRepository<PromotionEntity, Long> {

    @Query("""
            SELECT DISTINCT p FROM PromotionEntity p
            JOIN p.productOptions o
            WHERE o.product.id = :productId
              AND p.deletedAt IS NULL
              AND p.active = true
              AND p.startDate <= :now
              AND p.endDate > :now
              AND o.deletedAt IS NULL
              AND o.product.deletedAt IS NULL
              AND o.product.active = true
            """)
    List<PromotionEntity> findActiveByProductId(@Param("productId") Long productId, @Param("now") LocalDateTime now);
}
