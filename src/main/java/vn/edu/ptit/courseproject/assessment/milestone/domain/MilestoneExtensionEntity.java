package vn.edu.ptit.courseproject.assessment.milestone.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "milestone_extensions")
public class MilestoneExtensionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "milestone_id", nullable = false)
    private Long milestoneId;

    @Column(name = "project_id")
    private Long projectId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExtensionKind kind;

    @Column(name = "due_before", nullable = false)
    private Instant dueBefore;

    @Column(name = "due_after", nullable = false)
    private Instant dueAfter;

    @Column(name = "closes_before", nullable = false)
    private Instant closesBefore;

    @Column(name = "closes_after", nullable = false)
    private Instant closesAfter;

    @Column(name = "changed_by", nullable = false)
    private Long changedBy;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @Column(nullable = false, length = 2000)
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected MilestoneExtensionEntity() {
    }

    public MilestoneExtensionEntity(Long milestoneId, Long projectId, ExtensionKind kind,
                                    Instant dueBefore, Instant dueAfter,
                                    Instant closesBefore, Instant closesAfter,
                                    Long changedBy, Instant changedAt, String reason, Instant createdAt) {
        this.milestoneId = Objects.requireNonNull(milestoneId, "milestoneId");
        this.projectId = projectId;
        this.kind = Objects.requireNonNull(kind, "kind");
        this.dueBefore = Objects.requireNonNull(dueBefore, "dueBefore");
        this.dueAfter = Objects.requireNonNull(dueAfter, "dueAfter");
        this.closesBefore = Objects.requireNonNull(closesBefore, "closesBefore");
        this.closesAfter = Objects.requireNonNull(closesAfter, "closesAfter");
        this.changedBy = Objects.requireNonNull(changedBy, "changedBy");
        this.changedAt = Objects.requireNonNull(changedAt, "changedAt");
        this.reason = Objects.requireNonNull(reason, "reason");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public Long getId() {
        return id;
    }

    public Long getMilestoneId() {
        return milestoneId;
    }

    public Long getProjectId() {
        return projectId;
    }

    public ExtensionKind getKind() {
        return kind;
    }

    public Instant getDueBefore() {
        return dueBefore;
    }

    public Instant getDueAfter() {
        return dueAfter;
    }

    public Instant getClosesBefore() {
        return closesBefore;
    }

    public Instant getClosesAfter() {
        return closesAfter;
    }

    public Long getChangedBy() {
        return changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
