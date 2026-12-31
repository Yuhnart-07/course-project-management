package vn.edu.ptit.courseproject.academic.authentication.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.academic.authentication.domain.AccountRecord;
import vn.edu.ptit.courseproject.academic.authentication.domain.AuthAccountRepository;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;

@NullMarked
@Repository
@Conditional(AcademicDatabaseCondition.class)
public class JdbcAuthAccountRepository implements AuthAccountRepository {
    private static final String BASE_SELECT = """
            SELECT u.id,
                   a.username,
                   u.email,
                   u.full_name,
                   u.user_type,
                   sp.student_code,
                   a.password_hash,
                   a.must_change_password,
                   a.credentials_version,
                   a.enabled
            FROM users u
            JOIN accounts a ON a.user_id = u.id
            LEFT JOIN student_profiles sp ON sp.user_id = u.id
            """;

    private final JdbcTemplate jdbc;

    public JdbcAuthAccountRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<AccountRecord> findByUsername(String username) {
        List<AccountRecord> rows = jdbc.query(
                BASE_SELECT + " WHERE LOWER(a.username) = LOWER(?)",
                JdbcAuthAccountRepository::mapRow,
                username);
        return rows.stream().findFirst();
    }

    @Override
    public Optional<AccountRecord> findByUserId(Long userId) {
        List<AccountRecord> rows = jdbc.query(
                BASE_SELECT + " WHERE u.id = ?",
                JdbcAuthAccountRepository::mapRow,
                userId);
        return rows.stream().findFirst();
    }

    @Override
    public Optional<AccountRecord> findByUserIdForUpdate(Long userId) {
        List<AccountRecord> rows = jdbc.query(
                BASE_SELECT + " WHERE u.id = ? FOR UPDATE OF a",
                JdbcAuthAccountRepository::mapRow,
                userId);
        return rows.stream().findFirst();
    }

    @Override
    public void updatePassword(
            Long userId,
            String newPasswordHash,
            boolean mustChangePassword,
            int newCredentialsVersion,
            Instant updatedAt) {
        jdbc.update(
                """
                UPDATE accounts
                SET password_hash = ?,
                    must_change_password = ?,
                    credentials_version = ?,
                    updated_at = ?
                WHERE user_id = ?
                """,
                newPasswordHash,
                mustChangePassword,
                newCredentialsVersion,
                OffsetDateTime.ofInstant(updatedAt, ZoneOffset.UTC),
                userId);
    }

    private static AccountRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new AccountRecord(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("full_name"),
                UserType.valueOf(rs.getString("user_type")),
                rs.getString("student_code"),
                rs.getString("password_hash"),
                rs.getBoolean("must_change_password"),
                rs.getInt("credentials_version"),
                rs.getBoolean("enabled"));
    }
}
