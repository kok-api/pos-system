package pos.com.userservice.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pos.com.common.exception.httpstatus.BadRequestException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordLengthTests {

    @ParameterizedTest
    @CsvSource({"x, 72", "é, 36", "🔑, 18"})
    void acceptsExactly72Utf8Bytes(String character, int count) {
        assertThatCode(() -> PasswordLength.requireSupported(character.repeat(count))).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({"x, 72", "é, 36", "🔑, 18"})
    void rejects73Utf8Bytes(String character, int count) {
        assertThatThrownBy(() -> PasswordLength.requireSupported(character.repeat(count) + "x"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("72 bytes");
    }
}
