package pos.com.userservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pos.com.userservice.config.OpenApiConfig;
import pos.com.userservice.dto.ChangePasswordRequest;
import pos.com.userservice.dto.SetRoleRequest;
import pos.com.userservice.dto.UpdateUserForm;
import pos.com.userservice.dto.UpdateUserRequest;
import pos.com.userservice.dto.UserAddressRequest;
import pos.com.userservice.security.AuthenticatedUser;
import pos.com.userservice.service.UserAddressService;
import pos.com.userservice.service.UserService;

@RestController
@RequestMapping("/api/v1/users")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class UserController extends BaseController {

    private final UserService userService;
    private final UserAddressService userAddressService;

    public UserController(UserService userService, UserAddressService userAddressService) {
        this.userService = userService;
        this.userAddressService = userAddressService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('READ_OWN_PROFILE')")
    public ResponseEntity<StructureRS> me(@AuthenticationPrincipal AuthenticatedUser user) {
        return response(userService.get(user.userId()));
    }

    @PutMapping(value = "/me", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('UPDATE_OWN_PROFILE')")
    public ResponseEntity<StructureRS> updateMe(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return response(userService.update(user.userId(), request));
    }

    @PutMapping(value = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('UPDATE_OWN_PROFILE')")
    @Operation(requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                    schema = @Schema(implementation = UpdateUserForm.class))))
    public ResponseEntity<StructureRS> updateMeMultipart(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Parameter(hidden = true) @Valid @ModelAttribute UpdateUserForm form
    ) {
        return response(userService.updateMultipart(user.userId(), form.profile(), form.file()));
    }

    @PutMapping("/me/password")
    @PreAuthorize("hasAuthority('CHANGE_OWN_PASSWORD')")
    public ResponseEntity<StructureRS> changePassword(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        return response(userService.changePassword(user.userId(), request));
    }

    @GetMapping("/me/addresses")
    @PreAuthorize("hasAuthority('MANAGE_OWN_ADDRESSES')")
    public ResponseEntity<StructureRS> listAddresses(@AuthenticationPrincipal AuthenticatedUser user) {
        return response(userAddressService.list(user.userId()));
    }

    @PostMapping("/me/addresses")
    @PreAuthorize("hasAuthority('MANAGE_OWN_ADDRESSES')")
    public ResponseEntity<StructureRS> addAddress(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UserAddressRequest request
    ) {
        return response(userAddressService.add(user.userId(), request));
    }

    @PutMapping("/me/addresses/{addressId}")
    @PreAuthorize("hasAuthority('MANAGE_OWN_ADDRESSES')")
    public ResponseEntity<StructureRS> updateAddress(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long addressId,
            @Valid @RequestBody UserAddressRequest request
    ) {
        return response(userAddressService.update(user.userId(), addressId, request));
    }

    @DeleteMapping("/me/addresses/{addressId}")
    @PreAuthorize("hasAuthority('MANAGE_OWN_ADDRESSES')")
    public ResponseEntity<StructureRS> removeAddress(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long addressId
    ) {
        return response(userAddressService.remove(user.userId(), addressId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('READ_USER')")
    public ResponseEntity<StructureRS> get(@PathVariable Long id) {
        return response(userService.get(id));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('ASSIGN_USER_ROLE')")
    public ResponseEntity<StructureRS> setRole(@PathVariable Long id, @Valid @RequestBody SetRoleRequest request) {
        return response(userService.setRole(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('DELETE_USER')")
    public ResponseEntity<StructureRS> delete(@PathVariable Long id) {
        return response(userService.softDelete(id));
    }
}
