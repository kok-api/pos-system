package pos.com.catalogservice.specification;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;
import pos.com.common.entity.BaseEntity;

import java.util.Locale;

/** Shared predicates for JPA specifications across catalog entities, all of which extend {@link BaseEntity}. */
public final class NotDeletedSpecification {
    private NotDeletedSpecification() {
    }

    public static <T extends BaseEntity> Specification<T> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedAt"));
    }

    public static <T extends BaseEntity> Specification<T> likeIgnoreCase(String field, String value) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(value)) {
                return cb.conjunction();
            }
            String escaped = value.trim().toLowerCase(Locale.ROOT)
                    .replace("!", "!!")
                    .replace("%", "!%")
                    .replace("_", "!_");
            return cb.like(cb.lower(root.get(field)), "%" + escaped + "%", '!');
        };
    }
}
