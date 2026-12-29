# Hợp đồng Registration · Nguyễn Đức Vinh · Bước 3 v1.0

[Quy ước và 11 giao dịch](CROSS_MODULE_TRANSACTIONS.md) · [Phạm vi quyền](../business/01-ACTORS_AND_PERMISSIONS.md) · [Đặc tả UC](../business/modules/registration.md) · [Ranh giới](../architecture/MODULE_BOUNDARIES.md)

Gốc `vn.edu.ptit.courseproject.registration.contracts`. Các chữ ký mô tả phương thức Java nội bộ. Dùng tên tham số theo quy ước kiểu và lỗi trong tài liệu giao dịch. DTO đặt tại `dto/`, lấy ngữ cảnh tin cậy ở máy chủ.

## EnrollmentQuery

`query/EnrollmentQuery.java` · Bên sử dụng Huy, Nhi · 16.2–16.4, 16.11 · AT18, AT19

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getClassStudents(classId, filter, page)` | `PageResult<StudentSummary(studentId, studentCode, fullName, inScope)>` | Truy vấn danh sách theo quyền, giới hạn trường hiển thị. |
| `getEnrollmentSummary(classId)` | `EnrollmentSummary(inScopeCount, lockedCount, remainingCount, feasible, warnings)` | Đếm Sinh viên theo tập, tính cả người ở nhóm nháp trong số còn cần bố trí. Khi mở kiểm tra cả lớp. |
| `isInScope(classId, studentId)` | `boolean` | Xác minh tư cách học vụ hiện hành, đọc riêng lịch sử khi cần. |

## GroupQuery

`query/GroupQuery.java` · Bên sử dụng Huy, Nhi · 16.3, 16.8–16.9 · AT02, AT03, AT19

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getGroup(groupId)` | `GroupSummary(groupId, classId, name, leaderId, lockedAt?, dissolvedAt?)` | Chỉ trả trong phạm vi lớp hoặc hồ sơ. |
| `getLockedMembers(projectId)` | `List<StudentSummary>` | Dùng danh sách khóa để xác định ma trận điểm. Nhóm chưa khóa trả INVALID_STATE. |
| `isOfficialMember(projectId, studentId)` | `boolean` | Kiểm tra thành viên chính thức, mọi thành viên đủ điều kiện đều có thể nộp. |

## TopicQuery

`query/TopicQuery.java` · Bên sử dụng Nhi · 3.8, 16.5 · AT05, AT13

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `searchTopics(classId, filter, page)` | `PageResult<TopicSummary(topicId, title, description, source, available)>` | Giới hạn đề xuất riêng theo người xem và lớp. |
| `getTopicAvailability(classId, topicId, groupId?)` | `Availability(available, reason?)` | Đọc theo nhóm được phép xem. Kiểm tra lại khi gửi và khi duyệt. |

## ProjectQuery

`query/ProjectQuery.java` · Bên sử dụng Huy, Nhi · 16.4–16.12 · AT04, AT12, AT20, AT22

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getProject(projectId)` | `ProjectContext(projectId, classId, groupId, topicId?, status, version, currentAssignmentId?, supervisorId?)` | Đọc hồ sơ theo quyền. Các lệnh đánh giá so lại version và phân công. |
| `getProjectHistory(projectId, page)` | `PageResult<HistoryItem(revisionNo, snapshot, submittedAt, decisions, effectiveDueAt?)>` | Bản sao và quyết định đã cung cấp trong phạm vi được phép. |
| `getClassProjectSummary(classId, filter)` | `ProjectSummary(countsByStatus, pendingCount, overdueCount, warnings)` | Lọc trước khi đếm, giữ hồ sơ chờ quá hạn. |
| `getClosureReadiness(classId)` | `ClosureReadiness(pendingProjectIds, unresolvedStudentIds, duplicateStudentIds, activeAssignmentIds, exceptionIds, effectiveRegistrationEnd)` | Đối chiếu toàn lớp theo §3.15, loại Nháp đã giải tán. Chỉ người có quyền đối chiếu mới nhận danh sách định danh. |

## AssignmentQuery

`query/AssignmentQuery.java` · Bên sử dụng Huy, Nhi · 3.9, 3.14 · AT06, AT13

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getCurrentAssignment(projectId)` | `Optional<Assignment(assignmentId, lecturerId, startedAt, endedAt?)>` | Phân công còn hiệu lực của hồ sơ. |
| `getFinalAssignment(projectId)` | `Optional<Assignment>` | Chỉ phân công kết thúc cùng hồ sơ, loại GVHD từng bị thay. |
| `getCapacitySummary(classId)` | `CapacitySummary(minGroups, maxGroups, availableSlots, waitingGroups, warnings)` | Tính tải theo §3.9. Cảnh báo khác với căn cứ chặn. |

## BusinessExceptionQuery

`query/BusinessExceptionQuery.java` · Bên sử dụng Huy, Nhi · 14.4, 16.11 · AT20, AT22

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getOpenExceptions(classId)` | `List<ExceptionSummary(exceptionId, scope, exceptionType, reason, recordedAt)>` | Đối chiếu toàn lớp, kể cả trường hợp chưa có hồ sơ. |
| `getRelevantExceptions(scope)` | `List<ExceptionSummary>` | Lấy ngoại lệ áp dụng cho hồ sơ, Sinh viên và ngoại lệ cấp lớp thực sự liên quan. |

## ProjectCommand

`command/ProjectCommand.java` · Bên sử dụng Huy · 16.8–16.10 · AT09, AT11, AT12, AT14

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `recordFinalSubmission(projectRef, submissionId)` | `Transition` | IN_PROGRESS → FINAL_SUBMITTED khi nộp cuối kỳ hợp lệ lần đầu. Nộp tiếp giữ FINAL_SUBMITTED. |
| `beginGrading(projectRef, assignmentId, finalSubmissionId, sheetId)` | `Transition` | FINAL_SUBMITTED → GRADING sau đóng và khóa đúng bản. Mở lại dùng bảng hiện có. |
| `recordGradeFinalization(projectRef, assignmentId, sheetRef, finalizationId)` | `Transition` | GRADING → GRADED cùng bản chốt bất biến đã đủ điểm và rà soát. |
| `recordGradeReturn(projectRef, sheetRef, finalizationId, reason)` | `Transition` | GRADED → GRADING, đúng lần chốt và có lý do. Giữ phân công. |
| `completeAfterPublication(projectRef, sheetRef, finalizationId, assignmentId)` | `Transition` | GRADED → COMPLETED cùng công bố toàn bảng, kết thúc đúng phân công và giải phóng tải. |

## BusinessExceptionCommand

`command/BusinessExceptionCommand.java` · Bên sử dụng Nhi, Huy và dịch vụ nội bộ Vinh · 14.4, 16.2, 16.6–16.7 · AT06, AT07, AT18, AT22

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `recordRegistrationOpeningBlock(classId, evidence)` | `ExceptionSummary` | Nhi gọi khi hệ thống đến lịch nhưng chặn mở. Cả hai khóa đối tượng rỗng. |
| `resolveRegistrationOpeningBlock(classId, actualOpenAt, evidence)` | `Resolution` | Nhi gọi cùng thao tác thực sự mở thành công. Đổi lịch chưa đủ. |
| `recordPlanAdjustment(scope, evidence)` | `ExceptionSummary` | Nhi ghi căn cứ cần điều chỉnh vượt kế hoạch, gồm mốc và phạm vi tác động. |
| `resolvePlanAdjustment(scope, exceptionId, evidence)` | `Resolution` | Nhi ghi quyết định Phòng Giáo vụ và lịch trước, sau. Giữ ngoại lệ cơ hội gửi hoặc nộp còn tồn tại. |
| `recordSubmissionOpportunityIssue(projectId, assignmentId, evidence)` | `ExceptionSummary` | Vinh hoặc Huy ghi riêng khi phân công muộn chưa xác minh đủ cơ hội đúng hạn. |
| `resolveSubmissionOpportunityIssue(projectId, exceptionId, evidence)` | `Resolution` | Huy hoặc Vinh cung cấp căn cứ của Giảng viên phụ trách về lịch đủ thời gian hoặc lịch mới đã hiệu lực. Chỉ gia hạn trễ chưa đủ. |

## Dữ liệu và kiểm tra riêng

Scope gồm classId, projectId? và studentId? theo [§14.4](../database/DATABASE.md#exceptions). Evidence ghi nguyên nhân, thời điểm, tham chiếu nghiệp vụ và giá trị cũ, mới khi có. Resolution gồm exceptionId, resolvedAt và resolutionNote. Khi có nhiều căn cứ, lưu lịch sử và chỉ giải quyết sau khi đủ căn cứ. Ngoại lệ gửi lại, danh sách và thiếu nguồn lực do Registration quản lý trong chính luồng gốc.

Transition trả projectId, trạng thái trước và sau, version mới và assignmentId đã kết thúc nếu có. ProjectCommand kiểm tra quyền đúng hành động và phiên bản hồ sơ. Assessment chịu trách nhiệm kiểm tra sheetRef và căn cứ ghi trước khi gọi. Sai bản trả VERSION_CONFLICT, sai chuyển trạng thái trả INVALID_STATE. Thử lệnh cũ sau khi chốt lại, gửi lặp và thay phân công giữa hai yêu cầu.
