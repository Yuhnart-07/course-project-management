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
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;

@Entity
@Table(name = "milestones")
public class MilestoneEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "class_id", nullable = false)
    private Long classId;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MilestoneType type;

    @Column(name = "opens_at", nullable = false)
    private Instant opensAt;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Column(name = "closes_at", nullable = false)
    private Instant closesAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MilestoneEntity() {
    }

    public MilestoneEntity(Long classId, String name, MilestoneType type,
                           Instant opensAt, Instant dueAt, Instant closesAt, Instant now) {
        this.classId = Objects.requireNonNull(classId, "classId");
        this.createdAt = Objects.requireNonNull(now, "now");
        update(name, type, opensAt, dueAt, closesAt, now);
    }

    public void update(String name, MilestoneType type,
                       Instant opensAt, Instant dueAt, Instant closesAt, Instant now) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.opensAt = Objects.requireNonNull(opensAt, "opensAt");
        this.dueAt = Objects.requireNonNull(dueAt, "dueAt");
        this.closesAt = Objects.requireNonNull(closesAt, "closesAt");
        this.updatedAt = Objects.requireNonNull(now, "now");
    }

    public Long getId() {
        return id;
    }

    public Long getClassId() {
        return classId;
    }

    public String getName() {
        return name;
    }

    public MilestoneType getType() {
        return type;
    }

    public Instant getOpensAt() {
        return opensAt;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public Instant getClosesAt() {
        return closesAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
