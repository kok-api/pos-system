package pos.com.userservice.util;

import pos.com.common.constant.MessageConstant;
import pos.com.userservice.constant.UserServiceConstant;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class TokenHashing {

    private TokenHashing() {
        throw new IllegalStateException(MessageConstant.Utility.CLASS_INSTANTIATION_NOT_ALLOWED);
    }

    public static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance(UserServiceConstant.HASH_ALGORITHM_SHA_256);
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(MessageConstant.Security.SHA_256_UNAVAILABLE, ex);
        }
    }
}
