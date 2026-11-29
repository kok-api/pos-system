package pos.com.catalogservice.specification;

import org.springframework.data.jpa.domain.Specification;
import pos.com.catalogservice.entity.CategoryEntity;

import static pos.com.catalogservice.specification.NotDeletedSpecification.likeIgnoreCase;
import static pos.com.catalogservice.specification.NotDeletedSpecification.notDeleted;

public final class CategorySpecification {
    private CategorySpecification() {
    }

    public static Specification<CategoryEntity> search(String query) {
        return Specification.<CategoryEntity>where(notDeleted())
                .and(NotDeletedSpecification.<CategoryEntity>likeIgnoreCase("name", query)
                        .or(likeIgnoreCase("nameKh", query)));
    }
}
