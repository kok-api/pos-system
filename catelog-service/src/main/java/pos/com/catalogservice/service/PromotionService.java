package pos.com.catalogservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pos.com.catalogservice.dto.PromotionRequest;
import pos.com.catalogservice.dto.PromotionResponse;
import pos.com.catalogservice.entity.ProductOptionsEntity;
import pos.com.catalogservice.entity.PromotionEntity;
import pos.com.catalogservice.enums.PromotionType;
import pos.com.catalogservice.repository.ProductOptionsRepository;
import pos.com.catalogservice.repository.PromotionRepository;
import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.service.BaseService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PromotionService extends BaseService {

    private final PromotionRepository promotionRepository;
    private final ProductOptionsRepository productOptionsRepository;

    public PromotionService(PromotionRepository promotionRepository, ProductOptionsRepository productOptionsRepository) {
        this.promotionRepository = promotionRepository;
        this.productOptionsRepository = productOptionsRepository;
    }

    @Transactional
    public StructureRS create(PromotionRequest request) {
        validatePromotion(request);

        PromotionEntity entity = new PromotionEntity();
        apply(entity, request);

        PromotionEntity saved = promotionRepository.save(entity);
        return response(HttpStatus.CREATED, MessageConstant.Promotion.CREATED, toResponse(saved));
    }

    @Transactional
    public StructureRS update(Long id, PromotionRequest request) {
        validatePromotion(request);

        PromotionEntity entity = requirePromotion(id);
        apply(entity, request);

        return response(HttpStatus.OK, MessageConstant.Promotion.UPDATED, toResponse(promotionRepository.save(entity)));
    }

    public StructureRS listByProduct(Long productId) {
        List<PromotionResponse> promotions = promotionRepository.findActiveByProductId(productId, LocalDateTime.now())
                .stream()
                .map(this::toResponse)
                .toList();
        return response(HttpStatus.OK, MessageConstant.Promotion.LIST_RETRIEVED, promotions);
    }

    @Transactional
    public StructureRS delete(Long id) {
        PromotionEntity entity = requirePromotion(id);
        entity.setActive(false);
        entity.markDeleted("system");
        promotionRepository.save(entity);
        return response(HttpStatus.OK, MessageConstant.DELETED);
    }

    private void apply(PromotionEntity entity, PromotionRequest request) {
        entity.setDiscountAmount(request.discountAmount());
        entity.setDiscountType(request.discountType());
        entity.setQuantity(request.quantity() == null ? 0 : request.quantity());
        entity.setStartDate(request.startDate());
        entity.setEndDate(request.endDate());
        entity.setActive(request.active() == null || request.active());
        entity.setProductOptions(resolveOptions(request.productOptionIds()));
    }

    private Set<ProductOptionsEntity> resolveOptions(Set<Long> optionIds) {
        if (optionIds == null || optionIds.isEmpty() || optionIds.stream().anyMatch(Objects::isNull)) {
            throw new BadRequestException(MessageConstant.Promotion.OPTION_REFERENCE_INVALID);
        }
        Set<ProductOptionsEntity> options = new HashSet<>(productOptionsRepository.findAllById(optionIds));
        if (options.size() != optionIds.size()
                || options.stream().anyMatch(option -> option.isDeleted() || option.getProduct().isDeleted())) {
            throw new BadRequestException(MessageConstant.Promotion.OPTION_REFERENCE_INVALID);
        }
        return options;
    }

    private void validatePromotion(PromotionRequest request) {
        if (request.startDate() == null || request.endDate() == null || !request.startDate().isBefore(request.endDate())) {
            throw new BadRequestException(MessageConstant.Promotion.INVALID_DATE_RANGE);
        }
        if (request.discountType() == PromotionType.PERCENTAGE && request.discountAmount() != null
                && request.discountAmount().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Percentage discount must not exceed 100");
        }
    }

    private PromotionEntity requirePromotion(Long id) {
        return promotionRepository.findById(id)
                .filter(promotion -> !promotion.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.Promotion.NOT_FOUND));
    }

    private PromotionResponse toResponse(PromotionEntity entity) {
        return new PromotionResponse(
                entity.getId(),
                entity.getDiscountAmount(),
                entity.getDiscountType(),
                entity.getQuantity(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.isActive(),
                entity.getProductOptions().stream()
                        .filter(option -> !option.isDeleted() && !option.getProduct().isDeleted())
                        .map(ProductOptionsEntity::getProductCode)
                        .collect(Collectors.toSet())
        );
    }
}
