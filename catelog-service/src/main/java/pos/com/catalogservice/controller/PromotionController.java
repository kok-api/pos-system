package pos.com.catalogservice.controller;


import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pos.com.catalogservice.dto.PromotionRequest;
import pos.com.catalogservice.service.PromotionService;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;

@RestController
@RequestMapping("/api/v1/promotions")
public class PromotionController extends BaseController {

    private final PromotionService promotionService;

    public PromotionController(PromotionService promotionService) {
        this.promotionService = promotionService;
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> create(@Valid @RequestBody PromotionRequest request) {
        return response(promotionService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StructureRS> update(@PathVariable Long id, @Valid @RequestBody PromotionRequest request) {
        return response(promotionService.update(id, request));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<StructureRS> getAllByProduct(@PathVariable Long productId) {
        return response(promotionService.listByProduct(productId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<StructureRS> delete(@PathVariable Long id) {
        return response(promotionService.delete(id));
    }
}
