package pos.com.catalogservice.controller;


import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pos.com.catalogservice.dto.SupplierRequest;
import pos.com.catalogservice.service.SupplierService;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;

@RestController
@RequestMapping("/api/v1/suppliers")
@Validated
public class SupplierController extends BaseController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> create(@Valid @RequestBody SupplierRequest request) {
        return response(supplierService.create(request));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<StructureRS> createMultipart(
            @RequestParam @NotBlank @Size(max = 200) String name,
            @RequestParam @NotBlank @Size(max = 200) String nameKh,
            @RequestParam(required = false) @Size(max = 100) String contactName,
            @RequestParam(required = false) @Email @Size(max = 150) String email,
            @RequestParam(required = false) @Size(max = 20) String phone,
            @RequestParam(required = false) @Size(max = 500) String address,
            @RequestPart(value = "file", required = false) MultipartFile file
    ) {
        SupplierRequest request = new SupplierRequest(name, nameKh, contactName, email, phone, address, null);
        return response(supplierService.create(request, file));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StructureRS> get(@PathVariable Long id) {
        return response(supplierService.get(id));
    }

    @GetMapping
    public ResponseEntity<StructureRS> list(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return response(supplierService.list(query, pageable));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StructureRS> update(@PathVariable Long id, @Valid @RequestBody SupplierRequest request) {
        return response(supplierService.update(id, request));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StructureRS> updateMultipart(
            @PathVariable Long id,
            @RequestParam @NotBlank @Size(max = 200) String name,
            @RequestParam @NotBlank @Size(max = 200) String nameKh,
            @RequestParam(required = false) @Size(max = 100) String contactName,
            @RequestParam(required = false) @Email @Size(max = 150) String email,
            @RequestParam(required = false) @Size(max = 20) String phone,
            @RequestParam(required = false) @Size(max = 500) String address,
            @RequestPart(value = "file", required = false) MultipartFile file
    ) {
        SupplierRequest request = new SupplierRequest(name, nameKh, contactName, email, phone, address, null);
        return response(supplierService.update(id, request, file));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<StructureRS> delete(@PathVariable Long id) {
        return response(supplierService.delete(id));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<StructureRS> activate(@PathVariable Long id) {
        return response(supplierService.activate(id));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<StructureRS> deactivate(@PathVariable Long id) {
        return response(supplierService.deactivate(id));
    }
}
