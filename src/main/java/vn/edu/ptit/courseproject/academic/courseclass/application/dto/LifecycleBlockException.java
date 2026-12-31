package vn.edu.ptit.courseproject.academic.courseclass.application.dto;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class LifecycleBlockException extends RuntimeException {
    private final List<String> blockers;

    public LifecycleBlockException(List<String> blockers) {
        super(String.join("; ", Objects.requireNonNull(blockers, "blockers")));
        this.blockers = List.copyOf(blockers);
    }

    public List<String> blockers() {
        return blockers;
    }
}
