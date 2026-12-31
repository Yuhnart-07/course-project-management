package vn.edu.ptit.courseproject.academic.authentication;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.audit.application.AcademicJson;
import vn.edu.ptit.courseproject.academic.authentication.domain.PasswordPolicy;
import vn.edu.ptit.courseproject.academic.report.domain.CsvFormulaSanitizer;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {

    @Test
    void enforcesLength10To15AndRequiresAtLeastOneDigit() {
        assertThat(PasswordPolicy.isValidLength(null)).isFalse();
        assertThat(PasswordPolicy.isValidLength("")).isFalse();
        assertThat(PasswordPolicy.isValidLength("          ")).isFalse(); // blank
        assertThat(PasswordPolicy.isValidLength("abcdefg12")).isFalse(); // 9 chars
        assertThat(PasswordPolicy.isValidLength("abcdefghij")).isFalse(); // 10 chars, no digit
        assertThat(PasswordPolicy.isValidLength("abcdefgh\n1")).isFalse(); // control char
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

    @Test
    void escapesControlCharactersInJsonAndNeutralizesCsvFormulas() {
        assertThat(AcademicJson.quote("a\nb\rc\t\"\\")).isEqualTo("\"a\\nb\\rc\\t\\\"\\\\\"");
        assertThat(AcademicJson.quote(null)).isEqualTo("null");
        assertThat(CsvFormulaSanitizer.sanitizeCell(" =SUM(1,2)")).isEqualTo("\"' =SUM(1,2)\"");
        assertThat(CsvFormulaSanitizer.sanitizeCell("\n=cmd")).isEqualTo("\"'\n=cmd\"");
        assertThat(CsvFormulaSanitizer.sanitizeCell("\t+1")).isEqualTo("'\t+1");
    }
}
