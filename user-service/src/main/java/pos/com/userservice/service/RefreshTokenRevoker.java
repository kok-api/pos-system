package pos.com.userservice.service;

public interface RefreshTokenRevoker {

    void revokeAllForUser(Long userId);
}
