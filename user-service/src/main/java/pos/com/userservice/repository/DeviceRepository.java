package pos.com.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pos.com.userservice.entity.DeviceEntity;

import java.util.List;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<DeviceEntity, Long> {

    List<DeviceEntity> findByUserIdAndDeletedAtIsNull(Long userId);
    Optional<DeviceEntity> findFirstByUserIdAndPushTokenAndDeletedAtIsNullOrderByIdDesc(Long userId, String pushToken);
}
