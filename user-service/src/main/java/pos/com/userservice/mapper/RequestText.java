package pos.com.userservice.mapper;

import org.mapstruct.Named;

public class RequestText {

    private RequestText() {
    }

    @Named("trim")
    public static String trim(String value) {
        return value == null ? null : value.trim();
    }

    @Named("trimToNull")
    public static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
