package pos.com.catalogservice.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import pos.com.catalogservice.dto.CategoryResponse;
import pos.com.catalogservice.dto.ProductResponse;
import pos.com.catalogservice.dto.SupplierResponse;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

@Component
public class CatalogCache {

    private static final Logger log = LoggerFactory.getLogger(CatalogCache.class);
    private static final Duration REFERENCE_TTL = Duration.ofMinutes(5);
    private static final Duration PRODUCT_TTL = Duration.ofSeconds(30);
    private static final String KEY_PREFIX = "catalog:v2:";

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final TransactionTemplate readTransaction;
    private final boolean enabled;

    public CatalogCache(StringRedisTemplate redis, ObjectMapper mapper,
                        PlatformTransactionManager transactionManager,
                        @Value("${catalog.cache.enabled:false}") boolean enabled) {
        this.redis = redis;
        this.mapper = mapper;
        this.readTransaction = new TransactionTemplate(transactionManager);
        this.readTransaction.setReadOnly(true);
        this.enabled = enabled;
    }

    public CategoryResponse category(Long id, Supplier<CategoryResponse> load) {
        return read(key("category", id), CategoryResponse.class, REFERENCE_TTL, load);
    }

    public SupplierResponse supplier(Long id, Supplier<SupplierResponse> load) {
        return read(key("supplier", id), SupplierResponse.class, REFERENCE_TTL, load);
    }

    public ProductResponse product(Long id, Supplier<ProductResponse> load) {
        return read(key("product", id), ProductResponse.class, PRODUCT_TTL, load);
    }

    boolean isEnabled() {
        return enabled;
    }

    private <T> T read(String key, Class<T> type, Duration ttl, Supplier<T> load) {
        if (!enabled || (TransactionSynchronizationManager.isActualTransactionActive()
                && !TransactionSynchronizationManager.isCurrentTransactionReadOnly())) {
            return loadFromDatabase(load);
        }
        try {
            String json = redis.opsForValue().get(key);
            if (json != null) {
                T cached = mapper.readValue(json, type);
                if (cached != null) {
                    return cached;
                }
            }
        } catch (DataAccessException exception) {
            log.debug("Redis read failed for {}", key, exception);
            return loadFromDatabase(load);
        } catch (JacksonException exception) {
            log.debug("Could not decode catalog cache entry {}", key, exception);
        }

        T value = loadFromDatabase(load);
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(value), ttl);
        } catch (DataAccessException | JacksonException exception) {
            log.debug("Could not populate catalog cache entry {}", key, exception);
        }
        return value;
    }

    private <T> T loadFromDatabase(Supplier<T> load) {
        return readTransaction.execute(status -> load.get());
    }

    void evictAfterCommit(List<String> keys) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    delete(keys);
                }
            });
        } else {
            delete(keys);
        }
    }

    private void delete(List<String> keys) {
        try {
            redis.delete(keys);
        } catch (DataAccessException exception) {
            log.warn("Could not evict {} catalog cache entries. They will expire by TTL.", keys.size(), exception);
        }
    }

    static String key(String type, Long id) {
        return KEY_PREFIX + type + ":" + id;
    }
}
