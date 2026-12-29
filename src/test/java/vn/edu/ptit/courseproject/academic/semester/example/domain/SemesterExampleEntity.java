package vn.edu.ptit.courseproject.academic.semester.example.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import vn.edu.ptit.courseproject.academic.semester.example.application.SemesterInput;

@Entity
@Table(name="semesters")
public class SemesterExampleEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false,length=30)
    private String code;

    @Column(nullable=false,length=100)
    private String name;

    @Column(name="starts_on",nullable=false)
    private LocalDate startsOn;

    @Column(name="ends_on",nullable=false)
    private LocalDate endsOn;

    @Column(name="created_at",nullable=false)
    private Instant createdAt;

    @Column(name="updated_at",nullable=false)
    private Instant updatedAt;

    protected SemesterExampleEntity() {}

    public SemesterExampleEntity(SemesterInput input, Instant now) {
        createdAt=now;
        revise(input,now);
    }

    public void revise(SemesterInput input, Instant now) {
        code=input.code();
        name=input.name();
        startsOn=input.startsOn();
        endsOn=input.endsOn();
        updatedAt=now;
    }

    public Long id() { return id; }
    public String code() { return code; }
    public String name() { return name; }
    public LocalDate startsOn() { return startsOn; }
    public LocalDate endsOn() { return endsOn; }
}
