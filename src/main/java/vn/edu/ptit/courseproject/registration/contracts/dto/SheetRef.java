package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record SheetRef(
        Long gradeSheetId,
        Integer expectedGradeSheetVersion) {

    public SheetRef {
        Objects.requireNonNull(gradeSheetId, "gradeSheetId");
        Objects.requireNonNull(expectedGradeSheetVersion, "expectedGradeSheetVersion");
    }
}
