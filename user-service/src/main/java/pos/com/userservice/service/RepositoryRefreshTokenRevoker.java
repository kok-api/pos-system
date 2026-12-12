package pos.com.userservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pos.com.userservice.repository.RefreshTokenRepository;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
class RepositoryRefreshTokenRevoker implements RefreshTokenRevoker {

    private final RefreshTokenRepository refreshTokenRepository;

    RepositoryRefreshTokenRevoker(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Override
    @Transactional
    public void revokeAllForUser(Long userId) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId)
                .forEach(token -> token.setRevokedAt(now));
    }
}
