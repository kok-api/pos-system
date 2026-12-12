package pos.com.userservice.constant;

import pos.com.common.constant.MessageConstant;

/**
 * Technical constants used only by user-service.
 * User-facing text belongs in {@link MessageConstant}.
 */
public final class UserServiceConstant {

    private UserServiceConstant() {
        throw new IllegalStateException(MessageConstant.Utility.CLASS_INSTANTIATION_NOT_ALLOWED);
    }

    public static final String TOKEN_TYPE_BEARER = "Bearer";
    public static final String ACCESS_TOKEN_TYPE = "access";
    public static final String JWT_HEADER_TYPE = "JWT";
    public static final String JWT_HMAC_ALGORITHM = "HmacSHA256";
    public static final String HASH_ALGORITHM_SHA_256 = "SHA-256";
    public static final String OAUTH2_ERROR_INVALID_TOKEN = "invalid_token";
    public static final String ROLE_PREFIX = "ROLE_";
    public static final String DEFAULT_ROLE_CODE = "USER";
    public static final String ADMIN_ROLE_CODE = "ADMIN";

    public static final int VERIFICATION_CODE_LENGTH = 6;
    public static final int VERIFICATION_CODE_TTL_MINUTES = 10;
    public static final int MINIMUM_PASSWORD_LENGTH = 8;

    public static final class Claim {
        private Claim() {
        }

        public static final String JWT_ID = "jti";
        public static final String TOKEN_TYPE = "token_type";
        public static final String USER_ID = "user_id";
        public static final String ROLES = "roles";
        public static final String PERMISSIONS = "permissions";
    }

    public static final class FailureReason {
        private FailureReason() {
        }

        public static final String BAD_CREDENTIALS = "BAD_CREDENTIALS";
        public static final String ACCOUNT_LOCKED = "ACCOUNT_LOCKED";
        public static final String ACCOUNT_NOT_VERIFIED = "ACCOUNT_NOT_VERIFIED";
    }

    public static final class ResponseCode {
        private ResponseCode() {
        }

        public static final String TOKEN_VALID = "TOKEN_VALID";
    }

    public static final class ResponseField {
        private ResponseField() {
        }

        public static final String USER_ID = "userId";
        public static final String EMAIL = "email";
        public static final String ROLES = "roles";
        public static final String PERMISSIONS = "permissions";
        public static final String ISSUED_AT = "issuedAt";
        public static final String EXPIRES_AT = "expiresAt";
    }
}
