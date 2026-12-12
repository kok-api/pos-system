package pos.com.userservice.dto;

import java.time.LocalDateTime;

public record DeviceResponse(
        Long id,
        String platform,
        String model,
        String pushToken,
        LocalDateTime lastSeen
) {
}
