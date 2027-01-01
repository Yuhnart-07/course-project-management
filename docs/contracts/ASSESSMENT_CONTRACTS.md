# Hợp đồng Assessment · Trần Huy · Bước 3 v1.0

[Quy ước và 11 giao dịch](CROSS_MODULE_TRANSACTIONS.md) · [Phạm vi quyền](../business/01-ACTORS_AND_PERMISSIONS.md) · [Đặc tả UC](../business/modules/assessment.md) · [Ranh giới](../architecture/MODULE_BOUNDARIES.md)

Gốc `vn.edu.ptit.courseproject.assessment.contracts`. Các chữ ký mô tả phương thức Java nội bộ. Dùng tên tham số theo quy ước kiểu và lỗi trong tài liệu giao dịch. DTO đặt tại `dto/`, lấy ngữ cảnh tin cậy ở máy chủ.

## MilestoneQuery

`query/MilestoneQuery.java` · Bên sử dụng Nhi, Vinh · 16.2, 16.6–16.7 · AT07, AT18, AT22

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getClassMilestones(classId)` | `List<Milestone(milestoneId, type, opensAt, dueAt, closesAt)>` | Lịch chung và loại mốc theo phạm vi. |
| `getEffectiveSchedule(projectId, milestoneId)` | `EffectiveSchedule(projectId, milestoneId, milestoneType, opensAt, dueAt, closesAt, gradingLocked)` | Đối chiếu riêng hạn và thời điểm đóng. Giữ căn cứ đã khóa. |
| `checkScheduleConsistency(classId, proposedPlan)` | `ScheduleCheck(valid, affectedMilestoneIds, affectedProjectIds, blockers)` | Đối chiếu bốn mốc đăng ký, kế hoạch dự kiến, lịch chung và lịch riêng. Kiểm tra lại khi ghi. |
| `getSubmissionOpportunity(projectId, assignmentId)` | `Opportunity(accessFrom, schedules, evidence, unresolved)` | Trả căn cứ thời gian cho Giảng viên phụ trách xác minh. Phân công sau đóng bắt buộc bố trí lại lịch hợp lệ. |

## SubmissionQuery

`query/SubmissionQuery.java` · Bên sử dụng Vinh, Nhi · 16.8, 16.11 · AT07–09, AT22

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getSubmissionSummary(projectId)` | `SubmissionSummary(projectId, milestones, latestVersions, classifications)` | Tình trạng từng mốc theo quyền, giữ phân loại tại lúc nộp. |
| `getClassSubmissionSummary(classId, filter)` | `ClassSubmissionSummary(byMilestone, missingCount, lateCount)` | Áp dụng phạm vi người xem trước tổng hợp. |
| `getFinalSubmissionEvidence(projectId)` | `FinalEvidence(finalSubmissionId?, effectiveClose, gradingLocked, opportunityEvidence)` | Dùng khi xác nhận thiếu bài. Kiểm tra lại sau khóa, xét cả bài đúng lúc đóng và hạn kéo dài đã có hiệu lực. |

## GradingQuery

`query/GradingQuery.java` · Bên sử dụng Vinh, Nhi · 16.6, 16.9–16.11 · AT06, AT11–13

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getGradingStatus(projectId)` | `GradingStatus(projectId, status?, gradingStartedAt?, publishedAt?)` | Chỉ thông tin trạng thái được phép xem, kể cả khi chưa có bảng điểm. |
| `getClassGradingSummary(classId, filter)` | `GradingSummary(countsByStatus, waitingForGrading, waitingForPublication)` | Tổng hợp theo phạm vi, phân biệt chưa chấm và đã chốt. |
| `getGradingAssignmentContext(projectId)` | `GradingContext(sheetId, version, assignmentId, finalSubmissionId, status, reviewRequired)` | Vinh dùng để thay GVHD. Loại điểm nháp chi tiết khỏi kết quả. |

## PublishedResultQuery

BM12 · Tìm kiếm, tổng hợp và xuất cùng lọc theo bài cuối kỳ đã khóa. Không truyền mốc để lấy toàn bộ kết quả đã công bố theo quyền. Mốc tiến độ trả `VALIDATION_FAILED`, mốc ngoài lớp trả `ACCESS_DENIED`.

`query/PublishedResultQuery.java` · Bên sử dụng Nhi · 3.3, 3.14, 16.12 · AT12, AT13, AT15

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getPersonalResult(projectId)` | `Optional<PersonalResult(projectId, finalizationId, scores, weights, total, publishedAt)>` | Sinh viên được xác định từ phiên, chỉ kết quả cá nhân đã công bố. |
| `searchPublishedResults(classId, filter, page)` | `PageResult<PublishedRow>` | Phòng Giáo vụ, Giảng viên phụ trách hoặc GVHD theo đúng phạm vi, kể cả quyền lịch sử. |
| `getPublishedResultsForExport(classId, filter, page)` | `PageResult<PublishedRow>` | Chỉ Giảng viên phụ trách và GVHD có quyền xuất. Nhi xử lý an toàn ô CSV. Giữ cùng tập lọc khi lấy từng trang. |
| `getPublishedResultSummary(classId, filter)` | `PublishedSummary(projectCount, studentCount, aggregates)` | Chỉ lấy bản chốt đã công bố và chỉ tiêu được phép theo §3.16. |

## GradingAssignmentCommand

`command/GradingAssignmentCommand.java` · Bên sử dụng Vinh · 3.9, 16.6, 16.9 · AT06.7–9

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `transferGradingResponsibility(projectId, previousAssignmentId, newAssignmentId, expectedGradeSheetVersion, reason)` | `GradingContext` | Chỉ khi thay đặc biệt trong GRADING. Khớp phân công cũ và bảng Nháp. Giữ bài khóa, điểm và người nhập. Đổi phân công, tăng phiên bản và bật reviewRequired trong giao dịch thay. |

## Dữ liệu và kiểm tra riêng

PublishedRow giới hạn ở định danh hồ sơ, lớp, Sinh viên, thông tin hiển thị được phép, điểm thành phần, trọng số, tổng và lần công bố theo chức năng. Tính từ grade_finalization_items của published_finalization_id. Xác minh GVHD cuối cùng theo hồ sơ, ngăn người đã bị thay dùng quyền cũ. Không dùng Query tổng hợp để trả điểm nháp.

Chặn ACCESS_DENIED khi truy cập khác nhóm, INVALID_STATE khi thay GVHD trên bảng đã chốt, VERSION_CONFLICT khi phân công hoặc bảng đã đổi. Thử hai lần thay liên tiếp, chỉ chấp nhận dấu rà soát khớp lần phân công hiện hành. Xác nhận điểm cũ giữ entered_by, sửa giá trị ghi người sửa.

### Xác minh chứng cứ khi chuyển trạng thái

M2 gọi `AssessmentEvidenceQuery.verify` sau kiểm tra tác nhân, quyền, phiên bản và phân công. M1 kiểm tra bài cuối kỳ, bảng nháp, lần chốt, trả hoặc công bố đúng hồ sơ theo trạng thái đích. Dùng giao dịch hiện hành, không gọi ngược lệnh chuyển trạng thái. Sai chứng cứ trả INVALID_STATE, sai phiên bản bảng hoặc liên kết lần chốt trả VERSION_CONFLICT. Lỗi làm hủy giao dịch ngoài.
