package pos.com.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pos.com.userservice.entity.RoleEntity;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    Optional<RoleEntity> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    boolean existsByPermissionsIdAndDeletedAtIsNull(Long permissionId);
    List<RoleEntity> findAllByDeletedAtIsNull();
}
