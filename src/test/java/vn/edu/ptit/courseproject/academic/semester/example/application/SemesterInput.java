package vn.edu.ptit.courseproject.academic.semester.example.application;

import java.time.LocalDate;

public record SemesterInput(String code, String name, LocalDate startsOn, LocalDate endsOn) {}
