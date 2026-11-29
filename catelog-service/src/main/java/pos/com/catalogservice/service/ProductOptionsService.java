package pos.com.catalogservice.service;


import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import pos.com.catalogservice.cache.CatalogCacheInvalidation;
import pos.com.catalogservice.dto.ProductOptionRequest;
import pos.com.catalogservice.dto.ProductOptionResponse;
import pos.com.catalogservice.entity.FileMediaEntity;
import pos.com.catalogservice.entity.ProductEntity;
import pos.com.catalogservice.entity.ProductOptionsEntity;
import pos.com.catalogservice.repository.ProductOptionsRepository;
import pos.com.catalogservice.repository.ProductRepository;
import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.ConflictException;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.service.BaseService;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductOptionsService extends BaseService {

    private final ProductOptionsRepository productOptionsRepository;
    private final ProductRepository productRepository;
    private final FileMediaService fileMediaService;
    private final CatalogCacheInvalidation cacheInvalidation;

    public ProductOptionsService(
            ProductOptionsRepository productOptionsRepository,
            ProductRepository productRepository,
            FileMediaService fileMediaService,
            CatalogCacheInvalidation cacheInvalidation
    ) {
        this.productOptionsRepository = productOptionsRepository;
        this.productRepository = productRepository;
        this.fileMediaService = fileMediaService;
        this.cacheInvalidation = cacheInvalidation;
    }

    @Transactional
    public StructureRS addOption(Long productId, ProductOptionRequest request, MultipartFile image) {
        return addOption(productId, withImage(request, image));
    }

    @Transactional
    public StructureRS addOption(Long productId, ProductOptionRequest request) {
        ProductEntity product = requireProduct(productId);
        ProductOptionsEntity option = addToProduct(product, request);

        ProductOptionsEntity saved = productOptionsRepository.save(option);
        cacheInvalidation.evictProduct(productId);
        return response(HttpStatus.CREATED, MessageConstant.Product.OPTION_ADDED, toResponse(saved));
    }

    ProductOptionsEntity addToProduct(ProductEntity product, ProductOptionRequest request) {
        if (product == null || request == null) {
            throw new BadRequestException("Product and product option are required");
        }

        String productCode = requiredCode(request);
        String caseBarcode = normalize(request.caseBarcode());
        requireUniqueCode(productCode, null);
        requireUniqueBarcode(caseBarcode, null);

        boolean duplicateCodeInRequest = product.getProductOptions().stream()
                .anyMatch(option -> option.getProductCode().equalsIgnoreCase(productCode));
        if (duplicateCodeInRequest) {
            throw new ConflictException(MessageConstant.Product.OPTION_CODE_EXISTS);
        }
        if (caseBarcode != null && product.getProductOptions().stream()
                .filter(option -> !option.isDeleted())
                .map(ProductOptionsEntity::getCaseBarcode)
                .filter(StringUtils::hasText)
                .anyMatch(barcode -> barcode.equalsIgnoreCase(caseBarcode))) {
            throw new ConflictException("Case barcode '" + caseBarcode + "' is already in use");
        }

        ProductOptionsEntity option = new ProductOptionsEntity();
        apply(option, request, productCode, caseBarcode);
        product.addOption(option);
        return option;
    }

    public StructureRS get(Long productId, Long id) {
        return response(toResponse(requireOption(productId, id)));
    }

    public StructureRS list(Long productId) {
        requireProduct(productId);
        List<ProductOptionResponse> options = productOptionsRepository
                .findByProductIdAndDeletedAtIsNull(productId)
                .stream()
                .map(this::toResponse)
                .toList();
        return response(options);
    }

    @Transactional
    public StructureRS update(Long productId, Long id, ProductOptionRequest request) {
        ProductOptionsEntity option = requireOption(productId, id);
        String productCode = requiredCode(request);
        String caseBarcode = normalize(request.caseBarcode());
        requireUniqueCode(productCode, id);
        requireUniqueBarcode(caseBarcode, id);
        apply(option, request, productCode, caseBarcode);
        ProductOptionsEntity saved = productOptionsRepository.save(option);
        cacheInvalidation.evictProduct(productId);
        return response(HttpStatus.OK, "Product option updated successfully", toResponse(saved));
    }

    @Transactional
    public StructureRS update(Long productId, Long id, ProductOptionRequest request, MultipartFile image) {
        return update(productId, id, withImage(request, image));
    }

    @Transactional
    public StructureRS delete(Long productId, Long id) {
        ProductOptionsEntity option = requireOption(productId, id);
        option.markDeleted("system");
        productOptionsRepository.save(option);
        cacheInvalidation.evictProduct(productId);
        return response(HttpStatus.OK, "Product option deleted successfully");
    }

    private ProductEntity requireProduct(Long productId) {
        return productRepository.findById(productId)
                .filter(product -> !product.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Product.NOT_FOUND));
    }

    private ProductOptionsEntity requireOption(Long productId, Long id) {
        requireProduct(productId);
        return productOptionsRepository.findByIdAndProductIdAndDeletedAtIsNull(id, productId)
                .orElseThrow(() -> new NotFoundException(MessageConstant.Stock.OPTION_NOT_FOUND));
    }

    private static String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String requiredCode(ProductOptionRequest request) {
        String code = normalize(request.productCode());
        if (code == null) {
            throw new BadRequestException("Product option code is required");
        }
        return code;
    }

    private void requireUniqueCode(String productCode, Long excludingId) {
        boolean exists = excludingId == null
                ? productOptionsRepository.existsByProductCodeIgnoreCase(productCode)
                : productOptionsRepository.existsByProductCodeIgnoreCaseAndIdNot(productCode, excludingId);
        if (exists) {
            throw new ConflictException(MessageConstant.Product.OPTION_CODE_EXISTS);
        }
    }

    private void requireUniqueBarcode(String caseBarcode, Long excludingId) {
        if (!StringUtils.hasText(caseBarcode)) {
            return;
        }
        boolean exists = excludingId == null
                ? productOptionsRepository.existsByCaseBarcodeIgnoreCaseAndDeletedAtIsNull(caseBarcode)
                : productOptionsRepository.existsByCaseBarcodeIgnoreCaseAndDeletedAtIsNullAndIdNot(caseBarcode, excludingId);
        if (exists) {
            throw new ConflictException("Case barcode '" + caseBarcode + "' is already in use");
        }
    }

    private void apply(ProductOptionsEntity option, ProductOptionRequest request, String productCode, String caseBarcode) {
        option.setProductCode(productCode);
        option.setUnitPrice(request.unitPrice());
        if (request.quantity() != null) {
            option.setQuantity(request.quantity());
        }
        if (request.unitType() != null) {
            option.setUnitType(request.unitType());
        }
        if (request.unitsPerCase() != null) {
            option.setUnitsPerCase(request.unitsPerCase());
        }
        option.setCasePrice(request.casePrice());
        option.setCaseBarcode(caseBarcode);
        if (request.requiresSerial() != null) {
            option.setRequiresSerial(request.requiresSerial());
        }
        if (request.fileMediaId() != null) {
            option.setFileMedia(fileMediaService.requireImage(request.fileMediaId()));
        }
    }

    private ProductOptionRequest withImage(ProductOptionRequest request, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return request;
        }
        return new ProductOptionRequest(request.productCode(),
                request.unitPrice(), request.quantity(), request.unitType(), request.unitsPerCase(),
                request.casePrice(), request.caseBarcode(), request.requiresSerial(),
                fileMediaService.store(image).getId());
    }

    ProductOptionResponse toResponse(ProductOptionsEntity entity) {
        FileMediaEntity fileMedia = entity.getFileMedia();
        return new ProductOptionResponse(
                entity.getId(),
                entity.getProduct().getId(),
                entity.getProductCode(),
                entity.getUnitPrice(),
                entity.getQuantity(),
                entity.getUnitType(),
                entity.getUnitsPerCase(),
                entity.getCasePrice(),
                entity.getCaseBarcode(),
                entity.isRequiresSerial(),
                fileMedia == null ? null : fileMedia.getId(),
                fileMedia == null ? null : fileMedia.getFilePath()
        );
    }
}
