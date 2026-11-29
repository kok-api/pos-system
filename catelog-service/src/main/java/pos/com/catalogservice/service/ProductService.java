package pos.com.catalogservice.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pos.com.catalogservice.cache.CatalogCache;
import pos.com.catalogservice.cache.CatalogCacheInvalidation;
import pos.com.catalogservice.dto.ProductRequest;
import pos.com.catalogservice.dto.ProductCreateRequest;
import pos.com.catalogservice.dto.ProductResponse;
import pos.com.catalogservice.entity.CategoryEntity;
import pos.com.catalogservice.entity.ProductEntity;
import pos.com.catalogservice.entity.FileMediaEntity;
import pos.com.catalogservice.entity.SupplierEntity;
import pos.com.catalogservice.repository.CategoryRepository;
import pos.com.catalogservice.repository.ProductRepository;
import pos.com.catalogservice.repository.SupplierRepository;
import pos.com.catalogservice.specification.ProductSpecification;
import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.service.BaseService;

@Service
public class ProductService extends BaseService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductOptionsService productOptionsService;
    private final FileMediaService fileMediaService;
    private final CatalogCache catalogCache;
    private final CatalogCacheInvalidation cacheInvalidation;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            ProductOptionsService productOptionsService,
            FileMediaService fileMediaService,
            CatalogCache catalogCache,
            CatalogCacheInvalidation cacheInvalidation
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.supplierRepository = supplierRepository;
        this.productOptionsService = productOptionsService;
        this.fileMediaService = fileMediaService;
        this.catalogCache = catalogCache;
        this.cacheInvalidation = cacheInvalidation;
    }

    @Transactional
    public StructureRS create(ProductCreateRequest request, MultipartFile image) {
        return create(withImage(request, image));
    }

    @Transactional
    public StructureRS create(ProductCreateRequest request) {
        if (request == null) {
            throw new BadRequestException("Product request is required");
        }

        ProductEntity entity = new ProductEntity();
        entity.setCategory(requireCategory(request.categoryId()));
        entity.setSupplier(resolveSupplier(request.supplierId()));
        entity.setName(request.name().trim());
        entity.setNameKh(request.nameKh().trim());
        entity.setDescription(request.description());
        if (request.fileMediaId() != null) {
            entity.setFileMedia(fileMediaService.requireImage(request.fileMediaId()));
        }

        request.options().forEach(option -> productOptionsService.addToProduct(entity, option));

        ProductEntity saved = productRepository.save(entity);
        return response(HttpStatus.CREATED, MessageConstant.Product.CREATED, toResponse(saved));
    }

    public StructureRS get(Long id) {
        ProductResponse product = catalogCache.product(id, () -> toResponse(requireProduct(id)));
        return response(HttpStatus.OK, MessageConstant.Product.RETRIEVED, product);
    }

    @Transactional(readOnly = true)
    public StructureRS list(Long categoryId, Long supplierId, String searchTerm, Pageable pageable) {
        Page<ProductResponse> page = productRepository
                .findAll(ProductSpecification.filter(categoryId, supplierId, searchTerm), pageable)
                .map(this::toResponse);
        return response(page.getContent(), page);
    }

    @Transactional
    public StructureRS update(Long id, ProductRequest request) {
        ProductEntity entity = requireProduct(id);
        entity.setCategory(requireCategory(request.categoryId()));
        entity.setSupplier(resolveSupplier(request.supplierId()));
        entity.setName(request.name().trim());
        entity.setNameKh(request.nameKh().trim());
        entity.setDescription(request.description());
        if (request.fileMediaId() != null) {
            entity.setFileMedia(fileMediaService.requireImage(request.fileMediaId()));
        }

        ProductEntity saved = productRepository.saveAndFlush(entity);
        cacheInvalidation.evictProduct(id);
        return response(HttpStatus.OK, MessageConstant.Product.UPDATED, toResponse(saved));
    }

    @Transactional
    public StructureRS update(Long id, ProductRequest request, MultipartFile image) {
        return update(id, withImage(request, image));
    }

    @Transactional
    public StructureRS delete(Long id) {
        ProductEntity entity = requireProduct(id);
        entity.markDeleted("system");
        productRepository.save(entity);
        cacheInvalidation.evictProduct(id);
        return response(HttpStatus.OK, "Product deleted successfully");
    }

    @Transactional
    public StructureRS activate(Long id) {
        ProductEntity entity = requireProduct(id);
        entity.activate();
        ProductEntity saved = productRepository.saveAndFlush(entity);
        cacheInvalidation.evictProduct(id);
        return response(HttpStatus.OK, MessageConstant.Product.ACTIVATED, toResponse(saved));
    }

    @Transactional
    public StructureRS deactivate(Long id) {
        ProductEntity entity = requireProduct(id);
        entity.deactivate();
        ProductEntity saved = productRepository.saveAndFlush(entity);
        cacheInvalidation.evictProduct(id);
        return response(HttpStatus.OK, MessageConstant.Product.DEACTIVATED, toResponse(saved));
    }

    ProductEntity requireProduct(Long id) {
        return productRepository.findById(id)
                .filter(product -> !product.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Product.NOT_FOUND));
    }

    private CategoryEntity requireCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(category -> !category.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Category.NOT_FOUND));
    }

    private SupplierEntity resolveSupplier(Long supplierId) {
        if (supplierId == null) {
            return null;
        }
        return supplierRepository.findById(supplierId)
                .filter(supplier -> !supplier.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Supplier.NOT_FOUND));
    }

    private ProductCreateRequest withImage(ProductCreateRequest request, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return request;
        }
        return new ProductCreateRequest(request.categoryId(), request.supplierId(), request.name(), request.nameKh(),
                request.description(), fileMediaService.store(image).getId(), request.options());
    }

    private ProductRequest withImage(ProductRequest request, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return request;
        }
        return new ProductRequest(request.categoryId(), request.supplierId(), request.name(), request.nameKh(),
                request.description(), fileMediaService.store(image).getId());
    }

    private ProductResponse toResponse(ProductEntity entity) {
        CategoryEntity category = entity.getCategory();
        SupplierEntity supplier = entity.getSupplier();
        FileMediaEntity media = entity.getFileMedia();
        return new ProductResponse(
                entity.getId(),
                category.getId(),
                category.getName(),
                supplier == null ? null : supplier.getId(),
                supplier == null ? null : supplier.getName(),
                entity.getName(),
                entity.getNameKh(),
                entity.getDescription(),
                media == null ? null : media.getId(),
                media == null ? null : media.getFilePath(),
                entity.isActive(),
                entity.getProductOptions().stream()
                        .filter(option -> !option.isDeleted())
                        .map(productOptionsService::toResponse)
                        .toList(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
