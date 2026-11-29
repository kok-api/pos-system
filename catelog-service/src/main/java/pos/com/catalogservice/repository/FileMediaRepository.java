package pos.com.catalogservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pos.com.catalogservice.entity.FileMediaEntity;

/** Reference data managed by an upstream media/upload pipeline; no business logic lives here. */
public interface FileMediaRepository extends JpaRepository<FileMediaEntity, Long> {
}
