package pos.com.userservice.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pos.com.userservice.config.OpenApiConfig;
import pos.com.userservice.dto.PermissionRequest;
import pos.com.userservice.service.PermissionService;

@RestController
@RequestMapping("/api/v1/permissions")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class PermissionController extends BaseController {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('CREATE_PERMISSION')")
    public ResponseEntity<StructureRS> create(@Valid @RequestBody PermissionRequest request) {
        return response(permissionService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('READ_PERMISSION')")
    public ResponseEntity<StructureRS> list() {
        return response(permissionService.list());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('UPDATE_PERMISSION')")
    public ResponseEntity<StructureRS> update(@PathVariable Long id, @Valid @RequestBody PermissionRequest request) {
        return response(permissionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('DELETE_PERMISSION')")
    public ResponseEntity<StructureRS> delete(@PathVariable Long id) {
        return response(permissionService.delete(id));
    }
}
