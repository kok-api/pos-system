package pos.com.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pos.com.userservice.entity.UserVerificationEntity;

import java.util.Optional;

public interface UserVerificationRepository extends JpaRepository<UserVerificationEntity, Long> {

    Optional<UserVerificationEntity> findByUserId(Long userId);
}
