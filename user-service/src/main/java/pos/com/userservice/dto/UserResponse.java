package pos.com.userservice.dto;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String username,
        String phoneNumber,
        String gender,
        Long roleId,
        String roleName,
        Long fileMediaId,
        String imagePath,
        boolean verifyUser,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
