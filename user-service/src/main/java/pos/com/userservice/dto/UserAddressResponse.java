package pos.com.userservice.dto;

import java.time.LocalDateTime;

public record UserAddressResponse(
        Long id,
        String district,
        String commune,
        String street,
        String village,
        String city,
        String houseNumber,
        String phoneNumber,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
