package pos.com.catalogservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pos.com.catalogservice.entity.ProductEntity;

import java.util.List;

public interface ProductRepository
        extends JpaRepository<ProductEntity, Long>, JpaSpecificationExecutor<ProductEntity> {

    @Query("select p.id from ProductEntity p where p.category.id = :id and p.deletedAt is null")
    List<Long> findLiveIdsByCategory(@Param("id") Long id);

    @Query("select p.id from ProductEntity p where p.supplier.id = :id and p.deletedAt is null")
    List<Long> findLiveIdsBySupplier(@Param("id") Long id);
}
