# Kế hoạch khắc phục M1 · Hướng dẫn và phản hồi (`feedback`)

**Bản 1.0 · 29/12/2026 · Trần Huy · Đề xuất để rà soát, chưa triển khai**

**Mục tiêu** — Khắc phục trọn vẹn 5 vấn đề kỹ thuật/giao diện phát hiện qua rà soát mã nguồn Sub-module 3 (`assessment/feedback`) và lấp đủ 3 khoảng trống kiểm thử so với ma trận `K1`–`K8` của [kế hoạch triển khai v1.1](2026-12-29-submodule-3-feedback.md), bảo đảm sẵn sàng chốt sạch Sub-module 3 độc lập M1 trước khi chuyển sang Sub-module 4 (`grading`).

**Phạm vi** — Chỉnh sửa nội bộ `assessment/feedback` (Java, Thymeleaf, JS) và bổ sung kiểm thử trong `src/test/java/vn/edu/ptit/courseproject/assessment/feedback/` trên Java 17, Spring Boot 4.2.0, Thymeleaf, Tailwind 4.3.5 và PostgreSQL 18.7. Các ô dưới đây theo dõi công việc kỹ thuật riêng của bản kế hoạch khắc phục này.

**Mốc đối chiếu** — Nhánh `main` sau đợt triển khai Sub-module 3 ngày 29/12/2026 (đường cơ sở 100/100 ca qua 22 lớp test). Giữ nguyên [kế hoạch triển khai v1.1](2026-12-29-submodule-3-feedback.md), các checkbox trong [REQUIREMENTS.md](../REQUIREMENTS.md) và lịch sử cũ trong [MODULE1.md](../MODULE1.md).

---

## 1. Căn cứ và giới hạn trách nhiệm

- [Phân công 5.0](../../../../REQUIREMENTS.md), [ranh giới 1.1](../../../architecture/MODULE_BOUNDARIES.md), [cấu trúc](../../../architecture/ARCHITECTURE_MAP.md), [AGENTS.md](../../../../AGENTS.md).
- RULE_ver12 §§3.2–3.3, 3.9–3.10, 3.14, 3.18, 10.2, 14.3, 15, 16.8. Đối chiếu [UC-035, UC-036, UC-048](../../../business/modules/assessment.md), [FR10, FR12, BM10](../../../business/03-FUNCTIONAL_REQUIREMENTS.md), [Base UI](../../../../design-system/MASTER.md), [UI07](../../../guides/FRONTEND_GUIDE.md), [UI Components](../../../guides/UI_COMPONENTS.md) và [ma trận nghiệm thu AT13/AT17/AT21](../../../testing/ACCEPTANCE_MATRIX.md).
- Giữ nguyên chữ ký hợp đồng công khai (`contracts/`, `public-api.txt`), migration `V001`–`V016`, vùng dùng chung (`config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`), `DevStubConfiguration` và toàn bộ mã của M2/M3. Không dùng `@Primary`.

---

## 2. Tám điểm phải khắc phục và chứng minh

| STT | Phát hiện qua rà soát mã nguồn & độ phủ kiểm thử | Rủi ro / Hậu quả cần xử lý | Công việc |
| --- | --- | --- | --- |
| 1 | `FeedbackWriter.write` kiểm tra `assignmentId` trước khi khóa và tra `request_deduplications`. | Lệch thứ tự đối chiếu chống gửi lặp so với `FeedbackService.addFeedback` (§16.8) trong kịch bản cạnh tranh thay GVHD rồi gán lại cùng người. | 1 |
| 2 | `FeedbackController.submit` chỉ sinh `requestKey` mới khi `null`/`blank`, giữ nguyên chuỗi `requestKey` hỏng (dài > 100 hoặc chứa ký tự điều khiển) vào form ẩn sau `400`. | Người dùng không thể tự sửa nội dung rồi gửi lại sau lỗi `requestKey` ẩn hỏng, bị lặp lỗi `400` mãi mãi. | 2 |
| 3 | `FeedbackController` & `version-feedbacks.html` đã tính `submissionAvailable` nhưng chưa dùng để ẩn liên kết `/submissions`, `/download` và tab liên quan khi `SubmissionHistoryService` vắng mặt. | Thiếu nhất quán với `SupervisedProjectController` và nguy cơ hiện liên kết dẫn tới điểm vào chưa khả dụng. | 2 |
| 4 | `version-feedbacks.html` in trùng 2 alert cùng nội dung *"Hồ sơ đã kết thúc — chế độ chỉ đọc theo quyền Giảng viên hướng dẫn cuối cùng."* (dòng 10 và dòng 63); `project-detail.html` lặp trạng thái hồ sơ 2 lần liền nhau ở thẻ *Thông tin đồ án* và gán link tổng phản hồi **toàn mốc** trực tiếp vào bản **mới nhất** gây nhầm khi bản cũ có phản hồi còn bản mới có 0. | Trải nghiệm `UI07` rối/trùng thông báo và dễ gây hiểu nhầm số phản hồi giữa toàn mốc với bản mới nhất. | 3 |
| 5 | `feedback-form.js` bật class `.text-danger` (không có trong `src/main/frontend/css/`, hệ thống dùng `.error`) và chưa xử lý sự kiện `pageshow` (`bfcache`). | Bộ đếm vượt 2.000 ký tự không đổi màu đỏ cảnh báo; quay lại bằng nút Back trên trình duyệt có thể kẹt nút gửi ở trạng thái vô hiệu hóa. | 3 |
| 6 | `FeedbackWebMvcTest` thiếu ca POST trả HTTP `409` (`VERSION_CONFLICT`, `DUPLICATE_REQUEST_CONFLICT`, `DEADLINE_VIOLATION`), thiếu ca từ chối tham số thừa (`lecturerId=...` → `400`), thiếu ca `requestKey` hỏng tự cấp mới và thiếu kiểm thử phân trang `?page=1` trên `UC-048`. | Chưa chứng minh đủ mọi nhánh lỗi HTTP và bảo vệ biểu mẫu `K3`/`K7`. | 4 |
| 7 | `FeedbackConcurrencyIntegrationTest` mới chạy 2 luồng song song thật cho gửi lặp; nhánh cạnh tranh với thay GVHD, gia hạn mốc và khóa chấm hiện mới chạy tuần tự. | Chưa chứng minh hành vi tuần tự hóa khóa thật trên PostgreSQL 18.7 giữa 2 giao dịch cạnh tranh (`K4`). | 4 |
| 8 | Chưa có ca kiểm thử đọc trực tiếp phản hồi mẫu từ bộ seed `CPM01` (lớp L05/L06 thật) và chưa chạy cùng đợt 3 lớp test `submission` còn lại (`SubmissionReplayIntegrationTest`, `SubmissionRaceIntegrationTest`, `SubmissionFailureIntegrationTest`). | Thiếu bằng chứng trực tiếp cho nhánh `CPM01` của `K5` và hồi quy trọn vẹn `submission`. | 5 |

---

## 3. Công việc theo thứ tự

Đường dẫn Java tính từ `src/main/java/vn/edu/ptit/courseproject/assessment/feedback/`. Đường dẫn test tính từ `src/test/java/vn/edu/ptit/courseproject/assessment/feedback/`. Template tính từ `src/main/resources/templates/assessment/feedback/`.

### 1. Đồng bộ thứ tự đối chiếu chống gửi lặp trong `FeedbackWriter`

**Tệp** — `application/FeedbackWriter.java`, `application/FeedbackConcurrencyIntegrationTest.java`.

- [ ] Trong `FeedbackWriter.write`, sau khi khóa lớp (`getClassState`), xác minh quyền hiện hành (`requireSupervisorForWrite`) và khóa tập mốc (`lockByClassIdOrderById`), thực hiện `repository.lockRequest(actorId, input.requestKey())` và kiểm tra `repository.findRecordedRequest(actorId, input.requestKey()).isPresent()` **trước** khi kiểm tra `!ctx.assignment().assignmentId().equals(input.assignmentId())`.
- [ ] Giữ nguyên thứ tự lấy khóa (`lớp → hồ sơ/phân công → mốc ID tăng dần → advisory lock dedup → hàng submissions FOR UPDATE`) để tuyệt đối không phát sinh deadlock với `MilestoneService` và `SubmissionWriter`.
- [ ] Xác minh kịch bản GVHD bị thay rồi phân công lại gửi lặp đúng yêu cầu cũ vẫn trả bản ghi cũ (nếu còn quyền), còn gửi `requestKey` mới với `assignmentId` cũ vẫn trả `VERSION_CONFLICT`.

### 2. Sửa hồi phục `requestKey` hỏng và nhất quán `submissionAvailable` trong `FeedbackController`

**Tệp** — `presentation/FeedbackController.java`, `templates/assessment/feedback/version-feedbacks.html`.

- [ ] Khi bắt `VALIDATION_FAILED` trong `FeedbackController.submit`: kiểm tra tính hợp lệ của `form.getRequestKey()` bằng `FeedbackPolicy.validateRequestKey(...)` (hoặc hàm helper `isValidRequestKey`); nếu `requestKey` bị thiếu, rỗng, dài > 100 hoặc chứa ký tự điều khiển thì **cấp lại `UUID.randomUUID().toString()`** (khi `view.canAddFeedback()`) thay vì giữ chuỗi hỏng vào trường ẩn.
- [ ] Dùng cờ `subAvailable` nhất quán trong `FeedbackController.populateModel` (cho `tabs`, `navLinks`, `crumbs`) và trong `version-feedbacks.html` (ẩn nút tải tệp và liên kết `Danh sách bài nộp` khi `!page.submissionAvailable`), đồng bộ hoàn toàn với `SupervisedProjectController`.

### 3. Sửa 3 điểm giao diện `UI07` và `feedback-form.js`

**Tệp** — `version-feedbacks.html`, `project-detail.html`, `application/dto/SupervisedProjectView.java`, `application/SupervisedProjectQueryService.java`, `presentation/SupervisedProjectController.java`, `src/main/resources/static/js/assessment/feedback-form.js`.

- [ ] **Loại banner trùng lặp trên `version-feedbacks.html`**: bỏ khối alert riêng cho `historicalReadOnly` ở đầu trang (hoặc chỉ giữ một vùng hiển thị duy nhất `page.view.readOnlyReason` khi `!page.view.student and !page.view.canAddFeedback`) để GVHD cuối cùng chỉ thấy đúng **1 thông báo rõ ràng** không lặp chữ.
- [ ] **Sửa rõ ràng cột Phản hồi và thẻ Thông tin đồ án trên `project-detail.html`**:
  - Trong `SupervisedProjectController.detail`: bỏ dòng `"Trạng thái hồ sơ"` lặp lại trong `projectDetails` (hoặc hiển thị duy nhất qua `StatusBadge` để không in hai lần liên tiếp trong cùng thẻ *Thông tin đồ án*).
  - Trong `SupervisedProjectQueryService` & `SupervisedProjectView.MilestoneSummaryRow`: tách rõ số phản hồi của **phiên bản mới nhất** (`latestFeedbackCount`) bên cạnh **tổng số phản hồi của mốc** (`feedbackCount`), hoặc hiển thị nhãn rõ ràng: liên kết tới `latestSubmissionId` ghi `vN · X phản hồi` (nếu mốc có thêm phản hồi ở bản cũ hơn thì ghi chú phụ `Tổng mốc: Y phản hồi` kèm link sang trang Bài nộp). Nhờ vậy không bao giờ xảy ra chuyện bấm `"2 phản hồi"` nhưng mở ra trang `"Chưa có phản hồi"`.
- [ ] **Sửa `feedback-form.js`**:
  - Đổi `counter.classList.toggle("text-danger", length > maxLength)` thành `counter.classList.toggle("error", length > maxLength)` (khớp class `.error` của `components.css` và tắt `.muted` khi vượt ngưỡng để chữ đổi sang màu đỏ `#991b1b` rõ ràng).
  - Bổ sung `window.addEventListener("pageshow", ...)` để đặt lại `submitted = false`, `submitButton.disabled = false` và khôi phục nhãn `"Gửi phản hồi"` khi trình duyệt quay lại từ `bfcache`.

### 4. Lấp đủ khoảng trống kiểm thử MVC và cạnh tranh đa luồng thật (`K3`, `K4`, `K6`, `K7`)

**Tệp** — `presentation/FeedbackWebMvcTest.java`, `application/FeedbackConcurrencyIntegrationTest.java`.

- [ ] **Bổ sung vào `FeedbackWebMvcTest`**:
  - Ca POST trả HTTP **`409`** cho đủ 3 nhánh: `VERSION_CONFLICT` (phân công đã đổi), `DUPLICATE_REQUEST_CONFLICT` (cùng `requestKey` khác nội dung — đồng thời xác minh form dựng lại có `requestKey` mới khác khóa cũ), và `DEADLINE_VIOLATION` (mốc vừa đóng nhận bài — xác minh form BM10 biến mất và hiện alert `danger` + lý do chỉ đọc).
  - Ca POST gửi tham số thừa (`lecturerId=1` / `extra=1`) → bị từ chối HTTP **`400`**.
  - Ca POST gửi `requestKey` hỏng (dài 101 ký tự) → trả **`400`** nhưng trường ẩn `requestKey` trong HTML trả về đã được cấp mới hợp lệ (không giữ chuỗi 101 ký tự).
  - Ca GET `version-feedbacks.html` của GVHD cuối cùng xác minh câu *"Hồ sơ đã kết thúc — chế độ chỉ đọc theo quyền Giảng viên hướng dẫn cuối cùng."* chỉ xuất hiện **đúng 1 lần** (không lặp 2 banner).
  - Ca GET `/projects/{id}/supervision?page=1` kiểm tra hiển thị phân trang (nút `Trước` khả dụng, thẻ đề tài vẫn giữ bản mới nhất, bảng thành viên có nhãn `Không còn trong diện thực hiện` cho `!inScope`).
- [ ] **Bổ sung cạnh tranh 2 giao dịch song song thật vào `FeedbackConcurrencyIntegrationTest`** (dùng `TransactionTemplate` + `CountDownLatch` trên PostgreSQL 18.7):
  - **Cạnh tranh 1**: Luồng 1 mở giao dịch khóa lớp (`course_classes FOR UPDATE`) rồi thay GVHD (`supervisor_assignments`), luồng 2 gọi `feedbackService.addFeedback` bằng phân công cũ chờ khóa → sau khi luồng 1 commit, luồng 2 đọc lại sau khóa và bị từ chối `ACCESS_DENIED`, `feedbacks` không tăng dòng.
  - **Cạnh tranh 2**: Luồng 1 mở giao dịch khóa lớp và chèn `grade_sheets` + đổi `projects.status = 'GRADING'`, luồng 2 gọi `feedbackService.addFeedback` chờ khóa → sau khi luồng 1 commit, luồng 2 bị từ chối `INVALID_STATE`, `feedbacks` không tăng dòng.
  - **Cạnh tranh 3**: Luồng 1 mở giao dịch gia hạn mốc (`extendMilestone`) sát sau giờ đóng cũ, luồng 2 chờ khóa gọi `feedbackService.addFeedback` → sau khi gia hạn commit, luồng 2 đọc lại `EffectiveSchedule` mới và ghi phản hồi thành công.

### 5. Bổ sung kiểm chứng đọc phản hồi từ bộ seed `CPM01` thật (`K5`) và chạy hồi quy toàn M1

**Tệp** — `application/FeedbackSeedIntegrationTest.java` (mới, tái dùng `SeedImporter` + `PostgresTestContainer.create()` giống `ConsumerSeedParityTest`).

- [ ] Nạp bộ dữ liệu `CPM01` thật (13 SQL + kho tệp tạm `TempDir`) vào PostgreSQL 18.7 Testcontainers với múi giờ `Asia/Ho_Chi_Minh`.
- [ ] Kiểm chứng `FeedbackQueryService.viewSubmissionFeedbacks` và `SupervisedProjectQueryService.viewProject` trên đúng dữ liệu thật của `CPM01`:
  - Hồ sơ `L05` (đang thực hiện / đang chấm) đọc được phản hồi mẫu `'Bổ sung minh chứng kiểm thử'` với đúng tên GVHD gốc và số lượng đếm gộp từ `countBySubmissionIds`.
  - Hồ sơ `L06` đã `COMPLETED` (lớp `CLOSED`): GVHD cuối cùng đọc được `UC-048` và `UC-036` ở chế độ chỉ đọc (`historicalReadOnly = true`, `canAddFeedback = false`), còn GVHD không phụ trách/đã bị thay bị chặn `ACCESS_DENIED`.
  - Sinh viên nhóm ở `L05`/`L06` đọc được phản hồi mẫu `UC-036` và bị chặn `UC-048`.

---

## 4. Lệnh kiểm thử và tiêu chí bàn giao

Chạy từ thư mục chứa `pom.xml` sau khi sửa xong (Docker Desktop Linux containers / WSL 2):

```powershell
# 1. Biên dịch CSS và kiểm tra cú pháp JS
npm run build:css
node --check src/main/resources/static/js/assessment/feedback-form.js

# 2. Chạy trọn bộ kiểm thử feedback (gồm các ca khắc phục mới + CPM01)
.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=FeedbackPolicyTest,FeedbackAccessTest,FeedbackServiceIntegrationTest,FeedbackConcurrencyIntegrationTest,SupervisedProjectQueryIntegrationTest,FeedbackSeedIntegrationTest,FeedbackWebMvcTest" test

# 3. Chạy hồi quy toàn bộ M1 (milestone + submission + feedback) & hợp đồng/bảo mật
.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=MilestoneSchedulePolicyTest,MilestoneQueryIntegrationTest,MilestoneServiceIntegrationTest,MilestoneWebMvcTest,SubmissionAccessTest,SubmissionPolicyTest,SubmissionServiceIntegrationTest,SubmissionReplayIntegrationTest,SubmissionRaceIntegrationTest,SubmissionFailureIntegrationTest,SubmissionQueryIntegrationTest,SubmissionWebMvcTest,SubmissionHttpIntegrationTest,FeedbackPolicyTest,FeedbackAccessTest,FeedbackServiceIntegrationTest,FeedbackConcurrencyIntegrationTest,SupervisedProjectQueryIntegrationTest,FeedbackSeedIntegrationTest,FeedbackWebMvcTest,ContractSurfaceTest,ProviderSelectionTest,AssessmentConsumerTest,AcademicConsumerTest,RegistrationConsumerTest,SharedTypesTest,DatabaseStartupTest,WebSecurityTest,ConsumerSeedParityTest" test
```

**Tiêu chí chốt hoàn tất Sub-module 3 độc lập M1**:
- Toàn bộ 3 lệnh trên đạt **100% (0 lỗi, 0 bỏ qua)**, `git diff --check` sạch, `git status` không có tệp nào ngoài `assessment/`.
- Cả 8 điểm trong bảng §2 đều có bằng chứng kiểm thử trực tiếp.
- Ghi nối kết quả khắc phục thực tế vào [MODULE1.md](../MODULE1.md) theo đúng `AGENTS.md` §6.

---

## 5. Các phụ thuộc còn chờ tích hợp M2/M3

- Kiểm thử trình duyệt thật `UI07` (`/supervision`, `/submissions`, `/feedbacks`) khi M3 cung cấp `UI01` và luồng mở từ `UI02`/`UC-045`.
- Xác minh cơ chế khóa thật từ provider M2 (`ProjectQuery`, `AssignmentQuery`) và M3 (`ClassQuery`) trên PostgreSQL khi ghép 3 module.
- Nếu ở đợt tích hợp cần hiện chuỗi nhiều lượt thay GVHD cũ trên `UC-048`, thống nhất với Vinh mở rộng `AssignmentQuery` ở đợt phối hợp riêng.

**Mốc dừng** — Chờ bạn xác nhận duyệt kế hoạch khắc phục bản 1.0 này trước khi tiến hành sửa mã và chạy kiểm chứng.
