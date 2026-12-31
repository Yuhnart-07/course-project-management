package vn.edu.ptit.courseproject.academic.account;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.account.domain.TemporaryPasswordGenerator;
import vn.edu.ptit.courseproject.academic.authentication.domain.PasswordPolicy;

import static org.assertj.core.api.Assertions.assertThat;

class TemporaryPasswordGeneratorTest {

    @Test
    void generatesDistinctPasswordsMeetingUtf8Policy() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            String pwd = TemporaryPasswordGenerator.generate();
            assertThat(PasswordPolicy.isValidLength(pwd)).isTrue();
            assertThat(pwd).matches(".*[A-Z].*");
            assertThat(pwd).matches(".*[a-z].*");
            assertThat(pwd).matches(".*[0-9].*");
            generated.add(pwd);
        }
        assertThat(generated).hasSize(20);
    }
}
