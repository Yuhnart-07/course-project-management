package vn.edu.ptit.courseproject.shared.validation;

import java.util.Set;

import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

public final class AllowedFields {
    private AllowedFields() {
    }

    public static String requireAllowed(String field, Set<String> allowed) {
        if (field == null || field.isBlank() || !allowed.contains(field)) {
            throw new ContractException(ErrorCode.VALIDATION_FAILED);
        }
        return field;
    }
}
