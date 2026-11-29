package pos.com.catalogservice.service;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pos.com.catalogservice.cache.CatalogCache;
import pos.com.catalogservice.cache.CatalogCacheInvalidation;
import pos.com.catalogservice.dto.CategoryRequest;
import pos.com.catalogservice.dto.CategoryResponse;
import pos.com.catalogservice.entity.CategoryEntity;
import pos.com.catalogservice.entity.FileMediaEntity;
import pos.com.catalogservice.repository.CategoryRepository;
import pos.com.catalogservice.specification.CategorySpecification;
import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.service.BaseService;

@Service
public class CategoryService extends BaseService {

    private final CategoryRepository categoryRepository;
    private final FileMediaService fileMediaService;
    private final CatalogCache catalogCache;
    private final CatalogCacheInvalidation cacheInvalidation;

    public CategoryService(CategoryRepository categoryRepository,
                           FileMediaService fileMediaService, CatalogCache catalogCache,
                           CatalogCacheInvalidation cacheInvalidation) {
        this.categoryRepository = categoryRepository;
        this.fileMediaService = fileMediaService;
        this.catalogCache = catalogCache;
        this.cacheInvalidation = cacheInvalidation;
    }

    @Transactional
    public StructureRS create(CategoryRequest request, MultipartFile image) {
        return create(withImage(request, image));
    }

    @Transactional
    public StructureRS create(CategoryRequest request) {
        CategoryEntity entity = new CategoryEntity();
        entity.setName(request.name().trim());
        entity.setNameKh(request.nameKh().trim());
        entity.setDescription(request.description());
        if (request.fileMediaId() != null) {
            entity.setFileMedia(fileMediaService.requireImage(request.fileMediaId()));
        }

        CategoryEntity saved = categoryRepository.save(entity);
        return response(HttpStatus.CREATED, MessageConstant.Category.CREATED, toResponse(saved));
    }

    public StructureRS get(Long id) {
        return response(catalogCache.category(id, () -> toResponse(requireCategory(id))));
    }

    @Transactional(readOnly = true)
    public StructureRS list(String query, Pageable pageable) {
        Page<CategoryResponse> page = categoryRepository
                .findAll(CategorySpecification.search(query), pageable)
                .map(this::toResponse);
        return response(page.getContent(), page);
    }

    @Transactional
    public StructureRS update(Long id, CategoryRequest request) {
        CategoryEntity entity = requireCategory(id);
        String previousName = entity.getName();
        entity.setName(request.name().trim());
        entity.setNameKh(request.nameKh().trim());
        entity.setDescription(request.description());
        if (request.fileMediaId() != null) {
            entity.setFileMedia(fileMediaService.requireImage(request.fileMediaId()));
        }

        CategoryEntity saved = categoryRepository.saveAndFlush(entity);
        cacheInvalidation.evictCategory(id, !java.util.Objects.equals(previousName, saved.getName()));
        return response(HttpStatus.OK, MessageConstant.Category.UPDATED, toResponse(saved));
    }

    @Transactional
    public StructureRS update(Long id, CategoryRequest request, MultipartFile image) {
        return update(id, withImage(request, image));
    }

    @Transactional
    public StructureRS delete(Long id) {
        CategoryEntity entity = requireCategory(id);
        entity.markDeleted("system");
        categoryRepository.save(entity);
        cacheInvalidation.evictCategory(id, false);
        return response(HttpStatus.OK, MessageConstant.Category.DELETED);
    }

    private CategoryEntity requireCategory(Long id) {
        return categoryRepository.findById(id)
                .filter(category -> !category.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Category.NOT_FOUND));
    }

    private CategoryRequest withImage(CategoryRequest request, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return request;
        }
        return new CategoryRequest(request.name(), request.nameKh(), request.description(), fileMediaService.store(image).getId());
    }

    private CategoryResponse toResponse(CategoryEntity entity) {
        FileMediaEntity fileMedia = entity.getFileMedia();
        return new CategoryResponse(
                entity.getId(),
                entity.getName(),
                entity.getNameKh(),
                entity.getDescription(),
                fileMedia == null ? null : fileMedia.getId(),
                fileMedia == null ? null : fileMedia.getFilePath(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
