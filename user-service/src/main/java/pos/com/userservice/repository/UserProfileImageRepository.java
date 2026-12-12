package pos.com.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pos.com.userservice.entity.UserProfileImageEntity;

import java.util.Optional;

public interface UserProfileImageRepository extends JpaRepository<UserProfileImageEntity, Long> {

    Optional<UserProfileImageEntity> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);
    Optional<UserProfileImageEntity> findByFileNameAndDeletedAtIsNull(String fileName);
}
