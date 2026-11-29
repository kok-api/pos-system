package pos.com.catalogservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import pos.com.catalogservice.entity.SupplierEntity;

public interface SupplierRepository
        extends JpaRepository<SupplierEntity, Long>, JpaSpecificationExecutor<SupplierEntity> {
}
