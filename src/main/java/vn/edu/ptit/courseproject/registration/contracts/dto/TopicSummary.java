package vn.edu.ptit.courseproject.registration.contracts.dto;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record TopicSummary(
        Long topicId,
        String title,
        String description,
        TopicSource source,
        boolean available,
        @org.jspecify.annotations.Nullable String ownerGroupName) {

    public TopicSummary {
        Objects.requireNonNull(topicId, "topicId");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(source, "source");
    }
}
