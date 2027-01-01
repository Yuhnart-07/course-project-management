package vn.edu.ptit.courseproject.academic.audit.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.courseproject.academic.audit.domain.AuditLogRepository;
import vn.edu.ptit.courseproject.academic.contracts.dto.AuditEvent;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

class DatabaseAuditLogWriterTest {
    @Test void preservesArrayAndRejectsInvalidJson() {
        var repo = mock(AuditLogRepository.class);
        var writer = new DatabaseAuditLogWriter(repo, mock(CurrentUser.class), new vn.edu.ptit.courseproject.shared.time.ServerTime(
                java.time.Clock.fixed(Instant.EPOCH, java.time.ZoneOffset.UTC)));
        SystemAuditContext.runAsSystem("A\"B", () -> {
            writer.record(new AuditEvent("OPEN", "CLASS", 1L, null, null, null, "[1,2]"));
            assertThrows(tools.jackson.core.JacksonException.class, () -> writer.record(
                    new AuditEvent("OPEN", "CLASS", 1L, null, null, null, "{invalid")));
        });
        verify(repo).insert(argThat(entry -> {
            var json = JsonMapper.builder().build().readTree(entry.details());
            return json.get("details").size() == 2 && "A\"B".equals(json.get("systemContext").asString());
        }));
        assertTrue(SystemAuditContext.current().isEmpty());
    }

    @Test void retainsDetailsAndUsesTrustedContext() {
        var repo = mock(AuditLogRepository.class);
        var writer = new DatabaseAuditLogWriter(repo, mock(CurrentUser.class), new vn.edu.ptit.courseproject.shared.time.ServerTime(
                java.time.Clock.fixed(Instant.EPOCH, java.time.ZoneOffset.UTC)));
        var event = new AuditEvent("OPEN", "CLASS", 1L, null, null, null,
                "{\"systemContext\":\"fake\",\"opened\":true}");
        assertThrows(ContractException.class, () -> writer.record(event));
        SystemAuditContext.callAsSystem("SYSTEM_REGISTRATION_OPENING", () -> {
            writer.record(event);
            return true;
        });
        verify(repo).insert(argThat(entry -> {
            var json = JsonMapper.builder().build().readTree(entry.details());
            return json.get("opened").asBoolean()
                    && "SYSTEM_REGISTRATION_OPENING".equals(json.get("systemContext").asString());
        }));
    }
}
