package pos.com.catalogservice.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pos.com.catalogservice.cache.CatalogCache;
import pos.com.catalogservice.cache.CatalogCacheInvalidation;
import pos.com.catalogservice.dto.SupplierRequest;
import pos.com.catalogservice.dto.SupplierResponse;
import pos.com.catalogservice.entity.FileMediaEntity;
import pos.com.catalogservice.entity.SupplierEntity;
import pos.com.catalogservice.repository.SupplierRepository;
import pos.com.catalogservice.specification.SupplierSpecification;
import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.service.BaseService;

@Service
public class SupplierService extends BaseService {

    private final SupplierRepository supplierRepository;
    private final FileMediaService fileMediaService;
    private final CatalogCache catalogCache;
    private final CatalogCacheInvalidation cacheInvalidation;

    public SupplierService(SupplierRepository supplierRepository,
                           FileMediaService fileMediaService, CatalogCache catalogCache,
                           CatalogCacheInvalidation cacheInvalidation) {
        this.supplierRepository = supplierRepository;
        this.fileMediaService = fileMediaService;
        this.catalogCache = catalogCache;
        this.cacheInvalidation = cacheInvalidation;
    }

    @Transactional
    public StructureRS create(SupplierRequest request, MultipartFile image) {
        return create(withImage(request, image));
    }

    @Transactional
    public StructureRS create(SupplierRequest request) {
        SupplierEntity entity = new SupplierEntity();
        apply(entity, request);

        SupplierEntity saved = supplierRepository.save(entity);
        return response(HttpStatus.CREATED, MessageConstant.Supplier.CREATED, toResponse(saved));
    }

    public StructureRS get(Long id) {
        return response(catalogCache.supplier(id, () -> toResponse(requireSupplier(id))));
    }

    @Transactional(readOnly = true)
    public StructureRS list(String query, Pageable pageable) {
        Page<SupplierResponse> page = supplierRepository
                .findAll(SupplierSpecification.search(query), pageable)
                .map(this::toResponse);
        return response(page.getContent(), page);
    }

    @Transactional
    public StructureRS update(Long id, SupplierRequest request) {
        SupplierEntity entity = requireSupplier(id);
        String previousName = entity.getName();
        apply(entity, request);
        SupplierEntity saved = supplierRepository.saveAndFlush(entity);
        cacheInvalidation.evictSupplier(id, !java.util.Objects.equals(previousName, saved.getName()));
        return response(HttpStatus.OK, MessageConstant.Supplier.UPDATED, toResponse(saved));
    }

    @Transactional
    public StructureRS update(Long id, SupplierRequest request, MultipartFile image) {
        return update(id, withImage(request, image));
    }

    /** Matches POS-SYSTEM_1: "delete" is really a soft delete that also deactivates the supplier. */
    @Transactional
    public StructureRS delete(Long id) {
        SupplierEntity entity = requireSupplier(id);
        entity.deactivate();
        entity.markDeleted("system");
        supplierRepository.save(entity);
        cacheInvalidation.evictSupplier(id, false);
        return response(HttpStatus.OK, MessageConstant.Supplier.DEACTIVATED);
    }

    @Transactional
    public StructureRS activate(Long id) {
        SupplierEntity entity = requireSupplier(id);
        entity.activate();
        SupplierEntity saved = supplierRepository.saveAndFlush(entity);
        cacheInvalidation.evictSupplier(id, false);
        return response(HttpStatus.OK, MessageConstant.Supplier.ACTIVATED, toResponse(saved));
    }

    @Transactional
    public StructureRS deactivate(Long id) {
        SupplierEntity entity = requireSupplier(id);
        entity.deactivate();
        SupplierEntity saved = supplierRepository.saveAndFlush(entity);
        cacheInvalidation.evictSupplier(id, false);
        return response(HttpStatus.OK, MessageConstant.Supplier.DEACTIVATED, toResponse(saved));
    }

    private void apply(SupplierEntity entity, SupplierRequest request) {
        entity.setName(request.name().trim());
        entity.setNameKh(request.nameKh().trim());
        entity.setContactName(trimToNull(request.contactName()));
        entity.setEmail(trimToNull(request.email()));
        entity.setPhone(trimToNull(request.phone()));
        entity.setAddress(trimToNull(request.address()));
        if (request.fileMediaId() != null) {
            entity.setFileMedia(fileMediaService.requireImage(request.fileMediaId()));
        }
    }

    private SupplierEntity requireSupplier(Long id) {
        return supplierRepository.findById(id)
                .filter(supplier -> !supplier.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Supplier.NOT_FOUND));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private SupplierRequest withImage(SupplierRequest request, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return request;
        }
        return new SupplierRequest(request.name(), request.nameKh(), request.contactName(), request.email(), request.phone(),
                request.address(), fileMediaService.store(image).getId());
    }

    private SupplierResponse toResponse(SupplierEntity entity) {
        FileMediaEntity fileMedia = entity.getFileMedia();
        return new SupplierResponse(
                entity.getId(),
                entity.getName(),
                entity.getNameKh(),
                entity.getContactName(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getAddress(),
                entity.isActive(),
                fileMedia == null ? null : fileMedia.getId(),
                fileMedia == null ? null : fileMedia.getFilePath(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
