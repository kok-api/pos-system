package pos.com.catalogservice.controller;


import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import pos.com.catalogservice.enums.UnitType;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.BadRequestException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pos.com.catalogservice.dto.ProductOptionRequest;
import pos.com.catalogservice.dto.ProductCreateRequest;
import pos.com.catalogservice.dto.ProductRequest;
import pos.com.catalogservice.service.ProductOptionsService;
import pos.com.catalogservice.service.ProductService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/products")
@Validated
public class ProductController extends BaseController {

    private final ProductService productService;
    private final ProductOptionsService productOptionsService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public ProductController(ProductService productService, ProductOptionsService productOptionsService, ObjectMapper objectMapper, Validator validator) {
        this.productService = productService;
        this.productOptionsService = productOptionsService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> create(@Valid @RequestBody ProductCreateRequest request) {
        return response(productService.create(request));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> createMultipart(
            @RequestParam @NotNull Long categoryId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam @NotBlank @Size(max = 200) String name,
            @RequestParam @NotBlank @Size(max = 200) String nameKh,
            @RequestParam(required = false) @Size(max = 1000) String description,
            @Parameter(description = "Optional JSON array of initial product options.")
            @RequestParam(defaultValue = "[]") String options,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        List<ProductOptionRequest> parsedOptions = parseOptions(options);
        parsedOptions.forEach(option -> {
            var violations = validator.validate(option);
            if (!violations.isEmpty()) {
                throw new BadRequestException(violations.iterator().next().getMessage());
            }
        });
        ProductCreateRequest request = new ProductCreateRequest(categoryId, supplierId, name, nameKh, description, null, parsedOptions);
        return response(productService.create(request, file));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StructureRS> get(@PathVariable Long id) {
        return response(productService.get(id));
    }

    @GetMapping
    public ResponseEntity<StructureRS> list(@RequestParam(required = false) Long categoryId, @RequestParam(required = false) Long supplierId, @RequestParam(required = false) String searchTerm, @RequestParam(defaultValue = "1") @Min(1) int page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return response(productService.list(categoryId, supplierId, searchTerm, pageable));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StructureRS> update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return response(productService.update(id, request));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StructureRS> updateMultipart(
            @PathVariable Long id,
            @RequestParam @NotNull Long categoryId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam @NotBlank @Size(max = 200) String name,
            @RequestParam @NotBlank @Size(max = 200) String nameKh,
            @RequestParam(required = false) @Size(max = 1000) String description,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        ProductRequest request = new ProductRequest(categoryId, supplierId, name, nameKh, description, null);
        return response(productService.update(id, request, file));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<StructureRS> delete(@PathVariable Long id) {
        return response(productService.delete(id));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<StructureRS> activate(@PathVariable Long id) {
        return response(productService.activate(id));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<StructureRS> deactivate(@PathVariable Long id) {
        return response(productService.deactivate(id));
    }

    @GetMapping("/{productId}/options")
    public ResponseEntity<StructureRS> listOptions(@PathVariable Long productId) {
        return response(productOptionsService.list(productId));
    }

    @GetMapping("/{productId}/options/{id}")
    public ResponseEntity<StructureRS> getOption(@PathVariable Long productId, @PathVariable Long id) {
        return response(productOptionsService.get(productId, id));
    }

    @PostMapping(value = "/{productId}/options", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> addOption(@PathVariable Long productId, @Valid @RequestBody ProductOptionRequest request) {
        return response(productOptionsService.addOption(productId, request));
    }

    @PostMapping(value = "/{productId}/options", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> addOptionMultipart(@PathVariable Long productId, @RequestParam @NotBlank @Size(max = 50) String productCode, @RequestParam @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal unitPrice, @RequestParam(required = false) @Min(0) Integer quantity, @RequestParam(required = false) UnitType unitType, @RequestParam(required = false) @Min(1) Integer unitsPerCase, @RequestParam(required = false) @DecimalMin(value = "0.0", inclusive = false) BigDecimal casePrice, @RequestParam(required = false) @Size(max = 50) String caseBarcode, @RequestParam(required = false) Boolean requiresSerial, @RequestPart(value = "file", required = false) MultipartFile file) {
        ProductOptionRequest request = optionRequest(productCode, unitPrice, quantity, unitType, unitsPerCase, casePrice, caseBarcode, requiresSerial);
        return response(productOptionsService.addOption(productId, request, file));
    }

    @PutMapping(value = "/{productId}/options/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StructureRS> updateOption(@PathVariable Long productId, @PathVariable Long id, @Valid @RequestBody ProductOptionRequest request) {
        return response(productOptionsService.update(productId, id, request));
    }

    @PutMapping(value = "/{productId}/options/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StructureRS> updateOptionMultipart(@PathVariable Long productId, @PathVariable Long id, @RequestParam @NotBlank @Size(max = 50) String productCode, @RequestParam @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal unitPrice, @RequestParam(required = false) @Min(0) Integer quantity, @RequestParam(required = false) UnitType unitType, @RequestParam(required = false) @Min(1) Integer unitsPerCase, @RequestParam(required = false) @DecimalMin(value = "0.0", inclusive = false) BigDecimal casePrice, @RequestParam(required = false) @Size(max = 50) String caseBarcode, @RequestParam(required = false) Boolean requiresSerial, @RequestPart(value = "file", required = false) MultipartFile file) {
        ProductOptionRequest request = optionRequest(productCode, unitPrice, quantity, unitType, unitsPerCase, casePrice, caseBarcode, requiresSerial);
        return response(productOptionsService.update(productId, id, request, file));
    }

    @DeleteMapping("/{productId}/options/{id}")
    public ResponseEntity<StructureRS> deleteOption(@PathVariable Long productId, @PathVariable Long id) {
        return response(productOptionsService.delete(productId, id));
    }

    private List<ProductOptionRequest> parseOptions(String options) {
        try {
            List<ProductOptionRequest> parsed = objectMapper.readValue(options, new TypeReference<>() {
            });
            if (parsed == null) {
                return List.of();
            }
            if (parsed.stream().anyMatch(Objects::isNull)) {
                throw new BadRequestException("Product options cannot contain null entries");
            }
            return parsed;
        } catch (JacksonException exception) {
            throw new BadRequestException("The options form field must contain a JSON array");
        }
    }

    private ProductOptionRequest optionRequest(String productCode, BigDecimal unitPrice, Integer quantity, UnitType unitType, Integer unitsPerCase, BigDecimal casePrice, String caseBarcode, Boolean requiresSerial) {
        ProductOptionRequest request = new ProductOptionRequest(productCode, unitPrice, quantity, unitType, unitsPerCase, casePrice, caseBarcode, requiresSerial, null);
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new BadRequestException(violations.iterator().next().getMessage());
        }
        return request;
    }
}
