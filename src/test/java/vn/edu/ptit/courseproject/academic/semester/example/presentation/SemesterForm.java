package vn.edu.ptit.courseproject.academic.semester.example.presentation;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import vn.edu.ptit.courseproject.academic.semester.example.application.SemesterInput;

public record SemesterForm(String code, String name,
                           @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startsOn,
                           @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endsOn) {
    SemesterInput toInput() {
        return new SemesterInput(code,name,startsOn,endsOn);
    }
}
