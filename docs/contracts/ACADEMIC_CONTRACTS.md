# Hợp đồng Academic · Trần Thảo Nhi · Bước 3 v1.0

[Quy ước và 11 giao dịch](CROSS_MODULE_TRANSACTIONS.md) · [Phạm vi quyền](../business/01-ACTORS_AND_PERMISSIONS.md) · [Đặc tả UC](../business/modules/academic.md) · [Ranh giới](../architecture/MODULE_BOUNDARIES.md)

Gốc `vn.edu.ptit.courseproject.academic.contracts`. Các chữ ký mô tả phương thức Java nội bộ. Dùng tên tham số theo quy ước kiểu và lỗi trong tài liệu giao dịch. DTO đặt tại `dto/`, lấy ngữ cảnh tin cậy ở máy chủ.

## AccountQuery

UC-010 · `resolveStudentCodes(Set<String> codes)` chỉ dùng cho Phòng Giáo vụ trong giao dịch cập nhật danh sách. Trả ánh xạ mã viết hoa sang ID đang hoạt động. M2 từ chối toàn bộ nếu thiếu mã hoặc trùng. `getStudentCodes(Set<Long> userIds)` trả ánh xạ ID sang mã sau kiểm tra tài khoản, M2 chịu trách nhiệm giới hạn tập ID theo phạm vi đã kiểm tra như khi gọi `getAccounts`.

`query/AccountQuery.java` · Bên sử dụng Huy, Vinh · 16.1 · AT13, AT17

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getAccount(userId)` | `AccountSummary(userId, fullName, userType, enabled)` | Chỉ thông tin người liên quan trong phạm vi thao tác. Loại thông tin xác thực khỏi DTO. |
| `getAccounts(userIds)` | `List<AccountSummary>` | Lấy theo tập đã giới hạn phạm vi, phục vụ danh sách và đối chiếu. |
| `isAccountEnabled(userId)` | `boolean` | Xác minh tài khoản còn hiệu lực cho nghiệp vụ đang xử lý. |

## ClassQuery

`boolean isRegistrationOpeningTask(Long classId)` chỉ đúng trong giao dịch mở đăng ký tự động của chính lớp đó, không có phiên người dùng. M1 chỉ dùng để kiểm tra lịch. M2 chỉ dùng khi đọc sĩ số, định mức, ngoại lệ hoặc xử lý `REGISTRATION_NOT_OPENED`. Thiếu phiên không tự cấp quyền.

`query/ClassQuery.java` · Bên sử dụng Huy, Vinh · 16.2, 16.7, 16.11 · AT18, AT22

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getClassInfo(classId)` | `ClassInfo(classId, code, courseId, semesterId, status)` | Đọc lớp theo tư cách và phạm vi. |
| `getRegistrationPolicy(classId)` | `RegistrationPolicy(classId, minMembers, maxMembers, registrationOpensAt?, registrationDueAt?, resubmissionDueAt?, reviewDueAt?, actualOpenAt?, resendDuration)` | Phân biệt lịch dự kiến với mở thực tế. Tra cả hạn riêng bên Registration. |
| `getClassPlan(classId)` | `ClassPlan(classId, planStartsAt?, planEndsAt?, reviewDueAt?)` | Kiểm tra lịch điều chỉnh và điều kiện vượt kế hoạch. |
| `getClassState(classId)` | `ClassState(status, activeAt?, actualOpenAt?, rubricLockedAt?, closedAt?)` | Đọc lại dưới khóa trước thao tác ghi. Sau kết thúc chỉ tra cứu theo quyền. |

## LecturerQuery

`query/LecturerQuery.java` · Bên sử dụng Vinh, Huy · 16.1, 16.6 · AT06, AT18

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getCoordinator(classId)` | `Optional<LecturerSummary>` | Theo phân công phụ trách còn hiệu lực. Chưa phân công trả rỗng. |
| `getClassLecturers(classId)` | `List<LecturerSummary(lecturerId, fullName, isActive, maxSupervisedGroups)>` | Danh sách theo lớp được phép tra cứu. |
| `getLecturerEligibility(classId, lecturerId)` | `Eligibility(isActive, enabled, maxSupervisedGroups)` | Academic xác minh tư cách. Registration tính tải thực tế dưới khóa. |
| `isCurrentCoordinator(classId, lecturerId)` | `boolean` | Kiểm tra phân công hiện hành độc lập với quyền GVHD. |

## RubricQuery

BR24 · `Map<Long, CriterionCode> getPublishedCriterionCodes(Long classId, Long projectId)` trả ánh xạ ID sang mã tiêu chí đã khóa cho GVHD cuối cùng của hồ sơ Hoàn thành đúng lớp, theo `ProjectQuery`. Từ chối ngoài phạm vi bằng `ACCESS_DENIED`. Không trả trọng số, tên hay điểm. M1 lấy điểm và trọng số từ bản công bố.

`query/RubricQuery.java` · Bên sử dụng Huy, Vinh khi cần trong phạm vi lớp · 16.2, 16.9, UC-070 · AT10, AT13, AT18

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `getRubric(classId)` | `Rubric(classId, criteria, lockedAt?)` | Sinh viên thuộc lớp được xem trước khi có nhóm và sau khi khóa. criteria gồm criterionId, code, name, weightPercent. |
| `getLockedRubric(classId)` | `Rubric` | Phục vụ chấm. Đủ PROGRESS, PRODUCT, REPORT, trọng số dương tổng 100 và có dấu khóa. Sai điều kiện trả INVALID_STATE. |

## AuditLogWriter

`command/AuditLogWriter.java` · Bên sử dụng Huy, Vinh, Nhi · 3.18, NFR08 · AT12, AT18–22

| Phương thức | Dữ liệu trả về | Điều kiện, kết quả và ngoại lệ |
| --- | --- | --- |
| `record(event)` | `void` | event gồm action, entityType, entityId, fromStatus?, toStatus?, reason?, details?. Lấy actor và occurredAt tại máy chủ. Sự kiện hệ thống hợp lệ ghi định danh ngữ cảnh. Ghi cùng giao dịch, lỗi ghi hủy cả thao tác. |

## Dữ liệu và kiểm tra riêng

Dùng RegistrationPolicy và ClassPlan cùng một trạng thái lớp. Ở Chuẩn bị, từng mốc có thể rỗng. Mở thực tế khóa sĩ số và trọng số, chặn ghi vào lớp đã kết thúc. Trường criteria là danh sách ba tiêu chí khi đã khóa. Credentials và dữ liệu phiên thuộc Academic. Dùng ACCESS_DENIED khi tài khoản khóa hoặc thiếu quyền, INVALID_STATE khi cấu hình chưa đủ cho tác vụ.

Thử cặp Giảng viên kiêm nhiệm mất quyền phụ trách nhưng còn quyền hướng dẫn. Gây lỗi ghi nhật ký và đối chiếu rollback cả thay đổi nghiệp vụ.

### Danh sách lớp cho công bố

`ClassQuery.listAdminClassIds()` chỉ dành cho ADMIN đang hoạt động. Trả ID theo thứ tự mã lớp, trả danh sách rỗng khi chưa có lớp. M1 dùng cho trang công bố. Từ chối vai trò khác bằng ACCESS_DENIED.
