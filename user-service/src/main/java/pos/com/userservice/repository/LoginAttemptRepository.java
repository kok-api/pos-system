package pos.com.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pos.com.userservice.entity.LoginAttemptEntity;

public interface LoginAttemptRepository extends JpaRepository<LoginAttemptEntity, Long> {
}
