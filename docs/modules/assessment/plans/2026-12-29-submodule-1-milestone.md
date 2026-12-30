# Kế hoạch triển khai Sub-module 1 · `assessment/milestone` (Lịch nộp và gia hạn)

- **Ngày lập**: 2026-12-29 (+07:00)
- **Phụ trách**: Trần Huy (`N23DCCN095`) · Module 1 (`assessment`)
- **Nhánh dự kiến**: `feat/assessment/milestone`
- **Căn cứ chính thức**:
  - [REQUIREMENTS.md](../../../../REQUIREMENTS.md) · Phân công 5.0
  - [assessment.md](../../../business/modules/assessment.md) · Đặc tả UC-028, UC-029, UC-030, UC-064, UC-069
  - [06-BUSINESS_FLOWS.md](../../../business/06-BUSINESS_FLOWS.md) (§3.4, §3.10) · [01-ACTORS_AND_PERMISSIONS.md](../../../business/01-ACTORS_AND_PERMISSIONS.md) (§3.3, §3.14) · [02-BUSINESS_RULES.md](../../../business/02-BUSINESS_RULES.md) (BR11–BR13, BR19–BR20)
  - [ASSESSMENT_CONTRACTS.md](../../../contracts/ASSESSMENT_CONTRACTS.md) · [CROSS_MODULE_TRANSACTIONS.md](../../../contracts/CROSS_MODULE_TRANSACTIONS.md) (§16.7)
  - [DATA_DICTIONARY.md](../../../database/DATA_DICTIONARY.md) · [V010__create_milestones.sql](../../../../src/main/resources/db/migration/V010__create_milestones.sql) · [09_milestones.sql](../../../../src/dev/resources/db/seed/09_milestones.sql)
  - [MASTER.md](../../../../design-system/MASTER.md) · [UI_COMPONENTS.md](../../../guides/UI_COMPONENTS.md) · [FRONTEND_GUIDE.md](../../../guides/FRONTEND_GUIDE.md)
  - [assessment.md (Nghiệm thu)](../../../testing/assessment.md) · [ACCEPTANCE_MATRIX.md](../../../testing/ACCEPTANCE_MATRIX.md)

---

## 1. Phạm vi chức năng & hợp đồng

| Hạng mục | Mô tả | Tác nhân / Bên gọi | Màn hình / BM | Mã AT trọng tâm |
| --- | --- | --- | --- | --- |
| **UC-028** | Tạo, cập nhật, xóa mốc nộp (chỉ xóa/đổi loại/đổi mở khi chưa có bài nộp) | Giảng viên phụ trách lớp | UI08 · FR08, BM08 | AT07.5, AT07.6 |
| **UC-029** | Cấu hình thời gian nhận bài trễ (`closes_at = due_at` nếu không nhận trễ, `closes_at > due_at` nếu nhận trễ) | Giảng viên phụ trách lớp | UI08 · FR08, BM08 | AT07.2, AT07.6 |
| **UC-030** | Theo dõi tình trạng nộp theo mốc (lịch hiệu lực từng nhóm, phiên bản mới nhất, phân loại đã ghi, lịch sử gia hạn) | Giảng viên phụ trách lớp | UI08 · FR08, BM08 | AT07, AT13 |
| **UC-064** | Gia hạn nộp đúng hạn (`ON_TIME`) hoặc mở rộng nhận bài trễ (`LATE_WINDOW`) cho toàn lớp hoặc riêng nhóm; xác minh/giải quyết ngoại lệ phân công muộn (`LATE_ASSIGNMENT_SUBMISSION`) | Giảng viên phụ trách lớp | UI08 · FR08, BM08 | AT07.3–4, AT07.7–16, AT12.4, AT22.13–14 |
| **UC-069** | Xem danh sách mốc nộp và lịch hiệu lực của nhóm (kể cả gia hạn áp dụng và trạng thái khóa chấm) | Sinh viên (thành viên chính thức) | UI07 · FR08, BM08 | AT07, AT13 |
| **Contract `MilestoneQuery`** | `getClassMilestones`, `getEffectiveSchedule`, `checkScheduleConsistency`, `getSubmissionOpportunity` | Nhi (`academic`), Vinh (`registration`) | `assessment/contracts/query/` | AT07, AT18, AT22 |

---

## 2. Quyết định kiến trúc & ranh giới đã chốt

### 2.1. Lấy danh sách hồ sơ của lớp cho UC-030 & UC-064 (không tự ý sửa `public-api.txt`)
- Hợp đồng `ProjectQuery` hiện tại (đã khóa 18 interface / 57 phương thức trong `public-api.txt`) chưa có phương thức liệt kê toàn bộ hồ sơ theo `classId` (cần cho bảng tình trạng nộp UC-030 và danh sách chọn nhóm ở UC-064, bao gồm cả các nhóm `IN_PROGRESS` chưa nộp bài lần nào).
- **Hướng xử lý**:
  - Giữ nguyên `public-api.txt` theo [GIT_WORKFLOW.md](../../../guides/GIT_WORKFLOW.md) §3 (không tự ý đổi hợp đồng khi chưa thống nhất với Vinh).
  - Định nghĩa port nội bộ `ClassProjectDirectory` trong `assessment/milestone/application/` trả DTO tối thiểu `ProjectBrief(projectId, groupName, status)`.
  - Triển khai adapter read-only `JdbcClassProjectDirectory` trong `assessment/milestone/infrastructure/persistence/` chỉ đọc `projects` kết hợp `student_groups` trong cùng PostgreSQL, tuyệt đối không ghi và không import lớp Java nào của `registration` (đạt 100% kiểm tra `jdeps` trong `ContractSurfaceTest`).
  - Ghi nhận đề xuất bổ sung query liệt kê hồ sơ theo lớp vào `ProjectQuery` khi phối hợp với Vinh; khi hợp đồng mới được chốt chỉ cần thay đúng 1 adapter mà không ảnh hưởng tầng `application`/`presentation`.

### 2.2. Đăng ký Spring Bean (`MilestoneConfiguration`) & bảo toàn `DevStubConfiguration`
- Các test nền tảng hiện có (`DatabaseStartupTest`, `WebSecurityTest`, `UiFormTest`, `UiResourceTest`, `SemesterExampleTest`) khởi động `CourseProjectApplication` khi M2 (`registration`) và M3 (`academic`) chưa có bean thật trong `src/main/`, còn `DevStubConfiguration` mới có 9 Query stub (chưa có `AccountQuery`, `AuditLogWriter`, `BusinessExceptionCommand`).
- **Hướng xử lý**:
  - Đăng ký bean của `assessment/milestone` trong `MilestoneConfiguration` (`@Configuration(proxyBeanMethods = false)`) với `@ConditionalOnBean` cho tập hợp đồng M2/M3 phụ thuộc (`ClassQuery`, `LecturerQuery`, `AccountQuery`, `AuditLogWriter`, `ProjectQuery`, `GroupQuery`, `AssignmentQuery`, `BusinessExceptionQuery`, `BusinessExceptionCommand`).
  - **Không** dùng `@Primary`, **không** sửa vùng dùng chung và **chưa** gỡ `MilestoneQueryStub` trong `DevStubConfiguration` ở bước này để toàn bộ 26 lớp / 159 ca nền tảng giữ xanh 100%.
  - Trong bộ kiểm thử tích hợp riêng của `milestone`, cung cấp test doubles cho M2/M3 để kích hoạt `MilestoneConfiguration` và chạy kiểm thử đầy đủ trên PostgreSQL 18.7 Testcontainers + Hibernate `ddl-auto=validate` + MockMvc.
  - Khi M2/M3 hoàn tất provider thật (hoặc khi nhóm chốt bật chế độ demo `-Pdev` cho UI08), gỡ `MilestoneQueryStub` khỏi `DevStubConfiguration` và chạy lại `ProviderSelectionTest` + `ConsumerExpectations`.

### 2.3. Ma trận phân quyền cho UI08, UI07 và `MilestoneQuery`
- **UI08 (`/classes/{classId}/milestones/**`)**: chỉ cấp quyền cho **Giảng viên phụ trách lớp hiện hành** (`LecturerQuery.isCurrentCoordinator(classId, actorId)` và `AccountQuery.isAccountEnabled(actorId)`), khớp bảng UC3 ([08-TRACEABILITY_MATRIX.md](../../../business/08-TRACEABILITY_MATRIX.md)) và điều hướng [MASTER.md](../../../../design-system/MASTER.md) §4. Phòng Giáo vụ, GVHD thuần, Giảng viên phụ trách lớp khác, Sinh viên và tài khoản bị khóa đều bị từ chối `403 ACCESS_DENIED`.
- **UI07 (`/projects/{projectId}/milestones` — UC-069)**: chỉ cấp quyền cho **Sinh viên là thành viên chính thức của nhóm** (`GroupQuery.isOfficialMember(projectId, actorId)` và `AccountQuery.isAccountEnabled(actorId)`).
- **Hợp đồng `MilestoneQuery`**:
  - `getClassMilestones(classId)`: kiểm tra phạm vi lớp qua `ClassQuery.getClassInfo(classId)` (`ADMIN`, `COORDINATOR`, `LECTURER` của lớp, `STUDENT` của lớp).
  - `getEffectiveSchedule(projectId, milestoneId)`: kiểm tra phạm vi hồ sơ qua `ProjectQuery.getProject(projectId)` và xác minh mốc thuộc đúng `project.classId()`.
  - `checkScheduleConsistency(classId, proposedPlan)`: chỉ cho `ADMIN` hoặc `COORDINATOR` hiện hành của lớp.
  - `getSubmissionOpportunity(projectId, assignmentId)`: chỉ cho `ADMIN` hoặc `COORDINATOR` hiện hành của lớp chứa `projectId`; xác minh khớp `assignmentId` hiện hành (sai trả `VERSION_CONFLICT`, chưa phân công trả `INVALID_STATE`).

---

## 3. Quy tắc nghiệp vụ trọng yếu cần thực thi chính xác

1. **Tính lịch hiệu lực (`EffectiveSchedule`) — đồng nhất với [09_milestones.sql](../../../../src/dev/resources/db/seed/09_milestones.sql)**:
   - Không ghi đè bảng `milestones` khi gia hạn toàn lớp; mọi lần gia hạn (lớp `project_id IS NULL` hoặc nhóm `project_id IS NOT NULL`) đều lưu trong `milestone_extensions`.
   - Lịch chung hiện hành của mốc = `max(m.due_at, classExt.due_after)` và `max(m.closes_at, classExt.closes_after)`.
   - Lịch hiệu lực của hồ sơ = hợp nhất theo giá trị **muộn hơn** giữa lịch chung và lịch riêng (`max(classDue, projectDue)` và `max(classCloses, projectCloses)`), bảo toàn quyền đã cấp cho nhóm (AT07.8).
   - Hồ sơ đã có `grade_sheets` (`gradingLocked = true`): bỏ qua mọi gia hạn có `changed_at > grade_sheets.grading_started_at`; mốc `FINAL` giữ đúng `final_effective_closes_at` đã khóa (AT07.9, AT12.4).
2. **Ràng buộc tạo/sửa/xóa mốc (UC-028, UC-029)**:
   - `name`: bắt buộc, ≤ 150 ký tự. `type`: `PROGRESS` hoặc `FINAL` (tối đa 1 `FINAL`/lớp, chốt thêm bằng `uq_milestones_active`).
   - `opens_at <= due_at <= closes_at`; nếu không nhận trễ đặt `closes_at = due_at` (AT07.2).
   - Kế hoạch lớp: `opens_at >= planStartsAt` (nếu có), `closes_at <= planEndsAt` (nếu có — AT07.13).
   - Lịch đăng ký: nếu `reviewDueAt != null`, mốc `PROGRESS` phải có `due_at > reviewDueAt`.
   - Liên mốc: mọi `PROGRESS` phải có `due_at <= FINAL.due_at` và `closes_at <= FINAL.closes_at` (AT07.5, AT07.10).
   - **Bảo toàn mốc đã có bài nộp (AT07.6)**: chặn xóa, chặn đổi `type`, chặn đổi `opens_at`, chặn sửa trực tiếp `due_at`/`closes_at` qua form UC-028/029 (bắt buộc qua UC-064). Mốc đã có `milestone_extensions` không xóa cứng và không rút ngắn hạn.
3. **Gia hạn & ngoại lệ phân công muộn (UC-064, QĐ03)**:
   - Lớp phải khác `CLOSED`. Gia hạn riêng yêu cầu hồ sơ thuộc đúng lớp, **chưa có `grade_sheets`** và trạng thái thuộc `{APPROVED, IN_PROGRESS, FINAL_SUBMITTED}` (chặn `GRADING`, `GRADED`, `COMPLETED`, `NOT_COMPLETED` — AT07.4, AT07.16, AT12.4).
   - `ON_TIME`: `due_after > due_before` và `closes_after >= max(closes_before, due_after)`.
   - `LATE_WINDOW`: `due_after == due_before` và `closes_after > closes_before`.
   - `reason`: bắt buộc, không rỗng sau trim, ≤ 2.000 ký tự.
   - Kiểm tra lại `closes_after <= planEndsAt` và thứ tự liên mốc `PROGRESS <= FINAL` (cả lịch chung và lịch hiệu lực các nhóm bị ảnh hưởng — AT07.10, AT07.13).
   - Bảo toàn 100% dữ liệu bảng `submissions` đã ghi (`is_late`, `effective_*` không thay đổi — AT07.11).
   - Với hồ sơ có ngoại lệ mở `LATE_ASSIGNMENT_SUBMISSION`:
     - `LATE_WINDOW` giữ nguyên ngoại lệ mở (AT07.14).
     - `ON_TIME` bảo đảm `accessFrom < newEffectiveDue` (hoặc thao tác xác minh lịch hiện hành còn phù hợp) và người phụ trách xác nhận căn cứ → gọi `BusinessExceptionCommand.resolveSubmissionOpportunityIssue` trong cùng giao dịch.
4. **Khóa đồng thời & Nhật ký (§16.7)**:
   - Xác minh quyền & trạng thái lớp → khóa bi quan các mốc của lớp (`SELECT ... FROM milestones WHERE class_id = ? ORDER BY id FOR UPDATE`) → đọc lại dữ liệu (bài nộp, `grade_sheets`, trạng thái hồ sơ, gia hạn hiện hành) → ghi `milestones`/`milestone_extensions` → ghi `AuditLogWriter.record` (lỗi audit hủy toàn bộ giao dịch).
   - Dùng `ServerTime.now()` cho thời điểm máy chủ và `ServerTime.DISPLAY_ZONE` (`Asia/Ho_Chi_Minh`) khi hiển thị/nhập liệu.

---

## 4. Cây tệp triển khai

### 4.1. Mã Java (`src/main/java/vn/edu/ptit/courseproject/assessment/milestone/`)
- `domain/`:
  - `MilestoneEntity.java` — ánh xạ bảng `milestones` (V010).
  - `MilestoneExtensionEntity.java` — ánh xạ bảng `milestone_extensions` (V010).
  - `ExtensionKind.java` — enum `ON_TIME`, `LATE_WINDOW`.
  - `MilestoneSchedulePolicy.java` — quy tắc thuần: tính `EffectiveSchedule`, kiểm tra thứ tự nội bộ/liên mốc/kế hoạch, kiểm tra điều kiện kéo dài, đánh giá `Opportunity` sau phân công muộn.
- `infrastructure/`:
  - `MilestoneConfiguration.java` — cấu hình `@ConditionalOnBean` cho các bean của `milestone`.
  - `persistence/JpaMilestoneRepository.java` — Spring Data JPA + khóa bi quan `FOR UPDATE` theo `classId ORDER BY id`.
  - `persistence/JpaMilestoneExtensionRepository.java` — Spring Data JPA cho `milestone_extensions`.
  - `persistence/AssessmentMilestoneReadDao.java` — `JdbcTemplate` đọc nội bộ bảng `submissions` và `grade_sheets` (cùng module `assessment`).
  - `persistence/JdbcClassProjectDirectory.java` — triển khai `ClassProjectDirectory` đọc read-only danh sách hồ sơ của lớp.
- `application/`:
  - `ClassProjectDirectory.java` — port đọc danh sách `ProjectBrief(projectId, groupName, status)` theo lớp.
  - `MilestoneQueryService.java` — thực thi `MilestoneQuery` (4 method công khai) + đọc dữ liệu cho UC-030 và UC-069.
  - `MilestoneService.java` — thực thi giao dịch ghi UC-028, UC-029, UC-064 và xác minh cơ hội nộp.
  - `dto/`: `MilestoneInput`, `MilestoneExtensionInput`, `MilestoneView`, `MilestoneExtensionView`, `MilestoneTrackingView`, `ProjectMilestoneView`, `ProjectBrief`, `InvalidMilestoneFields`.
- `presentation/`:
  - `MilestoneController.java` — UI08 (`/classes/{classId}/milestones/**`).
  - `ProjectMilestoneController.java` — UI07 (`/projects/{projectId}/milestones`).
  - `form/`: `MilestoneForm`, `MilestoneExtensionForm`.

### 4.2. Giao diện Thymeleaf & JS
- `src/main/resources/templates/assessment/milestone/`:
  - `list.html` (UI08 — danh sách mốc, cảnh báo thiếu `PROGRESS`/`FINAL`, thao tác tạo/sửa/xóa/xem/gia hạn).
  - `form.html` (UC-028, UC-029 — tạo & sửa mốc, cấu hình nhận bài trễ).
  - `detail.html` (UC-030 — theo dõi tình trạng nộp từng nhóm theo mốc + lịch sử gia hạn).
  - `extend.html` (UC-064 — gia hạn đúng hạn / mở rộng nhận trễ theo lớp hoặc nhóm + xác nhận giải quyết ngoại lệ phân công muộn).
  - `project-schedule.html` (UC-069 / UI07 — mốc nộp và lịch hiệu lực của nhóm).
  - `fragments/extension-history.html` — fragment bảng lịch sử gia hạn dùng chung nội bộ `milestone`.
- `src/main/resources/static/js/assessment/milestone-form.js` — bật/tắt ô `closesAt` theo checkbox nhận trễ và ẩn/hiện ô `dueAfter` theo `ON_TIME`/`LATE_WINDOW` (máy chủ luôn kiểm tra lại).

### 4.3. Kiểm thử (`src/test/java/vn/edu/ptit/courseproject/assessment/milestone/`)
- `domain/MilestoneSchedulePolicyTest.java` — unit test mọi biên thời gian & chính sách.
- `application/MilestoneQueryIntegrationTest.java` — tích hợp PostgreSQL 18.7 Testcontainers cho 4 phương thức `MilestoneQuery`.
- `application/MilestoneServiceIntegrationTest.java` — tích hợp PostgreSQL 18.7 Testcontainers cho UC-028/029/030/064/069, rollback audit, cạnh tranh tạo 2 `FINAL`, và toàn bộ ca AT07 / AT12.4 / AT22.13–14.
- `presentation/MilestoneWebMvcTest.java` — MockMvc + CSRF + phân quyền trước binding/validation + escape HTML + không lộ dữ liệu khi mất quyền.
- `support/MilestoneTestSupport.java` — test fakes cho M2/M3 và fixture PostgreSQL.

---

## 5. Lộ trình triển khai 5 giai đoạn

1. **Giai đoạn 1 · Domain & Persistence**: Tạo entity, enum, `MilestoneSchedulePolicy`, repository JPA, `AssessmentMilestoneReadDao`, `JdbcClassProjectDirectory`. Chạy `MilestoneSchedulePolicyTest` và `DatabaseStartupTest` (`ddl-auto=validate`).
2. **Giai đoạn 2 · Hợp đồng `MilestoneQuery`**: Triển khai `MilestoneQueryService` và `MilestoneConfiguration`. Chạy `MilestoneQueryIntegrationTest`, `ContractSurfaceTest`, `ProviderSelectionTest`.
3. **Giai đoạn 3 · Nghiệp vụ ghi (`MilestoneService`)**: Triển khai UC-028, UC-029, UC-064, xác minh cơ hội nộp, UC-030 và UC-069. Chạy `MilestoneServiceIntegrationTest` đối chiếu đủ AT07.2–4, AT07.6–16, AT12.4, AT22.13–14.
4. **Giai đoạn 4 · UI08 & UI07 (Controller, Form, Thymeleaf, JS)**: Xây dựng 2 controller, 2 form DTO, 5 template + 1 fragment theo Base UI 1.0, `milestone-form.js`. Chạy `npm run build:css` và `MilestoneWebMvcTest`.
5. **Giai đoạn 5 · Hồi quy & Nhật ký**: Chạy toàn bộ test `milestone` + hồi quy nền tảng (`ContractSurfaceTest`, `ProviderSelectionTest`, `DatabaseStartupTest`, `WebSecurityTest`, `SemesterExampleTest`), rà đối chiếu mã AT và cập nhật [MODULE1.md](../MODULE1.md).

---

## 6. Điểm cần phối hợp liên module (ghi nhận cho đợt tích hợp)
- **Với Vinh (`registration`)**: Thống nhất bổ sung query liệt kê danh sách hồ sơ theo `classId` vào `ProjectQuery` (để thay `JdbcClassProjectDirectory` về sau).
- **Với Nhi (`academic`) & Vinh (`registration`)**: Khi M2/M3 hoàn thành các provider thật cho `ClassQuery`, `LecturerQuery`, `AccountQuery`, `AuditLogWriter`, `ProjectQuery`, `GroupQuery`, `AssignmentQuery`, `BusinessExceptionQuery`, `BusinessExceptionCommand`, tiến hành gỡ `MilestoneQueryStub` khỏi `DevStubConfiguration` và chạy kiểm thử tích hợp 3 module trên PostgreSQL.
