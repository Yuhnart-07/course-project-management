# M1 Assessment · Thiết kế và kế hoạch triển khai Sub-module 3 (`feedback`)

**Phiên bản 1.1 · 29/12/2026 · Đã đối chiếu hệ thống đại học thực tế, chốt phương án F1–F4**

Bản 1.1 bổ sung đối chiếu quy trình và cổng quản lý đồ án/LMS của các trường đại học (Moodle, Canvas LMS tại Iowa State/UIUC, Gradescope, University of Edinburgh EUCLID & HPP, University of Manchester eProg, The Open University PGR Manager, NUS/NTU FYP Portal, PTIT/UIT/UEF) để chốt và tinh chỉnh `F1`–`F4` phù hợp với `RULE_ver12`.

**Mục tiêu** — Hoàn thiện nhóm chức năng **Hướng dẫn và phản hồi** trên `UI07` thuộc Module 1 (`assessment`): Giảng viên hướng dẫn có phân công hướng dẫn còn hiệu lực ghi nhận xét bất biến trên từng phiên bản bài nộp trong thời gian nhận bài (`UC-035`), Sinh viên và Giảng viên hướng dẫn đúng phạm vi xem lịch sử phản hồi theo từng phiên bản (`UC-036`), và Giảng viên hướng dẫn hiện hành hoặc Giảng viên hướng dẫn cuối cùng xem chi tiết nhóm, hồ sơ và lịch sử đồ án được hướng dẫn (`UC-048`).

**Căn cứ** — [Yêu cầu M1](../REQUIREMENTS.md) · [Phân công 5.0](../../../../REQUIREMENTS.md) · [UC M1](../../../business/modules/assessment.md) · [Quyền §3.3 & §3.14](../../../business/01-ACTORS_AND_PERMISSIONS.md) · [Quy tắc & BR](../../../business/02-BUSINESS_RULES.md) · [FR & BM](../../../business/03-FUNCTIONAL_REQUIREMENTS.md) · [Luồng §3.10](../../../business/06-BUSINESS_FLOWS.md) · [Kiến trúc 1.1](../../../architecture/PROJECT_ARCHITECTURE.md) · [Bản đồ kiến trúc](../../../architecture/ARCHITECTURE_MAP.md) · [Ranh giới](../../../architecture/MODULE_BOUNDARIES.md) · [CSDL V011](../../../database/DATABASE.md) · [Giao dịch §16.8](../../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [Giao diện UI07](../../../guides/FRONTEND_GUIDE.md) · [Nghiệm thu AT13 & AT21](../../../testing/ACCEPTANCE_MATRIX.md).

**Công nghệ** — Java 17, Spring Boot 4.2.0, Spring MVC, Spring Security, Thymeleaf, Tailwind CSS 4.3.5, JavaScript thuần, JDBC/JPA trong cùng giao dịch PostgreSQL 18.7, Maven Wrapper và Testcontainers.

---

## 1. Phạm vi xin phê duyệt và các quyết định thiết kế

Sub-module 3 triển khai trọn vẹn 3 Use Case còn lại của nhóm Hướng dẫn và phản hồi trong M1:

| Mã UC | Tác nhân | FR / BM / UI | Căn cứ BR & AT | Phạm vi thực hiện |
| --- | --- | --- | --- | --- |
| `UC-035` | Giảng viên hướng dẫn | `FR10`, `BM10`, `UI07` | §3.3, §3.10, `BR24`, `AT21` | Ghi nhận xét bất biến gắn với phiên bản bài nộp trong thời gian nhận bài hiệu lực của mốc, có kiểm tra quyền, khóa đồng thời, chống gửi lặp và ghi nhật ký. |
| `UC-036` | Sinh viên *(và GVHD theo §3.3/§3.14)* | `FR10`, `BM10`, `UI07` | §3.3, §3.14, `BR13`, `BR24`, `AT13`, `AT21` | Xem đầy đủ phản hồi thuộc đúng phiên bản bài nộp của nhóm hoặc đồ án được hướng dẫn (kể cả quyền lịch sử của GVHD cuối cùng). |
| `UC-048` | Giảng viên hướng dẫn | `FR12`, `BM12`, `UI07` | `BR09`, `BR24`, `AT13`, `AT21` | Xem chi tiết nhóm, thành viên đã khóa, phân công, đề tài & lịch sử đăng ký/xét duyệt phân trang, tóm tắt lịch nộp, bài nộp, phản hồi và tình trạng khóa chấm. |

**Ngoài phạm vi Sub-module 3**: Bắt đầu chấm, nhập điểm, rà soát điểm và chốt bảng điểm (`UC-039`–`UC-041` · Sub-module 4 `grading`); kiểm tra, trả lại và công bố bảng điểm (`UC-038`, `UC-055`, `UC-056` · Sub-module 5 `publication`); thay đổi hợp đồng liên module, migration mới hay UI01/UI02 của M3.

### Bốn quyết định thiết kế đã chốt sau đối chiếu hệ thống đại học thực tế (`F1`–`F4`)

| Mã | Vấn đề thiết kế | Thực tế tại các trường đại học & LMS | Phương án chốt áp dụng cho Đề tài 33 |
| --- | --- | --- | --- |
| **F1** | Cửa sổ và phiên bản được phản hồi ở `UC-035` | **Moodle** (*Assignment · Multiple Attempts*), **Canvas** (*SpeedGrader* tại Iowa State, UIUC), **Gradescope** và cổng đồ án **PTIT/UIT/UEF** đều lưu lịch sử từng phiên bản nộp (`Attempt 1, 2...`) và gắn nhận xét theo từng phiên bản để đối chiếu tiến bộ. Nỗi đau phổ biến của Moodle/Canvas là giảng viên dễ nhầm bản cũ khi sinh viên vừa nộp bản mới, và sinh viên khó chuyển qua lại để đọc nhận xét của `v1` khi làm `v2`. | Kiểm tra theo `EffectiveSchedule` của **đúng mốc chứa phiên bản bài nộp** (`effectiveOpensAt <= now <= effectiveClosesAt`, đã gồm gia hạn chung/riêng), lớp `ACTIVE`, hồ sơ `IN_PROGRESS`/`FINAL_SUBMITTED`, chưa khóa chấm. Cho phép nhiều phản hồi bất biến trên bất kỳ phiên bản nào thuộc mốc còn mở (kể cả `v1` khi đã có `v2`). **Học hỏi bổ sung cho `UI07`**: (1) nếu đang mở phiên bản cũ hơn bản mới nhất của mốc thì hiện banner thông tin *"Nhóm đã nộp phiên bản mới hơn (`vN`). Phản hồi này gắn với `vK`"* kèm liên kết chuyển nhanh; (2) đặt bộ chuyển nhanh giữa các phiên bản cùng mốc ngay trên trang phản hồi. |
| **F2** | Chống gửi lặp & căn cứ đồng thời cho `BM10` | Trong **Canvas SpeedGrader** và **Gradescope**, khi sinh viên nộp thêm bài trong lúc giảng viên đang nhập nhận xét, phản hồi vẫn gắn chính xác vào `submission_id` (attempt) bất biến đã mở chứ không bị hủy oan; ngược lại, khi vai trò hướng dẫn bị thu hồi (**Manchester eProg**, **Open University PGR Manager**, **Edinburgh EUCLID**) hoặc đã khóa chấm (**Gradescope**), thao tác ghi từ phiên cũ bị chặn ngay ở máy chủ. | Dùng `request_deduplications` (`operation = 'FEEDBACK'`) + `requestKey` do máy chủ cấp để chống gửi lặp, kèm đối chiếu `assignmentId` đang xác nhận (chặn phân công cũ theo §3.18). **Không** ép khớp cứng `projectVersion` để tránh chặn oan GVHD khi Sinh viên nộp bài cuối kỳ (hoặc nộp thêm phiên bản) trong lúc GVHD đang gõ nhận xét cho phiên bản bất biến trước đó; vẫn khóa đầy đủ lớp → hồ sơ/phân công → mốc → dedup → hàng `submissions` để chặn tuyệt đối khi thay GVHD, khóa chấm, quá đóng hoặc kết thúc. |
| **F3** | Đường dẫn và cách nối `UC-048` với `UI07` không tạo vòng phụ thuộc | Cổng đồ án/FYP của **NUS** (*Project Administration System / mySoC-apps*), **NTU**, **University of Toronto**, **University of Waterloo** và **University of Edinburgh (HPP)** đều tổ chức một trang *Supervisor Project Details* tập trung (đề tài, nhóm, timeline mốc, tổng quan nộp bài & nhận xét) tách biệt luồng đăng ký, từ đó đi sâu vào từng mốc/phiên bản bài nộp. | Đặt `UC-048` tại **`GET /projects/{projectId}/supervision`** và `UC-035`/`UC-036` tại **`GET`/`POST /projects/{projectId}/submissions/{submissionId}/feedbacks`** (tránh xung đột `GET /projects/{projectId}` với M2 `UI05`/`UI06` và M3 `UC-021`). Nối một chiều `feedback → submission` qua interface `SubmissionFeedbackCounter` + `ObjectProvider`, giữ 100% tương thích ngược với test cũ. |
| **F4** | Phân công hướng dẫn & ghi nhận tác giả gốc khi thay GVHD | **University of Edinburgh (EUCLID — tab "Previous Supervisors")**, **Manchester eProg**, **Open University PGR Manager**, **Victoria University of Wellington** và **KU Leuven** đều yêu cầu: bảo toàn bất biến mọi nhận xét cũ kèm tên tác giả gốc và dấu nhận diện *Former Supervisor*, thu hồi ngay quyền ghi của GVHD cũ, và nêu rõ mốc thời gian bàn giao của phân công hiện tại. *(Đề tài 33 theo §3.14 & `BR24` còn thu hồi cả quyền đọc của GVHD bị thay, chỉ cấp chỉ đọc cho GVHD cuối cùng khi hồ sơ kết thúc).* | Trên `UC-048`, hiển thị phân công hiện hành hoặc phân công cuối cùng hoàn toàn qua `AssignmentQuery` (không đọc chéo bảng `supervisor_assignments` của M2), nêu rõ thời điểm bắt đầu/kết thúc. Trên danh sách phản hồi (`UC-036`), luôn hiển thị tên tác giả gốc từ `feedbacks.lecturer_id → AccountQuery` và **học hỏi bổ sung**: tự động gắn nhãn phụ **`Giảng viên hướng dẫn trước đó`** khi `feedback.lecturerId` khác `lecturerId` của phân công hiện hành/cuối cùng (tính hoàn toàn từ hợp đồng hiện có, không cần sửa `AssignmentQuery`). Nếu đợt tích hợp cần hiện chuỗi nhiều lượt thay GVHD cũ trên `UC-048`, đề xuất phối hợp Vinh mở rộng `AssignmentQuery` sau. |

---

## 2. Hiện trạng hệ thống, điểm nối liên module và giới hạn

| Thành phần | Hiện trạng trong repository | Cách sử dụng / ràng buộc với Sub-module 3 |
| --- | --- | --- |
| **M1 · CSDL (`V011`)** | Bảng `feedbacks` đã có sẵn (`id`, `submission_id`, `lecturer_id`, `content`, `created_at`, `ck_feedbacks_1`: `char_length(content) <= 2000 AND btrim(content) <> ''`, FK `RESTRICT`). Bảng `request_deduplications` đã có UQ `(actor_id, operation, idempotency_key)` và `resource_id bigint` dùng chung theo `operation`. Seed `CPM01` (`10_submissions_and_feedbacks.sql`) đã có sẵn phản hồi mẫu cho bài tiến độ lớp L05/L06. | Không cần migration `V017+`, không sửa `V001`–`V016`. Đọc được mọi phản hồi `CPM01` có sẵn (không phụ thuộc dòng `request_deduplications`). Ghi chú tối ưu sau này có thể bổ sung chỉ mục `(submission_id, created_at, id)` nếu cần. |
| **M1 · `milestone` & `submission`** | Đã hoàn tất `MilestoneQueryService`, `MilestoneSchedulePolicy.classifySubmissionTime`, `JpaMilestoneRepository.lockByClassIdOrderById`, `AssessmentMilestoneReadDao.findGradingLock`, `SubmissionReadDao`, `SubmissionHistoryService`, `SubmissionController` và `UI07` (`/projects/{projectId}/milestones`, `/projects/{projectId}/submissions`). | Tái dùng `MilestoneQuery.getEffectiveSchedule`, `JpaMilestoneRepository.lockByClassIdOrderById`, `AssessmentMilestoneReadDao.findGradingLock` và `SubmissionReadDao`. Bổ sung nối tab `Hồ sơ & nhóm` và bộ đếm/liên kết phản hồi vào `SubmissionController` + `detail.html`/`version-history.html` thông qua `ObjectProvider<SubmissionFeedbackCounter>` để không ảnh hưởng test cũ. |
| **M2 · `registration/contracts`** | Đã công khai `ProjectQuery` (`getProject`, `getProjectHistory`), `GroupQuery` (`getGroup`, `getLockedMembers`, `isOfficialMember`), `AssignmentQuery` (`getCurrentAssignment`, `getFinalAssignment`). Chưa có provider thật. | Chỉ gọi qua interface trong `registration/contracts/query/`. Khi `UC-048` đọc `getLockedMembers`, xử lý an toàn trường hợp nhóm chưa khóa (`lockedAt == null` hoặc `INVALID_STATE`). Khi kiểm thử độc lập M1, dùng fake M2 có khóa thật trong PostgreSQL Testcontainers. |
| **M3 · `academic/contracts`** | Đã công khai `AccountQuery` (`getAccount`, `getAccounts`), `ClassQuery` (`getClassInfo`, `getClassState`), `AuditLogWriter` (`record`). Chưa có UI01 và provider thật. | Chỉ gọi qua interface trong `academic/contracts/`. Dùng `AccountQuery.getAccounts(userIds)` theo tập ID để tránh truy vấn N+1. Kiểm chứng rollback khi `AuditLogWriter.record` thất bại. |
| **Vùng dùng chung & Stub** | `config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`, `public-api.txt`, `DevStubConfiguration` giữ nguyên. | **Tuyệt đối không sửa** vùng dùng chung, hợp đồng công khai hay `DevStubConfiguration`. `FeedbackConfiguration` dùng `DeferredImportSelector` + `@ConditionalOnBean` + `RegisteredViaBeansOnly`, không gắn `@Primary`. |

---

## 3. Thiết kế luồng ghi phản hồi (`UC-035`, `FR10`, `BM10`)

### 3.1. Xác thực quyền và chuẩn hóa dữ liệu đầu vào

1. **Kiểm tra quyền trước lỗi nhập liệu (Controller & Service)**:
   - Xác thực phiên qua `CurrentUser.requireUserId()` và `AccountQuery.getAccount(actorId)`. Từ chối `ACCESS_DENIED` nếu `!account.enabled()` hoặc `account.userType() != UserType.LECTURER`.
   - Kiểm tra `projectId` hợp lệ rồi gọi `FeedbackAccess.requireSupervisorForWrite(projectId)`:
     - Đọc `ProjectQuery.getProject(projectId)`.
     - Đọc `AssignmentQuery.getCurrentAssignment(projectId)`.
     - Chỉ chấp nhận khi tồn tại phân công với `endedAt == null`, `lecturerId.equals(actorId)` và `assignmentId.equals(project.currentAssignmentId())`.
     - Mọi trường hợp khác (Sinh viên, PGV, Giảng viên phụ trách lớp không kiêm GVHD của đồ án, GVHD đã bị thay, GVHD cuối cùng của hồ sơ đã kết thúc) ném `ACCESS_DENIED` (HTTP `403`), **ngay cả khi biểu mẫu có lỗi chuyển kiểu hoặc nội dung rỗng**.
   - Xác minh `submissionId` thuộc đúng `projectId` và cùng `project.classId()` (qua `SubmissionReadDao.version(project.classId(), projectId, submissionId)`). Nếu không khớp → `RESOURCE_NOT_FOUND` (HTTP `404`).
2. **Chuẩn hóa và kiểm tra dữ liệu `BM10` (`FeedbackPolicy`)**:
   - Chuẩn hóa xuống dòng: thay `\r\n` và `\r` thành `\n`.
   - Từ chối `VALIDATION_FAILED` nếu:
     - `content == null`, `content.isBlank()`, hoặc chứa ký tự NUL (`\0`).
     - Số ký tự Unicode code point `content.codePointCount(0, content.length()) > 2000`.
     - `assignmentId == null || assignmentId <= 0`.
     - `requestKey == null || requestKey.isBlank() || requestKey.length() > 100` hoặc chứa ký tự điều khiển / khoảng trắng ở hai đầu.
   - Sinh `requestHash` bằng `FeedbackFingerprint.hash(projectId, submissionId, assignmentId, normalizedContent)` (SHA-256 phân định bằng độ dài, tương tự `SubmissionFingerprint`).

### 3.2. Giao dịch, thứ tự khóa và kiểm tra lại sau khóa (`FeedbackWriter`)

Tách `FeedbackService` (điều phối, chuẩn hóa, xử lý đối chiếu gửi lặp khi va chạm UQ sau rollback) khỏi `FeedbackWriter` (bean `@Transactional` riêng), bảo đảm kết quả đọc lại sau rollback không dùng transaction đã đánh dấu `rollback-only`:

1. **Kiểm tra gửi lặp sơ bộ (sau khi đã kiểm tra quyền đọc/ghi)**:
   - Tra `(actorId, 'FEEDBACK', requestKey)` trong `request_deduplications` kết hợp `feedbacks`.
   - Nếu đã tồn tại bản ghi:
     - Khớp `requestHash` và khớp `feedback.submissionId == submissionId` và tác giả vẫn còn quyền đọc/ghi hợp lệ → trả về `FeedbackReceipt(..., replayed = true)` (không tạo bản ghi trùng).
     - Khác `requestHash` → ném `DUPLICATE_REQUEST_CONFLICT` (HTTP `409`).
2. **Thứ tự lấy khóa trong `@Transactional` của `FeedbackWriter`** *(đồng bộ 100% với `SubmissionWriter`, `MilestoneService` và `CROSS_MODULE_TRANSACTIONS.md` để triệt tiêu deadlock)*:
   1. **M3**: `ClassQuery.getClassState(classId)` — khóa lớp (khi tích hợp provider thật) và kiểm tra `status == ClassStatus.ACTIVE`.
   2. **M2**: đọc lại `ProjectQuery.getProject(projectId)` và `AssignmentQuery.getCurrentAssignment(projectId)` — xác nhận phân công hiện hành vẫn thuộc `actorId` (`endedAt == null && lecturerId == actorId && assignmentId == project.currentAssignmentId()`). Nếu mất quyền → `ACCESS_DENIED`; nếu vẫn là `actorId` nhưng `assignmentId != input.assignmentId()` (từng bị thay rồi gán lại) → `VERSION_CONFLICT`.
   3. **M1 · Mốc nộp**: `JpaMilestoneRepository.lockByClassIdOrderById(classId)` — khóa tập mốc lớp theo ID tăng dần (đồng bộ hoàn toàn với `MilestoneService` và `SubmissionWriter`, ngăn đua với gia hạn mốc và bắt đầu chấm).
   4. **M1 · Khóa gửi lặp**: `FeedbackRepository.lockRequest(actorId, "FEEDBACK", requestKey)` (`pg_advisory_xact_lock(hashtextextended('feedback:' || actor || ':' || key, 0))`). Đọc lại `request_deduplications` ngay sau khóa; nếu đã có bản ghi từ luồng song song → ném `ConcurrentFeedbackRequest` để `FeedbackService` đối chiếu lại ngoài giao dịch.
   5. **M1 · Bài nộp mục tiêu**: `FeedbackRepository.lockSubmission(classId, projectId, submissionId)` (`SELECT s.id, s.milestone_id FROM submissions s JOIN milestones m ON m.id = s.milestone_id WHERE m.class_id = ? AND s.project_id = ? AND s.id = ? FOR UPDATE`). Nếu không thấy → `RESOURCE_NOT_FOUND`.
3. **Kiểm tra lại điều kiện nghiệp vụ sau khi có đủ khóa**:
   - Kiểm tra `ClassStatus == ACTIVE` và `ProjectStatus` thuộc `{IN_PROGRESS, FINAL_SUBMITTED}` (nếu sai → `INVALID_STATE`).
   - Gọi `MilestoneQuery.getEffectiveSchedule(projectId, milestoneId)` (đọc lại lịch mới nhất sau khóa, gồm cả kiểm tra `grade_sheets` khóa chấm):
     - Nếu `schedule.gradingLocked()` → `INVALID_STATE`.
     - Lấy `now = serverTime.now().truncatedTo(ChronoUnit.MICROS)`.
     - Gọi `MilestoneSchedulePolicy.classifySubmissionTime(now, schedule)`:
       - `ON_TIME` hoặc `LATE` (`opensAt <= now <= closesAt`) → **Hợp lệ**.
       - `BEFORE_OPEN` hoặc `CLOSED` → ném `DEADLINE_VIOLATION`.
4. **Ghi nguyên tử trong cùng giao dịch**:
   - Chèn `feedbacks(submission_id, lecturer_id, content, created_at)` với `created_at = now` và lấy `feedbackId`.
   - Chèn `request_deduplications(actor_id, 'FEEDBACK', requestKey, requestHash, feedbackId, now)` bằng `ON CONFLICT DO NOTHING` (nếu không chèn được 1 dòng → ném `ConcurrentFeedbackRequest` để rollback và đối chiếu).
   - Gọi `AuditLogWriter.record(new AuditEvent("FEEDBACK", "FEEDBACK", feedbackId, null, null, null, detailsJson))` với `detailsJson` chứa `projectId`, `milestoneId`, `submissionId`, `assignmentId` (tuyệt đối không đưa nội dung nhạy cảm hay token vào log vận hành). Nếu `AuditLogWriter.record` ném lỗi → Spring rollback toàn bộ cả `feedbacks` và `request_deduplications`.

---

## 4. Thiết kế luồng đọc (`UC-036`, `UC-048`) và giao diện `UI07`

### 4.1. Ma trận kiểm tra quyền theo điểm vào

| Điểm vào | Ai được phép | Ai bị từ chối (`403`) | Dữ liệu bảo vệ / lưu ý đặc biệt |
| --- | --- | --- | --- |
| `GET /projects/{projectId}/supervision` (`UC-048`) | **Chỉ GVHD**: `LECTURER` + `enabled` + (`currentAssignment` khi đồ án đang xử lý, hoặc `finalAssignment` với `endedAt != null` khi `COMPLETED`/`NOT_COMPLETED`). | Sinh viên (kể cả thành viên nhóm), Phòng Giáo vụ, GV phụ trách không kiêm GVHD, GVHD đã bị thay, tài khoản khóa, hồ sơ chưa từng có phân công. | Phân trang lịch sử đăng ký `page >= 0, size = 10` (chỉ nhận tham số `page` nguyên không âm). **Không** hiển thị điểm nháp chi tiết hay dữ liệu bảng điểm của đồ án `NOT_COMPLETED`. |
| `GET /projects/{projectId}/submissions/{submissionId}/feedbacks` (`UC-036`, điểm mở `BM10`) | Thành viên chính thức (`STUDENT` + `enabled` + `isOfficialMember`), hoặc GVHD hiện hành / GVHD cuối cùng (giống `UC-048`). | Sinh viên ngoài nhóm, GVHD đã bị thay (kể cả từng viết phản hồi đó), PGV, GV phụ trách không kiêm GVHD, tài khoản khóa. | `submissionId` thuộc đồ án khác trả `404`. Ẩn hoàn toàn form `BM10`, `assignmentId` và `requestKey` với Sinh viên và với GVHD ở trạng thái chỉ đọc (đã đóng mốc, khóa chấm, hồ sơ kết thúc, lớp `CLOSED`). |
| `POST /projects/{projectId}/submissions/{submissionId}/feedbacks` (`UC-035`, `BM10`) | **Chỉ GVHD hiện hành** (`LECTURER` + `enabled` + `currentAssignment` hiệu lực khớp `project.currentAssignmentId()`). | Mọi vai trò khác kể cả Sinh viên nhóm và GVHD cuối cùng của hồ sơ đã kết thúc. | Kiểm tra quyền **trước** lỗi chuyển kiểu/nhập liệu. Chỉ chấp nhận 4 tham số (`assignmentId`, `requestKey`, `content`, `_csrf`). Thành công redirect `303` kèm `?recorded={feedbackId}` (chỉ hiện thông báo khi `feedbackId` khớp bản ghi thuộc đúng `submissionId` ở lần GET tiếp theo). |

### 4.2. Chi tiết dữ liệu hiển thị trên hai màn hình thuộc `UI07`

#### A. Trang `GET /projects/{projectId}/supervision` (`UC-048` · `templates/assessment/feedback/project-detail.html`)
- **Khung trang**: `layouts/main`, `PageShell` dựng mới theo người dùng hiện tại (`Giảng viên hướng dẫn`), breadcrumb `Hồ sơ hướng dẫn`, thanh `ui/tabs` hai mục:
  - `Hồ sơ & nhóm` → `/projects/{projectId}/supervision` (đang chọn)
  - `Bài nộp & phản hồi` → `/projects/{projectId}/submissions` (hiện khi `SubmissionHistoryService` khả dụng)
- **Banner ngữ cảnh**:
  - Khi `historicalReadOnly == true` (`COMPLETED` hoặc `NOT_COMPLETED`): thông báo thông tin rõ ràng theo §3.14 (*"Hồ sơ đã kết thúc — chế độ chỉ đọc theo quyền Giảng viên hướng dẫn cuối cùng."*).
  - Khi lớp ở trạng thái `CLOSED`: nêu rõ lớp đã kết thúc, chỉ tra cứu lịch sử.
- **Cột chính (`2fr`)**:
  1. **Thông tin đề tài & hồ sơ hiện hành**: trích từ bản gửi đăng ký mới nhất trong `ProjectQuery.getProjectHistory` (tên đề tài, mô tả, mục tiêu, phạm vi — giữ xuống dòng, escape `th:text`; nếu chưa có bản gửi nào thì hiện `ui/empty-state` an toàn).
  2. **Thành viên nhóm đã khóa**: bảng `ui/table` từ `GroupQuery.getLockedMembers(projectId)` gồm mã Sinh viên, họ tên, vai trò (`Trưởng nhóm` khi `studentId.equals(group.leaderId())`, ngược lại `Thành viên`) và tình trạng học vụ (`Đang tham gia` / `Không còn trong diện thực hiện` khi `!inScope` theo §3.17).
  3. **Tóm tắt tiến độ bài nộp & phản hồi theo mốc**: liệt kê các mốc nộp của lớp kèm loại mốc (`Tiến độ` / `Cuối kỳ`), hạn đúng hạn, giờ đóng hiệu lực, tình trạng cửa sổ hiện tại, phiên bản mới nhất (`Chưa nộp` hoặc `vN · Đúng hạn/Trễ`), tổng số phản hồi của mốc và liên kết đi thẳng sang Bài nộp hoặc Phản hồi của bản mới nhất.
  4. **Lịch sử đăng ký và xét duyệt** (`fragments/registration-history.html`): danh sách các lần gửi từ `ProjectQuery.getProjectHistory(projectId, pageRequest)` gồm số lần gửi (`Lần gửi #N`), thời điểm gửi, tên đề tài snapshot, các quyết định xét duyệt kèm trạng thái/lý do/thời điểm thông báo/hạn gửi lại nếu có, cùng `ui/pagination` dùng `PageLinks.of`.
- **Cột phụ (`1fr`)**:
  1. **Thẻ thông tin đồ án** (`ui/detail-list`): mã lớp, trạng thái lớp, tên nhóm, trạng thái hồ sơ (`StatusBadge.project`), thời điểm khóa nhóm (`group.lockedAt()`).
  2. **Thẻ phân công hướng dẫn**: tên GVHD, trạng thái phân công (`Còn hiệu lực` / `Đã kết thúc`), thời điểm bắt đầu, thời điểm kết thúc (nếu có).
  3. **Thẻ tình trạng khóa chấm**: chỉ hiển thị khi có căn cứ khóa (`AssessmentMilestoneReadDao.findGradingLock`) hoặc trạng thái chấm theo quyền; nêu rõ phiên bản cuối kỳ đã khóa và thời điểm bắt đầu chấm (không hiển thị điểm nháp; ẩn hoàn toàn thẻ bảng điểm khi `NOT_COMPLETED`).
  4. **Thẻ lịch sử gia hạn áp dụng**: tái sử dụng cùng quy tắc lọc trước thời điểm khóa chấm như `SubmissionHistoryService`.

#### B. Trang `GET /projects/{projectId}/submissions/{submissionId}/feedbacks` (`UC-035` & `UC-036` · `templates/assessment/feedback/version-feedbacks.html`)
- **Điều hướng**: nút/breadcrumb quay lại `Bài nộp` (`/projects/{projectId}/submissions`) và với GVHD có thêm tab `Hồ sơ & nhóm` (`/projects/{projectId}/supervision`).
- **Thẻ tóm tắt phiên bản đã chọn**: tên mốc, loại mốc, phiên bản `vN`, người nộp, thời điểm nộp (UTC+7), phân loại (`Đúng hạn` / `Nộp trễ`), lịch áp dụng lúc nộp, mô tả, đường dẫn kho mã nguồn dạng văn bản, liên kết tải tệp `/projects/{projectId}/submissions/{submissionId}/download`, và **bộ chuyển nhanh giữa các phiên bản trong cùng mốc** (`v1`, `v2`, ...) để đối chiếu phản hồi giữa các lần nộp.
- **Banner thông tin khi đang xem bản cũ**: nếu mốc đó đã có phiên bản mới hơn (`latestVersion > currentVersion`), hiển thị thông báo thông tin (không chặn ghi nếu mốc còn mở) kèm liên kết sang phiên bản mới nhất (`vN`) để tránh nhầm ngữ cảnh.
- **Khu vực danh sách phản hồi** (`fragments/feedback-list.html`):
  - Thông báo thành công (`alert success`, `role="status"`) khi có `?recorded={feedbackId}` khớp một phản hồi thuộc đúng `submissionId`.
  - Danh sách phản hồi sắp xếp `created_at ASC, id ASC`, mỗi mục hiển thị: tên Giảng viên nhận xét gốc (kèm nhãn phụ **`Giảng viên hướng dẫn trước đó`** nếu `lecturerId` khác `lecturerId` của phân công hiện hành/cuối cùng), thời điểm giờ Việt Nam, nội dung (`whitespace-pre-wrap break-words`, `th:text`).
  - Khi chưa có phản hồi: `ui/empty-state` (*"Chưa có phản hồi"*).
- **Khu vực ghi phản hồi `BM10`** (`fragments/feedback-form.html`):
  - Chỉ xuất hiện trong DOM khi `page.canAddFeedback() == true` (GVHD có phân công hiệu lực + lớp `ACTIVE` + hồ sơ `IN_PROGRESS`/`FINAL_SUBMITTED` + chưa khóa chấm + mốc đang trong thời gian nhận bài).
  - Gồm `error-summary` (khi có lỗi), trường ẩn `assignmentId` & `requestKey`, `form/textarea` cho `content` (bắt buộc, tối đa 2.000 ký tự, bộ đếm ký tự trực tiếp bằng `feedback-form.js`), `form/form-actions` với nút gửi `Gửi phản hồi`.
  - Khi người xem là GVHD nhưng `canAddFeedback == false`: hiển thị `ui/alert` giải thích rõ trạng thái chỉ đọc (chưa mở mốc / mốc đã đóng nhận bài / đã khóa chấm / hồ sơ đã kết thúc / lớp đã kết thúc).
  - Khi người xem là Sinh viên: chỉ hiển thị thông tin phiên bản và danh sách phản hồi, không hiện bất kỳ phần tử biểu mẫu hay thông báo ghi nào của GVHD.

#### C. Liên kết hai chiều trên `GET /projects/{projectId}/submissions` (cập nhật tối thiểu trong M1)
- Trong `SubmissionController`: nhận thêm `ObjectProvider<SubmissionFeedbackCounter>` (tùy chọn).
- Nếu bean sẵn có:
  - Truy vấn 1 lần `countBySubmissionIds(allSubmissionIds)` (1 câu `GROUP BY`, không N+1).
  - Trên `version-history.html`, bổ sung cột/liên kết tới `/projects/{projectId}/submissions/{submissionId}/feedbacks` hiển thị `Phản hồi (N)` (với GVHD) hoặc `Xem phản hồi (N)` (với Sinh viên).
  - Trên `detail.html` và `PageShell`, khi người xem là GVHD (`!page.student`), thêm liên kết/tab `Hồ sơ & nhóm` → `/projects/{projectId}/supervision`.
- Khi `SubmissionFeedbackCounter` vắng mặt (trong các test cô lập cũ của `submission`), hành vi giữ nguyên 100% như trước.

---

## 5. Bản đồ tệp dự kiến

Toàn bộ tệp đặt đúng vị trí trong [ARCHITECTURE_MAP.md](../../../architecture/ARCHITECTURE_MAP.md). Không chạm ngoài phạm vi M1.

| Giai đoạn | Tệp tạo mới / sửa đổi | Trách nhiệm |
| --- | --- | --- |
| **T1** | `assessment/feedback/domain/FeedbackPolicy.java`<br>`assessment/feedback/application/FeedbackAccess.java`<br>`assessment/feedback/application/FeedbackFingerprint.java`<br>`assessment/feedback/application/dto/{FeedbackInput,FeedbackItem,FeedbackReceipt}.java` | Quy tắc thời gian/trạng thái/nội dung BM10 (2.000 code points, chuẩn hóa xuống dòng, cấm NUL), kiểm tra quyền riêng cho `UC-035`, `UC-036`, `UC-048` và sinh dấu chống gửi lặp SHA-256. |
| **T2** | `assessment/feedback/infrastructure/persistence/FeedbackRepository.java`<br>`assessment/feedback/application/FeedbackWriter.java`<br>`assessment/feedback/application/FeedbackService.java`<br>`assessment/feedback/infrastructure/FeedbackConfiguration.java` | Lưu và truy vấn `feedbacks` + `request_deduplications` (`FEEDBACK`), khóa hàng `submissions` & advisory lock, giao dịch ghi + audit log, đăng ký bean có điều kiện không `@Primary`. |
| **T3** | *(Củng cố nhánh cạnh tranh/idempotency trong `FeedbackService`, `FeedbackWriter`, `FeedbackRepository`)* | Xử lý va chạm UQ sau rollback, đối chiếu nội dung khi gửi lặp, cạnh tranh thay GVHD / bắt đầu chấm / gia hạn mốc. |
| **T4** | `assessment/submission/application/SubmissionFeedbackCounter.java` *(mới)*<br>`assessment/feedback/application/FeedbackQueryService.java`<br>`assessment/feedback/application/SupervisedProjectQueryService.java`<br>`assessment/feedback/application/dto/{SubmissionFeedbackView,SupervisedProjectView}.java` | Đọc lịch sử phản hồi theo phiên bản (`UC-036`), đếm gộp số phản hồi cho trang `submission`, dựng đầy đủ mô hình chi tiết hồ sơ hướng dẫn (`UC-048`) hoàn toàn qua hợp đồng M2/M3 và bảng nội bộ M1. |
| **T5** | `assessment/feedback/presentation/{FeedbackController,SupervisedProjectController}.java`<br>`assessment/feedback/presentation/form/FeedbackForm.java`<br>`assessment/feedback/presentation/viewmodel/{FeedbackPage,SupervisedProjectPage}.java`<br>`templates/assessment/feedback/{project-detail,version-feedbacks}.html`<br>`templates/assessment/feedback/fragments/{feedback-list,feedback-form,registration-history}.html`<br>`static/js/assessment/feedback-form.js`<br>*Sửa nhẹ M1*: `SubmissionController.java`, `SubmissionPage.java`, `templates/assessment/submission/{detail,fragments/version-history}.html` | Điểm vào Spring MVC, bảo vệ CSRF & kiểm tra quyền trước lỗi nhập liệu, giao diện UI07 tiếng Việt bám Base UI 1.0, JS đếm ký tự/chặn double-submit, nối liên kết 2 chiều với trang Bài nộp. |
| **T6** | `src/test/java/vn/edu/ptit/courseproject/assessment/feedback/`<br>`support/FeedbackTestSupport.java`<br>`domain/FeedbackPolicyTest.java`<br>`application/{FeedbackAccessTest,FeedbackServiceIntegrationTest,FeedbackConcurrencyIntegrationTest,SupervisedProjectQueryIntegrationTest}.java`<br>`presentation/FeedbackWebMvcTest.java` | Bộ test đơn vị, tích hợp PostgreSQL 18.7 thật, cạnh tranh đa luồng, MockMvc/Security/XSS/CSRF, kiểm tra dữ liệu `CPM01` và hồi quy toàn bộ M1 + `ContractSurfaceTest` + `ProviderSelectionTest`. |

---

## 6. Trình tự thực hiện sau khi phê duyệt

Áp dụng quy trình kiểm thử dẫn dắt (viết test định nghĩa hành vi trước → chạy xác nhận lỗi → cài đặt tối thiểu đạt chuẩn → chạy lại kiểm chứng):

### T1 · Miền nghiệp vụ, chính sách và kiểm soát quyền (`FeedbackPolicy`, `FeedbackAccess`, `FeedbackFingerprint`)
1. Viết `FeedbackPolicyTest` và `FeedbackAccessTest` phủ toàn bộ ma trận quyền (`K1`) và biên thời gian/nội dung (`K2`, `K3`).
2. Cài đặt `FeedbackPolicy`, `FeedbackAccess`, `FeedbackFingerprint` và các DTO `FeedbackInput`, `FeedbackItem`, `FeedbackReceipt`.
3. Chạy nhóm kiểm thử A xác nhận 100% đạt.

### T2 · Lưu trữ, giao dịch ghi và nhật ký (`FeedbackRepository`, `FeedbackWriter`, `FeedbackService`, `FeedbackConfiguration`)
1. Dựng `FeedbackTestSupport` tái sử dụng `PostgresTestContainer.create()`, fake M2/M3 có khóa thực trong PostgreSQL, hỗ trợ cấu hình lỗi `AuditLogWriter`, thay GVHD, khóa chấm, gia hạn mốc và dữ liệu lịch sử đăng ký/thành viên khóa.
2. Viết `FeedbackServiceIntegrationTest` kiểm tra ghi phản hồi hợp lệ (`PROGRESS` & `FINAL`, v1 & v2, nhiều phản hồi trên cùng 1 bản, sau gia hạn), từ chối quá giờ đóng / mốc khác đóng / khóa chấm / trạng thái sai, kiểm tra `audit_logs` và rollback toàn bộ khi `AuditLogWriter` lỗi.
3. Cài đặt `FeedbackRepository`, `FeedbackWriter`, `FeedbackService` và `FeedbackConfiguration`.
4. Chạy nhóm kiểm thử B xác nhận dữ liệu thực tế trong PostgreSQL sau commit và sau rollback.

### T3 · Gửi lặp (`FEEDBACK`) và xử lý cạnh tranh đa luồng
1. Viết `FeedbackConcurrencyIntegrationTest` với 2 luồng/giao dịch độc lập (dùng chốt `CountDownLatch`) thử các kịch bản:
   - Gửi lặp tuần tự và đồng thời cùng `requestKey` + cùng nội dung → chỉ đúng 1 bản ghi trong `feedbacks`, trả cùng `feedbackId`.
   - Gửi lặp cùng `requestKey` + khác nội dung → `DUPLICATE_REQUEST_CONFLICT`, giữ nguyên bản cũ.
   - Cạnh tranh thay GVHD thông thường (chuyển phân công) vs GVHD cũ ghi phản hồi.
   - Cạnh tranh khóa chấm (`grade_sheets` + `GRADING`) vs GVHD ghi phản hồi.
   - Cạnh tranh gia hạn mốc (`UC-064`) sát giờ đóng vs GVHD ghi phản hồi.
2. Hoàn thiện xử lý va chạm khóa/UQ trong `FeedbackService` và `FeedbackWriter`.
3. Chạy nhóm kiểm thử C, kiểm tra số dòng `feedbacks`, `request_deduplications`, `audit_logs` sau từng kịch bản.

### T4 · Dịch vụ đọc phản hồi (`UC-036`), chi tiết đồ án hướng dẫn (`UC-048`) và đếm gộp
1. Viết `SupervisedProjectQueryIntegrationTest` và mở rộng `FeedbackServiceIntegrationTest` kiểm tra:
   - Đọc phản hồi theo thứ tự thời gian, giữ tên tác giả gốc sau khi thay GVHD, đọc dữ liệu seed `CPM01`.
   - Đọc chi tiết `UC-048` cho GVHD hiện hành và GVHD cuối cùng (`COMPLETED` và `NOT_COMPLETED`), phân trang lịch sử đăng ký, đánh dấu Trưởng nhóm & `!inScope`, trạng thái khóa chấm không lộ điểm nháp, chặn sai quyền.
   - Đếm gộp phản hồi theo tập `submissionIds` bằng 1 truy vấn duy nhất (kiểm tra cả bài có 0, 1 và nhiều phản hồi).
2. Cài đặt `SubmissionFeedbackCounter`, `FeedbackQueryService`, `SupervisedProjectQueryService` và các DTO view.
3. Chạy nhóm kiểm thử D.

### T5 · Controller, giao diện `UI07`, JavaScript và nối trang Bài nộp
1. Viết `FeedbackWebMvcTest` kiểm tra chuỗi Spring Security + CSRF + MVC + Thymeleaf cho cả 3 endpoint (`/supervision`, `GET/POST /submissions/{submissionId}/feedbacks`) và kiểm tra hồi quy liên kết trên `SubmissionWebMvcTest`.
2. Cài đặt `FeedbackController`, `SupervisedProjectController`, `FeedbackForm`, view models, 5 template Thymeleaf trong `templates/assessment/feedback/`, `feedback-form.js` và cập nhật tối thiểu `SubmissionController` / `detail.html` / `version-history.html`.
3. Biên dịch CSS (`npm run build:css`), kiểm tra cú pháp JS (`node --check src/main/resources/static/js/assessment/feedback-form.js`) và chạy nhóm kiểm thử E.

### T6 · Kiểm chứng hồi quy toàn M1, hợp đồng và cập nhật nhật ký
1. Chạy nhóm kiểm thử F gồm toàn bộ test của `milestone`, `submission`, `feedback`, `ContractSurfaceTest` (`jdeps` + `public-api.txt`), `ProviderSelectionTest`, `AssessmentConsumerTest`, `DatabaseStartupTest`, `ConsumerSeedParityTest` và `WebSecurityTest`.
2. Đối chiếu từng mục `3.1`–`3.6` trong `REQUIREMENTS.md` và ghi kết quả kiểm thử thực tế, phạm vi độc lập M1 và các điểm còn chờ tích hợp M2/M3 vào nối tiếp [MODULE1.md](../MODULE1.md).

---

## 7. Ma trận kiểm chứng (`K1`–`K8`)

| Ca | Truy vết yêu cầu & AT | Tình huống và kết quả cần chứng minh |
| --- | --- | --- |
| **K1 · Phân quyền & quyền lịch sử** | `3.1.1–3.1.4`, `UC-035/036/048`, `BR24`, `AT13`, `AT17`, `AT21.1` | Kiểm tra đầy đủ từng tác nhân: GVHD hiện hành (đọc `UC-048`, đọc/ghi `UC-035/036`), GVHD cuối cùng của hồ sơ `COMPLETED` và `NOT_COMPLETED` (đọc `UC-048` & `UC-036`, bị chặn `403` khi ghi `UC-035`), GVHD đã bị thay (chặn `403` cả đọc và ghi kể cả trên phản hồi của chính mình), Sinh viên nhóm (đọc `UC-036`, chặn `403` ở `UC-048` và ghi `UC-035`), Sinh viên ngoài nhóm (`403`), Phòng Giáo vụ (`403`), GV phụ trách không kiêm GVHD (`403`), GV kiêm nhiệm bị mất quyền phụ trách nhưng còn phân công hướng dẫn (vẫn đọc/ghi bình thường), GV bị mất phân công hướng dẫn nhưng còn phụ trách (`403`), tài khoản bị khóa (`403`), khách chưa đăng nhập (`403`). Đổi `submissionId` sang đồ án khác trả `404`. |
| **K2 · Biên thời gian & trạng thái ghi** | `3.2.1–3.2.4`, `UC-035`, `BR11`, `BR19`, `AT12.4`, `AT21` | Thử tại `opensAt - 1 µs` (`DEADLINE_VIOLATION`), `opensAt` (nhận), `dueAt` (nhận), `dueAt + 1 µs` trong cửa sổ trễ (nhận), `closesAt` (nhận), `closesAt + 1 µs` (`DEADLINE_VIOLATION`). Mốc không nhận trễ (`dueAt == closesAt`): đúng `closesAt` nhận, `+1 µs` từ chối. Mốc được gia hạn riêng/chung: cho ghi theo giờ đóng mới. Mốc tiến độ đã đóng nhưng mốc cuối kỳ còn mở: chặn phản hồi bài tiến độ, cho phản hồi bài cuối kỳ. Hồ sơ `FINAL_SUBMITTED` còn trong cửa sổ nhận bài: vẫn cho phản hồi. Phản hồi nhiều lần trên cùng bản `v1` kể cả khi đã có `v2`. Chặn `INVALID_STATE` khi `GRADING` (kể cả sau trả bảng điểm), `GRADED`, `gradingLocked = true` hoặc lớp `PREPARING`/`CLOSED`. |
| **K3 · Dữ liệu biểu mẫu `BM10`** | `3.2.5`, `3.6.1`, `BM10`, `NFR01` | Nội dung null, rỗng, chỉ dấu cách/tab/xuống dòng, chứa ký tự NUL `\0` → `VALIDATION_FAILED`. Nội dung dài 1, 1.999, 2.000 code points (gồm tiếng Việt có dấu và ký tự ngoài BMP như emoji) và CRLF sau chuẩn hóa `<= 2.000` → nhận và lưu chính xác. Dài 2.001 code points → `VALIDATION_FAILED`. Thiếu/sai `assignmentId` hoặc `requestKey` → `VALIDATION_FAILED`. Tham số lạ hoặc giả `lecturerId` → bị từ chối. Nếu thiếu quyền mà gửi kèm dữ liệu sai → luôn trả `403`, không trả `400`. |
| **K4 · Chống gửi lặp, đồng thời & rollback** | `3.3.1–3.3.3`, `BR20`, `NFR03`, `NFR08` | Gửi lặp cùng `requestKey` + cùng nội dung (tuần tự và 2 luồng đồng thời) → đúng 1 dòng `feedbacks`, 1 dòng `request_deduplications`, 1 dòng `audit_logs`, trả đúng `feedbackId` cũ. Cùng `requestKey` + khác nội dung → `DUPLICATE_REQUEST_CONFLICT`. `assignmentId` cũ sau khi bị thay rồi phân công lại → `VERSION_CONFLICT`. Mất quyền trước khi retry → `ACCESS_DENIED`. Cạnh tranh thay GVHD, khóa chấm và gia hạn mốc sát giờ đóng → kết quả nhất quán theo thứ tự thắng khóa. Gây lỗi `AuditLogWriter` → rollback sạch cả `feedbacks` và `request_deduplications`. |
| **K5 · Đọc phản hồi & tương thích `CPM01`** | `3.4.1–3.4.3`, `UC-036`, `BR13`, `AT21` | Hiển thị danh sách phản hồi theo `created_at ASC, id ASC`. Sau khi thay GVHD thông thường, cả Sinh viên lẫn GVHD mới đều thấy phản hồi cũ gắn đúng tên GVHD cũ kèm nhãn phụ `Giảng viên hướng dẫn trước đó` (phản hồi của GVHD hiện tại không gắn nhãn này). Khi đang mở `v1` và đã có `v2`, trả đúng thông tin phiên bản mới hơn và danh sách chuyển phiên bản cùng mốc. Đọc đầy đủ phản hồi mẫu trong bộ `CPM01` (lớp L05 và L06). Kiểm tra đếm gộp `SubmissionFeedbackCounter` chỉ chạy 1 câu SQL cho nhiều phiên bản. |
| **K6 · Chi tiết hồ sơ hướng dẫn (`UC-048`)** | `3.5.1–3.5.3`, `UC-048`, `BR09`, `BR24`, `AT13`, `AT21` | Hiển thị đầy đủ lớp, nhóm, thành viên khóa (đánh dấu đúng Trưởng nhóm và trạng thái `!inScope`), phân công hiện hành hoặc phân công cuối cùng, đề tài mới nhất, lịch sử đăng ký/xét duyệt phân trang trang 0/1/biên cuối, tóm tắt mốc/bài nộp/số phản hồi, lịch sử gia hạn trước thời điểm khóa chấm và trạng thái khóa chấm. Xác nhận **không** có điểm nháp hay thông tin bảng điểm của hồ sơ `NOT_COMPLETED` trong HTML. Hồ sơ kết thúc hiển thị banner chỉ đọc rõ ràng. |
| **K7 · MVC, CSRF, XSS & trải nghiệm `UI07`** | `3.6.1`, `NFR01`, `NFR05`, `UI07` | Kiểm tra CSRF thiếu/sai bị chặn `403`, CSRF đúng chấp nhận và redirect `303`. Nội dung phản hồi và tên/mô tả/mục tiêu/phạm vi đề tài chứa `<script>` được escape hoàn toàn (`th:text`). Lỗi trường `400` giữ lại `content` đã gõ và hiển thị `error-summary` + `field-error` trỏ đúng `#content`. Mất quyền giữa chừng xóa sạch dữ liệu cũ khỏi phản hồi. Ẩn hoàn toàn form `BM10`, `assignmentId` và `requestKey` trên HTML của Sinh viên và GVHD ở trạng thái chỉ đọc. Kiểm tra hiển thị giờ Việt Nam (UTC+7), trạng thái rỗng, liên kết 2 chiều giữa `/supervision`, `/submissions` và `/feedbacks`. |
| **K8 · Ranh giới kiến trúc & hồi quy M1** | `3.6.2`, `AGENTS.md` | `ContractSurfaceTest` (`jdeps` + `public-api.txt`) đạt 100%, `ProviderSelectionTest` đạt 100%, toàn bộ test cũ của `milestone` và `submission` tiếp tục đạt 100% không suy giảm, `npm run build:css` và `node --check` thành công. |

---

## 8. Lệnh kiểm chứng dự kiến và tiêu chí bàn giao

Áp dụng sau khi kế hoạch được duyệt. Trước khi chạy Testcontainers, xác nhận Docker Desktop chạy Linux containers / WSL 2 (`docker version`).

| Nhóm | Lệnh chạy từ gốc repository |
| --- | --- |
| **A** (Domain & Access) | `.\mvnw.cmd -B -ntp "-Dtest=FeedbackPolicyTest,FeedbackAccessTest" test` |
| **B** (Service & PostgreSQL) | `.\mvnw.cmd -B -ntp "-Dtest=FeedbackServiceIntegrationTest" test` |
| **C** (Concurrency & Idempotency) | `.\mvnw.cmd -B -ntp "-Dtest=FeedbackConcurrencyIntegrationTest" test` |
| **D** (UC-048 & Queries) | `.\mvnw.cmd -B -ntp "-Dtest=SupervisedProjectQueryIntegrationTest,FeedbackServiceIntegrationTest" test` |
| **E** (CSS, JS & WebMvc) | `npm run build:css`; `node --check src/main/resources/static/js/assessment/feedback-form.js`; `.\mvnw.cmd -B -ntp "-Dtest=FeedbackWebMvcTest,SubmissionWebMvcTest,WebSecurityTest" test` |
| **F** (Hồi quy M1 & Hợp đồng) | `.\mvnw.cmd -B -ntp "-Dtest=MilestoneSchedulePolicyTest,MilestoneQueryIntegrationTest,MilestoneServiceIntegrationTest,MilestoneWebMvcTest,SubmissionAccessTest,SubmissionPolicyTest,SubmissionServiceIntegrationTest,SubmissionQueryIntegrationTest,SubmissionWebMvcTest,FeedbackPolicyTest,FeedbackAccessTest,FeedbackServiceIntegrationTest,FeedbackConcurrencyIntegrationTest,SupervisedProjectQueryIntegrationTest,FeedbackWebMvcTest,ContractSurfaceTest,ProviderSelectionTest,AssessmentConsumerTest,DatabaseStartupTest" test` |

**Tiêu chí hoàn tất độc lập M1**:
- Toàn bộ 6 nhóm A–F build sạch, 0 lỗi, 0 bỏ qua.
- Không sửa vùng dùng chung, không thay đổi `contracts/`/`public-api.txt`, không sửa `V001`–`V016`, không dùng `@Primary`.
- Ghi đầy đủ nhật ký kiểm chứng và các điểm còn chờ tích hợp M2/M3 (xác minh khóa thật từ provider M2/M3, luồng mở `UC-048` từ `UI02` / `UC-045` của M3, kiểm thử trình duyệt thực sau khi có `UI01`, và đề xuất mở rộng `AssignmentQuery` nếu cần hiển thị chuỗi nhiều lượt thay GVHD cũ) vào [MODULE1.md](../MODULE1.md).

**Mốc dừng** — Phương án **1.1 (`F1`–`F4`)** đã hoàn tất đối chiếu thực tế hệ thống đại học và sẵn sàng triển khai từ `T1` đến `T6` ngay khi bạn xác nhận bắt đầu.
