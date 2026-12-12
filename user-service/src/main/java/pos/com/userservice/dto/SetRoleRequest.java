package pos.com.userservice.dto;

import jakarta.validation.constraints.NotNull;

public record SetRoleRequest(
        @NotNull
        Long roleId
) {
}
