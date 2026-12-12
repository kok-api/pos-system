package pos.com.userservice.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import pos.com.common.controller.BaseController;
import pos.com.common.dto.StructureRS;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pos.com.userservice.config.OpenApiConfig;
import pos.com.userservice.dto.DeviceRequest;
import pos.com.userservice.security.AuthenticatedUser;
import pos.com.userservice.service.DeviceService;

@RestController
@RequestMapping("/api/v1/users/me/devices")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class DeviceController extends BaseController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @PostMapping
    public ResponseEntity<StructureRS> registerOrUpdate(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody DeviceRequest request
    ) {
        return response(deviceService.registerOrUpdate(user.userId(), request));
    }

    @GetMapping
    public ResponseEntity<StructureRS> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return response(deviceService.list(user.userId()));
    }

    @DeleteMapping("/{deviceId}")
    public ResponseEntity<StructureRS> unregister(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long deviceId
    ) {
        return response(deviceService.unregister(user.userId(), deviceId));
    }
}
