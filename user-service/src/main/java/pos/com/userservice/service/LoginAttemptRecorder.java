package pos.com.userservice.service;

import org.springframework.stereotype.Component;
import pos.com.userservice.entity.LoginAttemptEntity;
import pos.com.userservice.repository.LoginAttemptRepository;

@Component
class LoginAttemptRecorder {

    private static final int MAX_IP_ADDRESS_LENGTH = 45;

    private final LoginAttemptRepository loginAttemptRepository;

    LoginAttemptRecorder(LoginAttemptRepository loginAttemptRepository) {
        this.loginAttemptRepository = loginAttemptRepository;
    }

    void recordSuccess(Long userId, String email, String ipAddress) {
        record(userId, email, ipAddress, true, null);
    }

    void recordFailure(Long userId, String email, String ipAddress, String failureReason) {
        record(userId, email, ipAddress, false, failureReason);
    }

    private void record(Long userId, String email, String ipAddress, boolean successful, String failureReason) {
        LoginAttemptEntity attempt = new LoginAttemptEntity();
        attempt.setUserId(userId);
        attempt.setEmail(email);
        attempt.setIpAddress(limitAddressLength(ipAddress));
        attempt.setSuccessful(successful);
        attempt.setFailureReason(failureReason);
        loginAttemptRepository.save(attempt);
    }

    private String limitAddressLength(String ipAddress) {
        if (ipAddress == null || ipAddress.length() <= MAX_IP_ADDRESS_LENGTH) {
            return ipAddress;
        }
        return ipAddress.substring(0, MAX_IP_ADDRESS_LENGTH);
    }
}
