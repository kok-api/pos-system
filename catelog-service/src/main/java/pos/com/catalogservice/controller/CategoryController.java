package pos.com.catalogservice.controller;


import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import pos.com.catalogservice.dto.CategoryRequest;
import pos.com.catalogservice.service.CategoryService;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;

@RestController
@RequestMapping("/api/v1/categories")
@Validated
public class CategoryController extends BaseController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> create(@Valid @RequestBody CategoryRequest request) {
        return response(categoryService.create(request));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> createMultipart(
            @RequestParam @NotBlank @Size(max = 100) String name,
            @RequestParam @NotBlank @Size(max = 100) String nameKh,
            @RequestParam(required = false) @Size(max = 500) String description,
            @RequestPart(value = "file", required = false) MultipartFile file
    ) {
        return response(categoryService.create(new CategoryRequest(name, nameKh, description, null), file));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StructureRS> get(@PathVariable Long id) {
        return response(categoryService.get(id));
    }

    @GetMapping
    public ResponseEntity<StructureRS> list(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return response(categoryService.list(query, pageable));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StructureRS> update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return response(categoryService.update(id, request));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StructureRS> updateMultipart(
            @PathVariable Long id,
            @RequestParam @NotBlank @Size(max = 100) String name,
            @RequestParam @NotBlank @Size(max = 100) String nameKh,
            @RequestParam(required = false) @Size(max = 500) String description,
            @RequestPart(value = "file", required = false) MultipartFile file
    ) {
        return response(categoryService.update(id, new CategoryRequest(name, nameKh, description, null), file));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<StructureRS> delete(@PathVariable Long id) {
        return response(categoryService.delete(id));
    }
}
