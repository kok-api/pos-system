package pos.com.catalogservice.specification;

import org.springframework.data.jpa.domain.Specification;
import pos.com.catalogservice.entity.ProductEntity;

import static pos.com.catalogservice.specification.NotDeletedSpecification.likeIgnoreCase;
import static pos.com.catalogservice.specification.NotDeletedSpecification.notDeleted;

public final class ProductSpecification {
    private ProductSpecification() {
    }

    public static Specification<ProductEntity> filter(Long categoryId, Long supplierId, String searchTerm) {
        return Specification.<ProductEntity>where(notDeleted())
                .and(equalsId("category", categoryId))
                .and(equalsId("supplier", supplierId))
                .and(NotDeletedSpecification.<ProductEntity>likeIgnoreCase("name", searchTerm)
                        .or(likeIgnoreCase("nameKh", searchTerm))
                        .or(likeIgnoreCase("description", searchTerm)));
    }

    private static Specification<ProductEntity> equalsId(String association, Long id) {
        return (root, query, cb) -> id == null ? cb.conjunction() : cb.equal(root.get(association).get("id"), id);
    }

}
