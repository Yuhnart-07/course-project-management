package vn.edu.ptit.courseproject.academic.audit.domain;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface AuditLogRepository {
    void insert(AuditLogEntry entry);
}
