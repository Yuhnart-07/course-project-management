package vn.edu.ptit.courseproject.assessment.milestone.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import vn.edu.ptit.courseproject.academic.contracts.dto.ClassPlan;
import vn.edu.ptit.courseproject.assessment.contracts.dto.EffectiveSchedule;
import vn.edu.ptit.courseproject.assessment.contracts.dto.GradeSheetStatus;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Milestone;
import vn.edu.ptit.courseproject.assessment.contracts.dto.MilestoneType;
import vn.edu.ptit.courseproject.assessment.contracts.dto.Opportunity;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ProposedPlan;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleChange;
import vn.edu.ptit.courseproject.assessment.contracts.dto.ScheduleCheck;

/** Quy tắc thuần tính lịch hiệu lực, kiểm tra thứ tự/kế hoạch và đánh giá cơ hội nộp. */
public final class MilestoneSchedulePolicy {

    public static final int MAX_NAME_LENGTH = 150;
    public static final int MAX_REASON_LENGTH = 2000;

    public record ScheduleWindow(Instant opensAt, Instant dueAt, Instant closesAt) {
        public ScheduleWindow {
            Objects.requireNonNull(opensAt, "opensAt");
            Objects.requireNonNull(dueAt, "dueAt");
            Objects.requireNonNull(closesAt, "closesAt");
        }
    }

    public record GradingLockInfo(Long sheetId, Instant gradingStartedAt,
                                  Instant finalEffectiveClosesAt, GradeSheetStatus status) {
        public GradingLockInfo {
            Objects.requireNonNull(sheetId, "sheetId");
            Objects.requireNonNull(gradingStartedAt, "gradingStartedAt");
            Objects.requireNonNull(finalEffectiveClosesAt, "finalEffectiveClosesAt");
            Objects.requireNonNull(status, "status");
        }
    }

    public enum SubmissionTiming {
        BEFORE_OPEN,
        ON_TIME,
        LATE,
        CLOSED
    }

    private MilestoneSchedulePolicy() {
    }

    public static ScheduleWindow computeClassEffective(MilestoneEntity milestone,
                                                       List<MilestoneExtensionEntity> extensions) {
        return withExtensions(new ScheduleWindow(milestone.getOpensAt(), milestone.getDueAt(),
                milestone.getClosesAt()), extensions, null);
    }

    public static ScheduleWindow withExtensions(ScheduleWindow base, List<MilestoneExtensionEntity> extensions,
                                                Long projectId) {
        Instant due = base.dueAt();
        Instant closes = base.closesAt();
        for (MilestoneExtensionEntity ext : extensions) {
            if (ext.getProjectId() == null || ext.getProjectId().equals(projectId)) {
                due = max(due, ext.getDueAfter());
                closes = max(closes, ext.getClosesAfter());
            }
        }
        return new ScheduleWindow(base.opensAt(), due, closes);
    }

    public static EffectiveSchedule computeEffectiveSchedule(Long projectId,
                                                             MilestoneEntity milestone,
                                                             List<MilestoneExtensionEntity> allExtensionsForMilestone,
                                                             Optional<GradingLockInfo> gradingLock) {
        boolean locked = gradingLock.isPresent();
        Instant cutoff = gradingLock.map(GradingLockInfo::gradingStartedAt).orElse(null);

        Instant opens = milestone.getOpensAt();
        Instant classDue = milestone.getDueAt();
        Instant classCloses = milestone.getClosesAt();
        Instant projectDue = milestone.getDueAt();
        Instant projectCloses = milestone.getClosesAt();

        for (MilestoneExtensionEntity ext : allExtensionsForMilestone) {
            if (cutoff != null && ext.getChangedAt().isAfter(cutoff)) {
                continue;
            }
            if (ext.getProjectId() == null) {
                classDue = max(classDue, ext.getDueAfter());
                classCloses = max(classCloses, ext.getClosesAfter());
            } else if (projectId.equals(ext.getProjectId())) {
                projectDue = max(projectDue, ext.getDueAfter());
                projectCloses = max(projectCloses, ext.getClosesAfter());
            }
        }

        Instant due = max(classDue, projectDue);
        Instant closes = max(classCloses, projectCloses);

        if (locked && milestone.getType() == MilestoneType.FINAL) {
            closes = gradingLock.get().finalEffectiveClosesAt();
            if (due.isAfter(closes)) {
                due = closes;
            }
        }
        return new EffectiveSchedule(projectId, milestone.getId(), milestone.getType(),
                opens, due, closes, locked);
    }

    public static SubmissionTiming classifySubmissionTime(Instant at, EffectiveSchedule schedule) {
        return classifySubmissionTime(at, schedule.opensAt(), schedule.dueAt(), schedule.closesAt());
    }

    public static SubmissionTiming classifySubmissionTime(Instant at, Instant opensAt, Instant dueAt, Instant closesAt) {
        if (at.isBefore(opensAt)) {
            return SubmissionTiming.BEFORE_OPEN;
        }
        if (!at.isAfter(dueAt)) {
            return SubmissionTiming.ON_TIME;
        }
        if (!at.isAfter(closesAt)) {
            return SubmissionTiming.LATE;
        }
        return SubmissionTiming.CLOSED;
    }

    public static Map<String, String> validateMilestoneFields(String name,
                                                              MilestoneType type,
                                                              Instant opensAt,
                                                              Instant dueAt,
                                                              Instant closesAt,
                                                              ClassPlan classPlan,
                                                              Instant reviewDueAt,
                                                              List<MilestoneEntity> existingExcludingSelf) {
        return validateMilestoneFields(name, type, opensAt, dueAt, closesAt, classPlan, reviewDueAt,
                existingExcludingSelf, true);
    }

    public static Map<String, String> validateMilestoneFields(String name, MilestoneType type,
            Instant opensAt, Instant dueAt, Instant closesAt, ClassPlan classPlan, Instant reviewDueAt,
            List<MilestoneEntity> existingExcludingSelf, boolean compareBaseSchedules) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (name == null || name.isBlank()) {
            errors.put("name", "Tên mốc nộp là bắt buộc.");
        } else if (name.codePointCount(0, name.length()) > MAX_NAME_LENGTH) {
            errors.put("name", "Tên mốc nộp không vượt quá " + MAX_NAME_LENGTH + " ký tự.");
        }

        if (type == null) {
            errors.put("type", "Loại mốc nộp là bắt buộc.");
        } else if (type == MilestoneType.FINAL) {
            boolean hasOtherFinal = existingExcludingSelf.stream()
                    .anyMatch(m -> m.getType() == MilestoneType.FINAL);
            if (hasOtherFinal) {
                errors.put("type", "Lớp đã có mốc nộp cuối kỳ. Mỗi lớp chỉ có tối đa một mốc cuối kỳ.");
            }
        }

        if (opensAt == null) {
            errors.put("opensAt", "Thời điểm mở nộp là bắt buộc.");
        }
        if (dueAt == null) {
            errors.put("dueAt", "Hạn nộp đúng hạn là bắt buộc.");
        }
        if (closesAt == null) {
            errors.put("closesAt", "Thời điểm đóng nhận bài là bắt buộc.");
        }

        if (opensAt != null && dueAt != null && opensAt.isAfter(dueAt)) {
            errors.putIfAbsent("dueAt", "Hạn nộp phải bằng hoặc sau thời điểm mở nộp.");
        }
        if (dueAt != null && closesAt != null && closesAt.isBefore(dueAt)) {
            errors.putIfAbsent("closesAt", "Thời điểm đóng nhận bài phải bằng hoặc sau hạn nộp đúng hạn.");
        }

        if (classPlan != null) {
            if (opensAt != null && classPlan.planStartsAt() != null && opensAt.isBefore(classPlan.planStartsAt())) {
                errors.putIfAbsent("opensAt", "Thời điểm mở nộp không được trước ngày bắt đầu kế hoạch lớp.");
            }
            if (closesAt != null && classPlan.planEndsAt() != null && closesAt.isAfter(classPlan.planEndsAt())) {
                errors.putIfAbsent("closesAt", "Thời điểm đóng nhận bài vượt quá kế hoạch lớp. "
                        + "Vui lòng đề nghị Phòng Giáo vụ điều chỉnh kế hoạch trước.");
            }
        }

        if (type == MilestoneType.PROGRESS && reviewDueAt != null && dueAt != null
                && !dueAt.isAfter(reviewDueAt)) {
            errors.putIfAbsent("dueAt", "Hạn nộp phải sau hạn hoàn tất xét duyệt đăng ký.");
        }

        if (compareBaseSchedules && type != null && dueAt != null && closesAt != null) {
            if (type == MilestoneType.PROGRESS) {
                Optional<MilestoneEntity> finalMilestone = existingExcludingSelf.stream()
                        .filter(m -> m.getType() == MilestoneType.FINAL)
                        .findFirst();
                if (finalMilestone.isPresent()) {
                    MilestoneEntity fin = finalMilestone.get();
                    if (dueAt.isAfter(fin.getDueAt())) {
                        errors.putIfAbsent("dueAt", "Hạn mốc tiến độ không được muộn hơn hạn mốc cuối kỳ.");
                    }
                    if (closesAt.isAfter(fin.getClosesAt())) {
                        errors.putIfAbsent("closesAt", "Thời điểm đóng mốc tiến độ không được muộn hơn thời điểm đóng cuối kỳ.");
                    }
                }
            } else if (type == MilestoneType.FINAL) {
                for (MilestoneEntity progress : existingExcludingSelf) {
                    if (progress.getType() == MilestoneType.PROGRESS) {
                        if (dueAt.isBefore(progress.getDueAt())) {
                            errors.putIfAbsent("dueAt", "Hạn mốc cuối kỳ không được sớm hơn hạn mốc tiến độ \"" + progress.getName() + "\".");
                        }
                        if (closesAt.isBefore(progress.getClosesAt())) {
                            errors.putIfAbsent("closesAt", "Thời điểm đóng cuối kỳ không được sớm hơn thời điểm đóng mốc tiến độ \"" + progress.getName() + "\".");
                        }
                    }
                }
            }
        }

        return errors;
    }

    public static Map<String, String> validateExtension(ExtensionKind kind,
                                                        Instant dueBefore,
                                                        Instant closesBefore,
                                                        Instant dueAfter,
                                                        Instant closesAfter,
                                                        String reason,
                                                        ClassPlan classPlan,
                                                        MilestoneType targetType,
                                                        ScheduleWindow effectiveFinalForScope) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (kind == null) {
            errors.put("kind", "Vui lòng chọn hình thức gia hạn.");
        }
        if (reason == null || reason.isBlank()) {
            errors.put("reason", "Lý do gia hạn là bắt buộc.");
        } else if (reason.codePointCount(0, reason.length()) > MAX_REASON_LENGTH) {
            errors.put("reason", "Lý do gia hạn không vượt quá " + MAX_REASON_LENGTH + " ký tự.");
        }

        if (dueAfter == null) {
            errors.put("dueAfter", "Hạn nộp mới là bắt buộc.");
        }
        if (closesAfter == null) {
            errors.put("closesAfter", "Thời điểm đóng nhận bài mới là bắt buộc.");
        }

        if (kind != null && dueAfter != null && closesAfter != null) {
            if (closesAfter.isBefore(dueAfter)) {
                errors.putIfAbsent("closesAfter", "Thời điểm đóng mới phải bằng hoặc sau hạn nộp mới.");
            }
            if (kind == ExtensionKind.ON_TIME) {
                if (!dueAfter.isAfter(dueBefore)) {
                    errors.putIfAbsent("dueAfter", "Gia hạn nộp đúng hạn phải kéo dài hạn nộp muộn hơn hiện tại.");
                }
                if (closesAfter.isBefore(closesBefore)) {
                    errors.putIfAbsent("closesAfter", "Thời điểm đóng mới không được sớm hơn thời điểm đóng hiện tại.");
                }
            } else if (kind == ExtensionKind.LATE_WINDOW) {
                if (!dueAfter.equals(dueBefore)) {
                    errors.putIfAbsent("dueAfter", "Mở rộng nhận bài trễ phải giữ nguyên hạn nộp đúng hạn.");
                }
                if (!closesAfter.isAfter(closesBefore)) {
                    errors.putIfAbsent("closesAfter", "Mở rộng nhận bài trễ phải kéo dài thời điểm đóng muộn hơn hiện tại.");
                }
            }
        }

        if (closesAfter != null && classPlan != null && classPlan.planEndsAt() != null
                && closesAfter.isAfter(classPlan.planEndsAt())) {
            errors.putIfAbsent("closesAfter", "Thời điểm đóng mới vượt quá kế hoạch lớp. "
                    + "Vui lòng đề nghị Phòng Giáo vụ điều chỉnh kế hoạch trước.");
        }

        if (targetType == MilestoneType.PROGRESS && effectiveFinalForScope != null) {
            if (dueAfter != null && dueAfter.isAfter(effectiveFinalForScope.dueAt())) {
                errors.putIfAbsent("dueAfter", "Hạn mốc tiến độ không được vượt quá hạn mốc cuối kỳ có hiệu lực.");
            }
            if (closesAfter != null && closesAfter.isAfter(effectiveFinalForScope.closesAt())) {
                errors.putIfAbsent("closesAfter", "Thời điểm đóng mốc tiến độ không được vượt quá thời điểm đóng cuối kỳ có hiệu lực.");
            }
        }

        return errors;
    }

    public static ScheduleCheck evaluateConsistency(Long classId,
                                                    ProposedPlan proposedPlan,
                                                    List<MilestoneEntity> milestones,
                                                    Map<Long, List<MilestoneExtensionEntity>> extensionsByMilestone,
                                                    Map<Long, GradingLockInfo> locksByProject) {
        List<String> blockers = new ArrayList<>();
        Set<Long> affectedMilestoneIds = new LinkedHashSet<>();
        Set<Long> affectedProjectIds = new LinkedHashSet<>();

        Instant planStarts = proposedPlan.planStartsAt();
        Instant planEnds = proposedPlan.planEndsAt();
        Instant regOpens = proposedPlan.registrationOpensAt();
        Instant regDue = proposedPlan.registrationDueAt();
        Instant resubDue = proposedPlan.resubmissionDueAt();
        Instant reviewDue = proposedPlan.reviewDueAt();

        if (planStarts != null && planEnds != null && planStarts.isAfter(planEnds)) {
            blockers.add("Ngày bắt đầu kế hoạch lớp không được sau ngày kết thúc kế hoạch lớp.");
        }
        if (regOpens != null && regDue != null && !regOpens.isBefore(regDue)) {
            blockers.add("Mở đăng ký phải trước hạn đăng ký lần đầu.");
        }
        if (regDue != null && resubDue != null && regDue.isAfter(resubDue)) {
            blockers.add("Hạn đăng ký lần đầu không được sau hạn hoàn tất gửi lại.");
        }
        if (resubDue != null && reviewDue != null && resubDue.isAfter(reviewDue)) {
            blockers.add("Hạn hoàn tất gửi lại không được sau hạn hoàn tất xét duyệt.");
        }
        if (regOpens != null && resubDue != null && !regOpens.isBefore(resubDue)) {
            blockers.add("Mở đăng ký phải trước hạn hoàn tất gửi lại.");
        }
        if (regOpens != null && reviewDue != null && !regOpens.isBefore(reviewDue)) {
            blockers.add("Mở đăng ký phải trước hạn hoàn tất xét duyệt.");
        }

        long progressCount = milestones.stream().filter(m -> m.getType() == MilestoneType.PROGRESS).count();
        long finalCount = milestones.stream().filter(m -> m.getType() == MilestoneType.FINAL).count();
        if (progressCount < 1) {
            blockers.add("Lớp phải có ít nhất một mốc báo cáo tiến độ.");
        }
        if (finalCount != 1) {
            blockers.add("Lớp phải có đúng một mốc báo cáo cuối kỳ (hiện có " + finalCount + ").");
        }

        Map<Long, MilestoneEntity> milestoneMap = new LinkedHashMap<>();
        Map<Long, ScheduleWindow> classEffectiveMap = new LinkedHashMap<>();
        for (MilestoneEntity m : milestones) {
            milestoneMap.put(m.getId(), m);
            List<MilestoneExtensionEntity> exts = extensionsByMilestone.getOrDefault(m.getId(), List.of());
            classEffectiveMap.put(m.getId(), computeClassEffective(m, exts));
        }

        // Apply proposed class-level and project-level overrides
        Map<Long, Map<Long, ScheduleChange>> projectChanges = new LinkedHashMap<>();
        for (ScheduleChange change : proposedPlan.changes()) {
            MilestoneEntity target = milestoneMap.get(change.milestoneId());
            if (target == null) {
                blockers.add("Mốc nộp đã chọn không thuộc lớp.");
                affectedMilestoneIds.add(change.milestoneId());
                continue;
            }
            if (change.projectId() == null) {
                ScheduleWindow proposed = new ScheduleWindow(change.opensAt(), change.dueAt(), change.closesAt());
                if (proposed.opensAt().isAfter(proposed.dueAt()) || proposed.dueAt().isAfter(proposed.closesAt())) {
                    blockers.add("Lịch đề xuất của mốc " + target.getName() + " sai thứ tự mở, hạn và đóng.");
                }
                classEffectiveMap.put(change.milestoneId(),
                        withExtensions(proposed, extensionsByMilestone.getOrDefault(target.getId(), List.of()), null));
                affectedMilestoneIds.add(change.milestoneId());
            } else {
                Long pid = change.projectId();
                affectedProjectIds.add(pid);
                affectedMilestoneIds.add(change.milestoneId());
                if (locksByProject.containsKey(pid)) {
                    blockers.add("Hồ sơ có mã " + pid + " đã khóa chấm, không thể thay đổi lịch nộp.");
                }
                projectChanges.computeIfAbsent(pid, k -> new LinkedHashMap<>()).put(change.milestoneId(), change);
            }
        }

        // Validate class-level schedules
        ScheduleWindow finalClassWindow = null;
        for (MilestoneEntity m : milestones) {
            ScheduleWindow w = classEffectiveMap.get(m.getId());
            if (w.opensAt().isAfter(w.dueAt()) || w.dueAt().isAfter(w.closesAt())) {
                blockers.add("Mốc \"" + m.getName() + "\" sai thứ tự mở ≤ hạn ≤ đóng.");
                affectedMilestoneIds.add(m.getId());
            }
            if (planStarts != null && w.opensAt().isBefore(planStarts)) {
                blockers.add("Mốc \"" + m.getName() + "\" mở trước kế hoạch lớp.");
                affectedMilestoneIds.add(m.getId());
            }
            if (planEnds != null && w.closesAt().isAfter(planEnds)) {
                blockers.add("Mốc \"" + m.getName() + "\" đóng sau kế hoạch lớp.");
                affectedMilestoneIds.add(m.getId());
            }
            if (reviewDue != null && m.getType() == MilestoneType.PROGRESS && !w.dueAt().isAfter(reviewDue)) {
                blockers.add("Hạn mốc tiến độ \"" + m.getName() + "\" phải sau hạn hoàn tất xét duyệt.");
                affectedMilestoneIds.add(m.getId());
            }
            if (m.getType() == MilestoneType.FINAL) {
                finalClassWindow = w;
            }
        }
        if (finalClassWindow != null) {
            for (MilestoneEntity m : milestones) {
                if (m.getType() == MilestoneType.PROGRESS) {
                    ScheduleWindow pw = classEffectiveMap.get(m.getId());
                    if (pw.dueAt().isAfter(finalClassWindow.dueAt())) {
                        blockers.add("Hạn mốc tiến độ \"" + m.getName() + "\" vượt quá hạn cuối kỳ.");
                        affectedMilestoneIds.add(m.getId());
                    }
                    if (pw.closesAt().isAfter(finalClassWindow.closesAt())) {
                        blockers.add("Thời điểm đóng mốc tiến độ \"" + m.getName() + "\" vượt quá đóng cuối kỳ.");
                        affectedMilestoneIds.add(m.getId());
                    }
                }
            }
        }

        // Collect all projects that have project-specific extensions or proposed changes
        Set<Long> projectsToCheck = new LinkedHashSet<>(projectChanges.keySet());
        for (List<MilestoneExtensionEntity> exts : extensionsByMilestone.values()) {
            for (MilestoneExtensionEntity ext : exts) {
                if (ext.getProjectId() != null) {
                    projectsToCheck.add(ext.getProjectId());
                }
            }
        }

        for (Long pid : projectsToCheck) {
            Optional<GradingLockInfo> lock = Optional.ofNullable(locksByProject.get(pid));
            Map<Long, ScheduleWindow> effectiveByMilestone = new LinkedHashMap<>();
            ScheduleWindow finalProjWindow = null;

            for (MilestoneEntity m : milestones) {
                ScheduleWindow baseClass = classEffectiveMap.get(m.getId());
                List<MilestoneExtensionEntity> exts = extensionsByMilestone.getOrDefault(m.getId(), List.of());

                Instant opens = baseClass.opensAt();
                Instant due = baseClass.dueAt();
                Instant closes = baseClass.closesAt();

                if (lock.isPresent()) {
                    EffectiveSchedule locked = computeEffectiveSchedule(pid, m, exts, lock);
                    opens = locked.opensAt();
                    due = locked.dueAt();
                    closes = locked.closesAt();
                } else {
                    for (MilestoneExtensionEntity ext : exts) {
                        if (pid.equals(ext.getProjectId())) {
                            due = max(due, ext.getDueAfter());
                            closes = max(closes, ext.getClosesAfter());
                        }
                    }
                    ScheduleChange override = projectChanges.getOrDefault(pid, Map.of()).get(m.getId());
                    if (override != null) {
                        if (!override.opensAt().equals(opens) || override.opensAt().isAfter(override.dueAt())
                                || override.dueAt().isAfter(override.closesAt())) {
                            blockers.add("Lịch đề xuất của hồ sơ có mã " + pid + " không hợp lệ.");
                        }
                        due = max(due, override.dueAt());
                        closes = max(closes, override.closesAt());
                    }
                }

                ScheduleWindow w = new ScheduleWindow(opens, due, closes);
                effectiveByMilestone.put(m.getId(), w);

                if (lock.isEmpty()) {
                    if (w.opensAt().isAfter(w.dueAt()) || w.dueAt().isAfter(w.closesAt())) {
                        blockers.add("Lịch riêng của hồ sơ có mã " + pid + " mốc \"" + m.getName() + "\" sai thứ tự mở ≤ hạn ≤ đóng.");
                        affectedProjectIds.add(pid);
                        affectedMilestoneIds.add(m.getId());
                    }
                    if (planStarts != null && w.opensAt().isBefore(planStarts)) {
                        blockers.add("Lịch riêng của hồ sơ có mã " + pid + " mốc \"" + m.getName() + "\" mở trước kế hoạch lớp.");
                        affectedProjectIds.add(pid);
                        affectedMilestoneIds.add(m.getId());
                    }
                    if (planEnds != null && w.closesAt().isAfter(planEnds)) {
                        blockers.add("Lịch riêng của hồ sơ có mã " + pid + " mốc \"" + m.getName() + "\" đóng sau kế hoạch lớp.");
                        affectedProjectIds.add(pid);
                        affectedMilestoneIds.add(m.getId());
                    }
                }

                if (m.getType() == MilestoneType.FINAL) {
                    finalProjWindow = w;
                }
            }

            if (lock.isEmpty() && finalProjWindow != null) {
                for (MilestoneEntity m : milestones) {
                    if (m.getType() == MilestoneType.PROGRESS) {
                        ScheduleWindow pw = effectiveByMilestone.get(m.getId());
                        if (pw.dueAt().isAfter(finalProjWindow.dueAt())) {
                            blockers.add("Hồ sơ có mã " + pid + ": hạn tiến độ \"" + m.getName() + "\" vượt hạn cuối kỳ hiệu lực.");
                            affectedProjectIds.add(pid);
                            affectedMilestoneIds.add(m.getId());
                        }
                        if (pw.closesAt().isAfter(finalProjWindow.closesAt())) {
                            blockers.add("Hồ sơ có mã " + pid + ": đóng tiến độ \"" + m.getName() + "\" vượt đóng cuối kỳ hiệu lực.");
                            affectedProjectIds.add(pid);
                            affectedMilestoneIds.add(m.getId());
                        }
                    }
                }
            }
        }

        return new ScheduleCheck(blockers.isEmpty(), affectedMilestoneIds, affectedProjectIds, blockers);
    }

    public static Opportunity evaluateOpportunity(Instant accessFrom,
                                                  List<EffectiveSchedule> schedules,
                                                  boolean hasOpenLateAssignmentException) {
        return evaluateOpportunity(accessFrom, schedules, hasOpenLateAssignmentException, accessFrom, Set.of());
    }

    public static Opportunity evaluateOpportunity(Instant accessFrom, List<EffectiveSchedule> schedules,
            boolean hasOpenLateAssignmentException, Instant assessmentTime, Set<Long> fulfilledMilestoneIds) {
        List<String> evidence = new ArrayList<>();
        Optional<EffectiveSchedule> finalSchedule = schedules.stream()
                .filter(s -> s.milestoneType() == MilestoneType.FINAL)
                .findFirst();

        if (finalSchedule.isEmpty()) {
            evidence.add("Lớp chưa có mốc nộp cuối kỳ hợp lệ.");
            return new Opportunity(accessFrom, schedules, evidence, true);
        }

        boolean unresolved = false;
        for (EffectiveSchedule schedule : schedules) {
            String label = (schedule.milestoneType() == MilestoneType.FINAL ? "Cuối kỳ" : "Tiến độ")
                    + " #" + schedule.milestoneId() + " — ";
            Instant availableFrom = max(max(accessFrom, assessmentTime), schedule.opensAt());
            if (schedule.gradingLocked()) {
                evidence.add(label + "Giữ nguyên lịch đã khóa chấm.");
            } else if (fulfilledMilestoneIds.contains(schedule.milestoneId())) {
                evidence.add(label + "Đã có bài đúng hạn được ghi nhận.");
            } else if (accessFrom.isAfter(schedule.closesAt())) {
                evidence.add(label + "Lịch đã đóng trước phân công đang đối chiếu.");
                unresolved = true;
            } else if (!availableFrom.isBefore(schedule.dueAt())) {
                evidence.add(label + "Chưa có căn cứ còn thời gian nộp đúng hạn.");
                unresolved = true;
            } else {
                evidence.add(label + "Còn khoảng thời gian nộp đúng hạn để giảng viên xem xét.");
            }
        }

        if (hasOpenLateAssignmentException) {
            evidence.add("Còn ngoại lệ thời gian nộp do phân công muộn chưa được Giảng viên phụ trách xác minh và giải quyết.");
            unresolved = true;
        }

        return new Opportunity(accessFrom, schedules, evidence, unresolved);
    }

    public static Milestone toMilestoneDto(MilestoneEntity entity, List<MilestoneExtensionEntity> extensions) {
        ScheduleWindow window = computeClassEffective(entity, extensions);
        return new Milestone(entity.getId(), entity.getType(), window.opensAt(), window.dueAt(), window.closesAt());
    }

    public static Map<Long, List<MilestoneExtensionEntity>> groupByMilestone(Collection<MilestoneExtensionEntity> extensions) {
        Map<Long, List<MilestoneExtensionEntity>> map = new LinkedHashMap<>();
        for (MilestoneExtensionEntity ext : extensions) {
            map.computeIfAbsent(ext.getMilestoneId(), k -> new ArrayList<>()).add(ext);
        }
        return map;
    }

    public static Instant max(Instant a, Instant b) {
        return a.isAfter(b) ? a : b;
    }
}
