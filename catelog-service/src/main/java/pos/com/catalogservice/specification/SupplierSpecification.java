package pos.com.catalogservice.specification;

import org.springframework.data.jpa.domain.Specification;
import pos.com.catalogservice.entity.SupplierEntity;

import static pos.com.catalogservice.specification.NotDeletedSpecification.likeIgnoreCase;
import static pos.com.catalogservice.specification.NotDeletedSpecification.notDeleted;

public final class SupplierSpecification {
    private SupplierSpecification() {
    }

    public static Specification<SupplierEntity> search(String query) {
        return Specification.<SupplierEntity>where(notDeleted())
                .and(NotDeletedSpecification.<SupplierEntity>likeIgnoreCase("name", query)
                        .or(likeIgnoreCase("nameKh", query)));
    }
}
