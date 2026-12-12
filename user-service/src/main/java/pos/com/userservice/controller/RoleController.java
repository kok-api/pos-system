package pos.com.userservice.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pos.com.userservice.config.OpenApiConfig;
import pos.com.userservice.dto.AssignPermissionsRequest;
import pos.com.userservice.dto.RoleRequest;
import pos.com.userservice.service.RoleService;

@RestController
@RequestMapping("/api/v1/roles")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class RoleController extends BaseController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('CREATE_ROLE')")
    public ResponseEntity<StructureRS> create(@Valid @RequestBody RoleRequest request) {
        return response(roleService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('READ_ROLE')")
    public ResponseEntity<StructureRS> list() {
        return response(roleService.list());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('READ_ROLE')")
    public ResponseEntity<StructureRS> get(@PathVariable Long id) {
        return response(roleService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('UPDATE_ROLE')")
    public ResponseEntity<StructureRS> update(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return response(roleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('DELETE_ROLE')")
    public ResponseEntity<StructureRS> delete(@PathVariable Long id) {
        return response(roleService.delete(id));
    }

    @PostMapping("/{id}/permissions")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('ASSIGN_ROLE_PERMISSION')")
    public ResponseEntity<StructureRS> assignPermissions(
            @PathVariable Long id,
            @Valid @RequestBody AssignPermissionsRequest request
    ) {
        return response(roleService.assignPermissions(id, request.permissionIds()));
    }

    @DeleteMapping("/{id}/permissions/{permissionId}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('REVOKE_ROLE_PERMISSION')")
    public ResponseEntity<StructureRS> revokePermission(@PathVariable Long id, @PathVariable Long permissionId) {
        return response(roleService.revokePermission(id, permissionId));
    }
}
