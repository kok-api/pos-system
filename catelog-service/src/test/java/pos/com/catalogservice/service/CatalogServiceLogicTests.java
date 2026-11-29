package pos.com.catalogservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pos.com.catalogservice.cache.CatalogCacheInvalidation;
import pos.com.catalogservice.dto.ProductOptionRequest;
import pos.com.catalogservice.dto.PromotionRequest;
import pos.com.catalogservice.entity.ProductEntity;
import pos.com.catalogservice.entity.ProductOptionsEntity;
import pos.com.catalogservice.enums.PromotionType;
import pos.com.catalogservice.enums.UnitType;
import pos.com.catalogservice.repository.FileMediaRepository;
import pos.com.catalogservice.repository.ProductOptionsRepository;
import pos.com.catalogservice.repository.ProductRepository;
import pos.com.catalogservice.repository.PromotionRepository;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.ConflictException;
import pos.com.common.exception.httpstatus.NotFoundException;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CatalogServiceLogicTests {

    @Test
    void updateChecksTheSameTrimmedBarcodeItWouldSave() {
        ProductRepository products = mock(ProductRepository.class);
        ProductOptionsRepository options = mock(ProductOptionsRepository.class);
        var service = new ProductOptionsService(options, products, mock(FileMediaService.class),
                mock(CatalogCacheInvalidation.class));
        when(products.findById(1L)).thenReturn(Optional.of(new ProductEntity()));
        when(options.findByIdAndProductIdAndDeletedAtIsNull(2L, 1L))
                .thenReturn(Optional.of(new ProductOptionsEntity()));
        when(options.existsByCaseBarcodeIgnoreCaseAndDeletedAtIsNullAndIdNot("ABC", 2L)).thenReturn(true);
        var request = new ProductOptionRequest("OPT-1", BigDecimal.TEN, null,
                null, null, null, " ABC ", null, null);

        assertThrows(ConflictException.class, () -> service.update(1L, 2L, request));
    }

    @Test
    void priceUpdateKeepsOmittedStockAndPackagingFields() {
        ProductRepository products = mock(ProductRepository.class);
        ProductOptionsRepository options = mock(ProductOptionsRepository.class);
        var service = new ProductOptionsService(options, products, mock(FileMediaService.class),
                mock(CatalogCacheInvalidation.class));
        var product = new ProductEntity();
        var option = new ProductOptionsEntity();
        product.addOption(option);
        option.setQuantity(8);
        option.setUnitType(UnitType.BOX);
        option.setUnitsPerCase(4);
        option.setRequiresSerial(true);
        when(products.findById(1L)).thenReturn(Optional.of(product));
        when(options.findByIdAndProductIdAndDeletedAtIsNull(2L, 1L)).thenReturn(Optional.of(option));
        when(options.save(option)).thenReturn(option);

        var request = new ProductOptionRequest("OPT-1", BigDecimal.TEN, null,
                null, null, null, null, null, null);
        service.update(1L, 2L, request);

        assertEquals(BigDecimal.TEN, option.getUnitPrice());
        assertEquals(8, option.getQuantity());
        assertEquals(UnitType.BOX, option.getUnitType());
        assertEquals(4, option.getUnitsPerCase());
        assertTrue(option.isRequiresSerial());
    }

    @Test
    void deletedProductsCannotExposeTheirOptions() {
        ProductRepository products = mock(ProductRepository.class);
        ProductOptionsRepository options = mock(ProductOptionsRepository.class);
        var service = new ProductOptionsService(options, products, mock(FileMediaService.class),
                mock(CatalogCacheInvalidation.class));
        var deleted = new ProductEntity();
        deleted.markDeleted("system");
        when(products.findById(1L)).thenReturn(Optional.of(deleted));

        assertThrows(NotFoundException.class, () -> service.list(1L));
        assertThrows(NotFoundException.class, () -> service.get(1L, 2L));
        verifyNoInteractions(options);
    }

    @Test
    void deletingAnOptionEvictsItsParentProduct() {
        ProductRepository products = mock(ProductRepository.class);
        ProductOptionsRepository options = mock(ProductOptionsRepository.class);
        CatalogCacheInvalidation invalidation = mock(CatalogCacheInvalidation.class);
        var service = new ProductOptionsService(options, products, mock(FileMediaService.class), invalidation);
        var option = new ProductOptionsEntity();
        when(products.findById(42L)).thenReturn(Optional.of(new ProductEntity()));
        when(options.findByIdAndProductIdAndDeletedAtIsNull(7L, 42L)).thenReturn(Optional.of(option));

        service.delete(42L, 7L);

        verify(options).save(option);
        verify(invalidation).evictProduct(42L);
    }

    @Test
    void percentageDiscountCannotExceedOneHundred() {
        PromotionRepository promotions = mock(PromotionRepository.class);
        ProductOptionsRepository options = mock(ProductOptionsRepository.class);
        var service = new PromotionService(promotions, options);
        var startsAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        var request = new PromotionRequest(BigDecimal.valueOf(101), PromotionType.PERCENTAGE, null,
                startsAt, startsAt.plusDays(1), true, Set.of(2L));

        assertThrows(BadRequestException.class, () -> service.create(request));
        verifyNoInteractions(promotions, options);
    }

    @Test
    void rejectsConflictingImageTypeAndExtensionBeforeWriting(@TempDir Path uploads) throws Exception {
        FileMediaRepository media = mock(FileMediaRepository.class);
        var service = new FileMediaService(media, uploads.toString(), "http://localhost/api/v1/files");
        var file = new MockMultipartFile("file", "picture.png", "image/jpeg", new byte[] {1});

        assertThrows(BadRequestException.class, () -> service.store(file));
        verifyNoInteractions(media);
        try (var files = Files.list(uploads)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void outerTransactionRollbackRemovesUploadedImage(@TempDir Path uploads) throws Exception {
        FileMediaRepository media = mock(FileMediaRepository.class);
        when(media.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var service = new FileMediaService(media, uploads.toString(), "http://localhost/api/v1/files");
        var file = new MockMultipartFile("file", "picture.png", "image/png", new byte[] {1});

        TransactionSynchronizationManager.initSynchronization();
        try {
            Path stored = uploads.resolve(service.store(file).getFileName());
            assertTrue(Files.isRegularFile(stored));
            for (TransactionSynchronization callback : TransactionSynchronizationManager.getSynchronizations()) {
                callback.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }
            assertFalse(Files.exists(stored));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
