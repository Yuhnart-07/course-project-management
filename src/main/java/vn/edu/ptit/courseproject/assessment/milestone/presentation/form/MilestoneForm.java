package vn.edu.ptit.courseproject.assessment.milestone.presentation.form;

import java.time.Instant;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneInput;
import vn.edu.ptit.courseproject.assessment.milestone.application.dto.MilestoneView;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

public record MilestoneForm(
        String name,
        MilestoneType type,
        @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime opensAt,
        @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime dueAt,
        Boolean allowLate,
        @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime closesAt) {

    public boolean isAllowLate() {
        return Boolean.TRUE.equals(allowLate);
    }

    public static MilestoneForm empty() {
        return new MilestoneForm("", MilestoneType.PROGRESS, null, null, false, null);
    }

    public static MilestoneForm fromView(MilestoneView view) {
        return new MilestoneForm(
                view.name(),
                view.type(),
                toLocal(view.opensAt()),
                toLocal(view.baseDueAt()),
                view.baseClosesAt().isAfter(view.baseDueAt()),
                toLocal(view.baseClosesAt()));
    }

    public MilestoneInput toInput() {
        return new MilestoneInput(name, type, toInstant(opensAt), toInstant(dueAt), isAllowLate(), toInstant(closesAt));
    }

    private static Instant toInstant(LocalDateTime local) {
        return local == null ? null : local.atZone(ServerTime.DISPLAY_ZONE).toInstant();
    }

    private static LocalDateTime toLocal(Instant instant) {
        return instant == null ? null : instant.atZone(ServerTime.DISPLAY_ZONE).toLocalDateTime();
    }
}
