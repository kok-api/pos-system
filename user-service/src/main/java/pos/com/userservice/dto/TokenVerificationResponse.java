package pos.com.userservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import pos.com.common.constant.MessageConstant;
import pos.com.userservice.constant.UserServiceConstant;

import java.util.Map;

/**
 * Shape consumed by api-gateway's JwtAuthenticationFilter — field names must stay in sync
 * with pos.com.apigateway.dto.TokenVerificationResponse.
 */
public record TokenVerificationResponse(
        String message,
        String code,
        Map<String, Object> data,
        @JsonProperty("isError") boolean error
) {
    public static TokenVerificationResponse valid(Map<String, Object> data) {
        return new TokenVerificationResponse(
                MessageConstant.Authentication.TOKEN_VALID,
                UserServiceConstant.ResponseCode.TOKEN_VALID,
                data,
                false
        );
    }
}
