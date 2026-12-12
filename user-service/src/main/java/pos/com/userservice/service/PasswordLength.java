package pos.com.userservice.service;

import pos.com.common.exception.httpstatus.BadRequestException;

import java.nio.charset.StandardCharsets;

final class PasswordLength {

    private static final int BCRYPT_MAX_BYTES = 72;

    private PasswordLength() {
    }

    static void requireSupported(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BadRequestException("Password must not exceed " + BCRYPT_MAX_BYTES + " bytes in UTF-8");
        }
    }
}
