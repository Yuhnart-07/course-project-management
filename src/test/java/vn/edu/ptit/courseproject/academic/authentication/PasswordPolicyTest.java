package vn.edu.ptit.courseproject.academic.authentication;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.authentication.domain.PasswordPolicy;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {

    @Test
    void enforcesLength10To15AndRequiresAtLeastOneDigit() {
        assertThat(PasswordPolicy.isValidLength(null)).isFalse();
        assertThat(PasswordPolicy.isValidLength("")).isFalse();
        assertThat(PasswordPolicy.isValidLength("abcdefg12")).isFalse(); // 9 chars
        assertThat(PasswordPolicy.isValidLength("abcdefghij")).isFalse(); // 10 chars, no digit
        assertThat(PasswordPolicy.isValidLength("abcdefgh12")).isTrue(); // 10 chars with digit
        assertThat(PasswordPolicy.isValidLength("abcdefghijklm12")).isTrue(); // 15 chars with digit
        assertThat(PasswordPolicy.isValidLength("abcdefghijklmn12")).isFalse(); // 16 chars
    }

    @Test
    void countsMultibyteVietnameseCharactersByUtf8Bytes() {
        assertThat(PasswordPolicy.utf8ByteLength("ế".repeat(3))).isEqualTo(9);
        assertThat(PasswordPolicy.isValidLength("mậtkhẩumới1")).isTrue(); // 11 chars with digit
        assertThat(PasswordPolicy.isValidLength("mậtkhẩumớikhông")).isFalse(); // 15 chars without digit
    }
}
