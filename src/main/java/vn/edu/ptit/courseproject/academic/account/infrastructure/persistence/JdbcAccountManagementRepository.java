package vn.edu.ptit.courseproject.academic.account.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.ptit.courseproject.academic.account.domain.AccountManagementRepository;
import vn.edu.ptit.courseproject.academic.account.domain.ManagedAccount;
import vn.edu.ptit.courseproject.academic.contracts.dto.UserType;

@NullMarked
@Repository
@Conditional(AcademicDatabaseCondition.class)
public class JdbcAccountManagementRepository implements AccountManagementRepository {
    private static final String BASE_SELECT = """
            SELECT u.id,
                   a.username,
                   u.email,
                   u.full_name,
                   u.user_type,
                   sp.student_code,
                   a.enabled,
                   a.must_change_password,
                   a.credentials_version,
                   u.created_at,
                   GREATEST(u.updated_at, a.updated_at) AS updated_at
            FROM users u
            JOIN accounts a ON a.user_id = u.id
            LEFT JOIN student_profiles sp ON sp.user_id = u.id
            """;

    private final JdbcTemplate jdbc;

    public JdbcAccountManagementRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ManagedAccount> findPage(@Nullable String keyword, @Nullable UserType userType, int limit, int offset) {
        var sql = new StringBuilder(BASE_SELECT);
        var params = new ArrayList<Object>();
        appendFilters(sql, params, keyword, userType);
        sql.append(" ORDER BY u.id ASC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);
        return jdbc.query(sql.toString(), JdbcAccountManagementRepository::mapRow, params.toArray());
    }

    @Override
    public long count(@Nullable String keyword, @Nullable UserType userType) {
        var sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM users u
                JOIN accounts a ON a.user_id = u.id
                LEFT JOIN student_profiles sp ON sp.user_id = u.id
                """);
        var params = new ArrayList<Object>();
        appendFilters(sql, params, keyword, userType);
        Long total = jdbc.queryForObject(sql.toString(), Long.class, params.toArray());
        return total == null ? 0L : total;
    }

    @Override
    public java.util.Map<String, Long> resolveStudentCodes(Set<String> codes) {
        if (codes.isEmpty()) return java.util.Map.of();
        return jdbc.query("""
                select upper(sp.student_code), sp.user_id from student_profiles sp
                join accounts a on a.user_id=sp.user_id
                where upper(sp.student_code)=any(?) and a.enabled order by sp.user_id for share of sp, a
                """, ps -> ps.setArray(1, ps.getConnection().createArrayOf("text", codes.toArray())),
                rs -> {
                    var result = new java.util.HashMap<String, Long>();
                    while (rs.next()) {
                        if (result.put(rs.getString(1), rs.getLong(2)) != null)
                            throw new IllegalStateException("Ambiguous student code");
                    }
                    return result;
                });
    }

    @Override
    public Optional<ManagedAccount> findById(Long userId) {
        return jdbc.query(BASE_SELECT + " WHERE u.id = ?", JdbcAccountManagementRepository::mapRow, userId)
                .stream().findFirst();
    }

    @Override
    public Optional<ManagedAccount> findByIdForUpdate(Long userId) {
        return jdbc.query(BASE_SELECT + " WHERE u.id = ? FOR UPDATE OF u, a",
                        JdbcAccountManagementRepository::mapRow, userId)
                .stream().findFirst();
    }

    @Override
    public List<ManagedAccount> findAllByIds(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", Collections.nCopies(userIds.size(), "?"));
        return jdbc.query(
                BASE_SELECT + " WHERE u.id IN (" + placeholders + ") ORDER BY u.id ASC",
                JdbcAccountManagementRepository::mapRow,
                userIds.toArray());
    }

    @Override
    public boolean existsByUsername(String username) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM accounts WHERE LOWER(username) = LOWER(?)",
                Integer.class,
                username);
        return count != null && count > 0;
    }

    @Override
    public boolean existsByEmail(String email, @Nullable Long excludeUserId) {
        Integer count;
        if (excludeUserId == null) {
            count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)",
                    Integer.class,
                    email);
        } else {
            count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?) AND id <> ?",
                    Integer.class,
                    email,
                    excludeUserId);
        }
        return count != null && count > 0;
    }

    @Override
    public boolean existsByStudentCode(String studentCode, @Nullable Long excludeUserId) {
        Integer count;
        if (excludeUserId == null) {
            count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM student_profiles WHERE LOWER(student_code) = LOWER(?)",
                    Integer.class,
                    studentCode);
        } else {
            count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM student_profiles WHERE LOWER(student_code) = LOWER(?) AND user_id <> ?",
                    Integer.class,
                    studentCode,
                    excludeUserId);
        }
        return count != null && count > 0;
    }

    @Override
    public Long insertAccount(
            String username,
            String email,
            String fullName,
            UserType userType,
            @Nullable String studentCode,
            String passwordHash,
            Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        Long userId = jdbc.queryForObject(
                """
                INSERT INTO users(email, full_name, user_type, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                email,
                fullName,
                userType.name(),
                ts,
                ts);
        if (userId == null) {
            throw new IllegalStateException("Failed to insert user");
        }
        jdbc.update(
                """
                INSERT INTO accounts(user_id, username, password_hash, must_change_password, credentials_version, enabled, created_at, updated_at)
                VALUES (?, ?, ?, true, 1, true, ?, ?)
                """,
                userId,
                username,
                passwordHash,
                ts,
                ts);
        if (userType == UserType.STUDENT) {
            jdbc.update(
                    """
                    INSERT INTO student_profiles(user_id, student_code, created_at, updated_at)
                    VALUES (?, ?, ?, ?)
                    """,
                    userId,
                    studentCode,
                    ts,
                    ts);
        }
        return userId;
    }

    @Override
    public void updateProfile(
            Long userId,
            String email,
            String fullName,
            @Nullable String studentCode,
            UserType userType,
            Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                "UPDATE users SET email = ?, full_name = ?, updated_at = ? WHERE id = ?",
                email,
                fullName,
                ts,
                userId);
        if (userType == UserType.STUDENT) {
            jdbc.update(
                    "UPDATE student_profiles SET student_code = ?, updated_at = ? WHERE user_id = ?",
                    studentCode,
                    ts,
                    userId);
        }
    }

    @Override
    public void updateEnabled(Long userId, boolean enabled, int newCredentialsVersion, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                "UPDATE accounts SET enabled = ?, credentials_version = ?, updated_at = ? WHERE user_id = ?",
                enabled,
                newCredentialsVersion,
                ts,
                userId);
    }

    @Override
    public void resetTemporaryPassword(Long userId, String newPasswordHash, int newCredentialsVersion, Instant now) {
        OffsetDateTime ts = OffsetDateTime.ofInstant(now, ZoneOffset.UTC);
        jdbc.update(
                """
                UPDATE accounts
                SET password_hash = ?,
                    must_change_password = true,
                    credentials_version = ?,
                    updated_at = ?
                WHERE user_id = ?
                """,
                newPasswordHash,
                newCredentialsVersion,
                ts,
                userId);
    }

    private static void appendFilters(
            StringBuilder sql,
            List<Object> params,
            @Nullable String keyword,
            @Nullable UserType userType) {
        var clauses = new ArrayList<String>();
        if (keyword != null && !keyword.isBlank()) {
            String escaped = escapeLike(keyword.trim().toLowerCase(Locale.ROOT));
            String like = "%" + escaped + "%";
            clauses.add("(LOWER(a.username) LIKE ? ESCAPE '\\' OR LOWER(u.full_name) LIKE ? ESCAPE '\\' OR LOWER(u.email) LIKE ? ESCAPE '\\' OR LOWER(COALESCE(sp.student_code, '')) LIKE ? ESCAPE '\\')");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (userType != null) {
            clauses.add("u.user_type = ?");
            params.add(userType.name());
        }
        if (!clauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", clauses));
        }
    }

    private static String escapeLike(String raw) {
        return raw.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private static ManagedAccount mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ManagedAccount(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("full_name"),
                UserType.valueOf(rs.getString("user_type")),
                rs.getString("student_code"),
                rs.getBoolean("enabled"),
                rs.getBoolean("must_change_password"),
                rs.getInt("credentials_version"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }
}
