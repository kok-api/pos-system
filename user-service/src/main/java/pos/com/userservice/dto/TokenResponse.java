package pos.com.userservice.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TokenResponse(
        String tokenType,
        String accessToken,
        LocalDateTime accessTokenExpiresAt,
        String refreshToken,
        LocalDateTime refreshTokenExpiresAt,
        Long userId,
        String email,
        List<String> roles,
        List<String> permissions
) {
}
