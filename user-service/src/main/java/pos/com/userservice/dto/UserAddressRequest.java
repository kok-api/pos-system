package pos.com.userservice.dto;

import jakarta.validation.constraints.Size;

public record UserAddressRequest(
        @Size(max = 100) String district,
        @Size(max = 100) String commune,
        @Size(max = 150) String street,
        @Size(max = 100) String village,
        @Size(max = 100) String city,
        @Size(max = 50) String houseNumber,
        @Size(max = 20) String phoneNumber
) {
}
