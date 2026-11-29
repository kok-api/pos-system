package pos.com.catalogservice.cache;

import org.springframework.stereotype.Component;
import pos.com.catalogservice.repository.ProductRepository;

import java.util.ArrayList;
import java.util.List;

import static pos.com.catalogservice.cache.CatalogCache.key;

@Component
public class CatalogCacheInvalidation {

    private final CatalogCache cache;
    private final ProductRepository products;

    public CatalogCacheInvalidation(CatalogCache cache, ProductRepository products) {
        this.cache = cache;
        this.products = products;
    }

    public void evictCategory(Long id, boolean nameChanged) {
        if (cache.isEnabled()) {
            List<Long> affected = nameChanged ? products.findLiveIdsByCategory(id) : List.of();
            evictWithProducts(key("category", id), affected);
        }
    }

    public void evictSupplier(Long id, boolean nameChanged) {
        if (cache.isEnabled()) {
            List<Long> affected = nameChanged ? products.findLiveIdsBySupplier(id) : List.of();
            evictWithProducts(key("supplier", id), affected);
        }
    }

    public void evictProduct(Long id) {
        if (cache.isEnabled()) {
            cache.evictAfterCommit(List.of(key("product", id)));
        }
    }

    private void evictWithProducts(String key, List<Long> productIds) {
        List<String> keys = new ArrayList<>();
        keys.add(key);
        productIds.forEach(id -> keys.add(key("product", id)));
        cache.evictAfterCommit(keys);
    }
}
