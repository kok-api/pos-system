package pos.com.catalogservice.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pos.com.catalogservice.dto.CategoryResponse;
import pos.com.catalogservice.dto.ProductResponse;
import pos.com.catalogservice.repository.ProductRepository;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CatalogCacheTests {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final ObjectMapper mapper = new ObjectMapper();
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final CatalogCache cache = new CatalogCache(redis, mapper, transactions, true);
    private final CatalogCacheInvalidation invalidation = new CatalogCacheInvalidation(cache, products);

    @BeforeEach
    void stubDatabaseTransaction() {
        when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    }

    @Test
    void productHitDeserializesTheTypedResponseWithoutLoadingTheDatabase() {
        ValueOperations<String, String> values = valueOperations();
        LocalDateTime created = LocalDateTime.of(2026, 1, 1, 12, 0);
        var product = new ProductResponse(42L, 3L, "Laptops", null, null, "Laptop", "កុំព្យូទ័រយួរដៃ", null,
                null, null, true, List.of(), created, created);
        when(values.get("catalog:v2:product:42")).thenReturn(mapper.writeValueAsString(product));
        Supplier<ProductResponse> database = mock();

        assertEquals(product, cache.product(42L, database));
        verifyNoInteractions(database, transactions);
    }

    @Test
    void categoryMissUsesFiveMinuteTtl() {
        ValueOperations<String, String> values = valueOperations();
        var category = new CategoryResponse(3L, "Laptops", "កុំព្យូទ័រយួរដៃ", null, null, null, null, null);

        assertEquals(category, cache.category(3L, () -> category));

        verify(values).set(eq("catalog:v2:category:3"), anyString(), eq(Duration.ofMinutes(5)));
    }

    @Test
    void redisConnectionFailureFallsBackToTheDatabase() {
        ValueOperations<String, String> values = valueOperations();
        when(values.get("catalog:v2:category:3")).thenThrow(new RedisConnectionFailureException("offline"));
        var category = new CategoryResponse(3L, "Laptops", "កុំព្យូទ័រយួរដៃ", null, null, null, null, null);

        assertEquals(category, cache.category(3L, () -> category));
    }

    @Test
    void categoryRenameEvictsItsProductsOnlyAfterCommit() {
        when(products.findLiveIdsByCategory(3L)).thenReturn(List.of(42L, 43L));
        beginTransaction();
        try {
            invalidation.evictCategory(3L, true);
            verifyNoInteractions(redis);

            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(TransactionSynchronization::afterCommit);

            verify(redis).delete(List.of("catalog:v2:category:3", "catalog:v2:product:42", "catalog:v2:product:43"));
        } finally {
            clearTransaction();
        }
    }

    @Test
    void rollbackLeavesCachedValuesAlone() {
        beginTransaction();
        try {
            invalidation.evictProduct(42L);
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(callback -> callback.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

            verifyNoInteractions(redis);
        } finally {
            clearTransaction();
        }
    }

    private ValueOperations<String, String> valueOperations() {
        ValueOperations<String, String> values = mock();
        when(redis.opsForValue()).thenReturn(values);
        return values;
    }

    private static void beginTransaction() {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
    }

    private static void clearTransaction() {
        TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }
}
