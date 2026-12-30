package vn.edu.ptit.courseproject.assessment.milestone.application.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class InvalidMilestoneFields extends RuntimeException {
    private final Map<String, String> errors;

    public InvalidMilestoneFields(Map<String, String> errors) {
        super("Dữ liệu mốc nộp không hợp lệ.");
        this.errors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    public Map<String, String> errors() {
        return errors;
    }
}
