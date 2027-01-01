# Nhật ký tiến độ phiên làm việc — Kiểm tra, khắc phục & chốt bàn giao tích hợp 3 module (M4 v1.0)

- **Ngày thực hiện**: `01/01/2027` (`Asia/Ho_Chi_Minh`)
- **Phạm vi**: Chỉ ghi nhận đầy đủ các công việc đã thực hiện trong phạm vi cuộc trò chuyện này (từ bước kiểm tra sau tích hợp 3 module đến khi chốt sẵn sàng bàn giao v1.0). Không ghi đè hay thay thế các tệp tiến độ chính thức theo module (`MODULE1.md`, `MODULE2.md`, `MODULE3.md`).
- **Môi trường**: Windows 11 (PowerShell 5.1), Eclipse Temurin `17.0.21.1`, Maven Wrapper `3.10.3`, Spring Boot `4.2.0`, Node `24.21.0 LTS`, Tailwind CSS `4.3.5`, PostgreSQL `18.7` (Testcontainers), Chrome `159.0.8154.113` headless (Playwright Core `1.66.1`).

---

## Tóm tắt kết quả cuối phiên

| Hạng mục | Trạng thái / Số liệu thực tế |
| --- | --- |
| Độ phủ nghiệp vụ & hợp đồng | **70/70 UC** · **20 interface / 70 phương thức** ([public-api.txt](../../src/test/resources/contracts/public-api.txt)) · **0** import nội bộ xuyên module (`jdeps`) · **0** annotation `@Primary` |
| Kiểm thử mặc định (`prod verify`) | **95 lớp · 480/480 đạt** (0 lỗi, 0 thất bại, 0 bỏ qua), `BUILD SUCCESS` |
| Kiểm thử `-Pdev` (`-Dspring.profiles.active=dev`) | **11/11 đạt** (`ContractSurfaceTest` 2, `ProviderSelectionTest` 2, `ThreeModuleContextTest` 7) |
| Kiểm thử `-Pdemo` (`-Dspring.profiles.active=docker`) | **9/9 đạt** (`ContractSurfaceTest` 2, `ThreeModuleContextTest` 7) |
| Kiểm thử Base UI Chrome (`UI_CHECK_08=1 npm run test:ui`) | **210/210 viewport checks OK**, `errors: []` |
| Kiểm thử E2E Chrome thực tế (`ThreeModuleBrowserScenario`) | **92/92 checks OK** (`46` trang × `1280×800` & `390×844`), `errors: []`, xuất CSV có UTF-8 BOM |
| Kiểm kê JAR `prod` (`target/course-project-management-0.0.1-SNAPSHOT.jar`) | **0** tệp stub/seed/`CPM01` · `16` migration `V001`–`V016` · `1` CSS nén · `97` template |
| Liên kết markdown nội bộ (`README.md`, `docs/guides/*.md`, biên bản M4) | **138/138 hợp lệ, 0 hỏng** |
| Checkbox [REQUIREMENTS.md](../modules/assessment/REQUIREMENTS.md) | **83/86** `[x]` thỏa điều kiện · **3/86** giữ `[ ]` (`3.6.2`, `4.6.3`, `5.6.3`) theo đúng thực tế |
| Trạng thái Git | Working tree sạch tệp rác/tạm/`.env`, `git diff --check` exit `0`; **chưa tự `git commit`/`push`** theo `AGENTS.md` |

---

## Giai đoạn 1 · Kiểm tra tổng thể sau tích hợp 3 module & Lập kế hoạch khắc phục (6 nhóm vấn đề)

1. **Rà soát toàn bộ dự án sau khi tích hợp 3 module** (`M1 · assessment`, `M2 · registration`, `M3 · academic`) và phát hiện **6 nhóm vấn đề** cần xử lý:
   - Trang Công bố điểm (`/publications` · `UI10`) bị cô lập khỏi menu `ADMIN` và nút `/classes/{id}/lifecycle` bị trùng lặp trên Dashboard; sidebar và menu tài khoản (`/profile`, `/change-password`) bị thiếu trên các trang M1/M2.
   - Sinh viên mất nút xem lịch sử bài nộp & phản hồi (`/projects/{id}/submissions`) trên Dashboard khi đồ án chuyển sang `GRADING`/`GRADED`/`COMPLETED`/`NOT_COMPLETED`; trang `/reports/results` không tự chọn đồ án `COMPLETED` khi mở không kèm `?projectId=`.
   - 7 controller của M2 và 2 controller mốc nộp của M1 bind `@PathVariable` số trực tiếp trước kiểm tra quyền, dẫn đến trả `400` thay vì `403` với ID không phải số.
   - Route gốc `GET /` trả `403` cho khách và `404` cho người đã đăng nhập.
   - `ProviderSelectionTest` fail khi JVM truyền `-Dspring.profiles.active=dev`; `WebSecurityTest.java` có cảnh báo CRLF; tài liệu quy tắc mật khẩu chưa đồng bộ với `PasswordPolicy`.
2. **Thống nhất quyết định với người dùng**:
   - Người dùng phê duyệt kế hoạch 6 gói công việc và chọn **Phương án A** cho quy tắc mật khẩu: giữ mã `PasswordPolicy` (`10–15` ký tự, có ít nhất `1` chữ số, tối đa `72` byte UTF-8) và đồng bộ bộ tài liệu.

---

## Giai đoạn 2 · Triển khai khắc phục 6 nhóm vấn đề & Xác minh đợt 1

### 2.1. Route gốc `GET /` và điều hướng xuyên 3 module
- **`config/SecurityConfig.java`**: thêm đúng 1 dòng `.requestMatchers(HttpMethod.GET, "/").permitAll()` (giữ `POST /` bị chặn).
- **`academic/authentication/presentation/AuthenticationController.java`**: thêm `@GetMapping("/")` chuyển hướng theo trạng thái phiên (`/login`, `/change-password`, `/dashboard`, `/login?expired=1`), giữ nguyên `POST /login → /profile`.
- **Module 3 (`academic`)**:
  - `academic/account/presentation/AcademicAdminNavigation.java`: thêm mục `Kiểm tra & công bố điểm` (`/publications`) vào `adminShell`.
  - `templates/academic/dashboard/index.html`: thêm nút `/publications?classId={cid}` cho `ADMIN`, xóa nút trùng `/classes/{id}/lifecycle`, giữ nút chỉ đọc `Bài nộp & phản hồi` (`/projects/{id}/submissions`) cho Sinh viên ở trạng thái `GRADING`, `GRADED`, `COMPLETED`, `NOT_COMPLETED`.
  - `templates/academic/course-class/list.html`: thêm nút `Công bố điểm` (`/publications?classId={item.id}`).
  - `academic/report/application/ResultReportService.java`, `academic/report/presentation/ReportController.java`, `templates/academic/report/personal-result.html`, `ResultReportServiceTest.java`: thêm `loadStudentPersonalReport(...)` dùng `EnrollmentQuery` hiện có và bộ chọn lớp để Sinh viên mở thẳng `/reports/results` xem được ngay điểm đã công bố.
- **Module 1 (`assessment`)**:
  - Bổ sung nhóm `Tổng quan` (`/dashboard`, `/reports/results`, …) và menu tài khoản (`/profile`, `/change-password`) trên `PublicationController`, `MilestoneController`, `ProjectMilestoneController`, `SubmissionController`, `FeedbackController`, `SupervisedProjectController`, `GradingController`.
- **Module 2 (`registration`)**:
  - Bổ sung nhóm `Tổng quan` và menu tài khoản trên `StaffPages`, `GroupController`, `RequestController`.

### 2.2. Kiểm tra quyền trước binding (`403` trước `400`)
- **Module 2 (`registration`)**: thêm `StaffAccess.requireRole(boolean office)`, `GroupService.requireStudent()`, `RequestService.requireStudent()`; đổi `@PathVariable` ID sang `String` và kiểm tra quyền trước `StaffAccess.id(...)` trên cả 7 controller (`RosterController`, `TopicController`, `ReviewController`, `AssignmentController`, `ClosureController`, `GroupController`, `RequestController`).
- **Module 1 (`assessment/milestone`)**: thêm `MilestoneService.requireLecturerActor()`, `MilestoneQueryService.requireStudentActor()`; đổi ID path/query sang `String` và kiểm tra quyền trước `parsePositiveId(...)` trên `MilestoneController`, `ProjectMilestoneController`.

### 2.3. Ổn định kiểm thử & đồng bộ tài liệu Phương án A
- **`contracts/ProviderSelectionTest.java`**: cô lập `spring.profiles.active` và `spring.profiles.default` khỏi thuộc tính hệ thống JVM trong `devContext(...)`.
- **`integration/WebSecurityTest.java`**: chuẩn hóa xuống dòng về LF (UTF-8 không BOM).
- **Đồng bộ tài liệu mật khẩu Phương án A**: cập nhật `docs/business/02-BUSINESS_RULES.md`, `docs/business/04-NON_FUNCTIONAL_REQUIREMENTS.md`, `docs/rules/domains/security-and-auth.md`, `docs/testing/ACCEPTANCE_MATRIX.md`, `docs/modules/academic/LEADER_SYNC.md`.
- **Bổ sung kiểm thử tự động**: thêm ca kiểm thử `GET /`, điều hướng tích hợp, `UI07` chỉ đọc, `/reports/results` tự động và `403`-trước-`400` vào `ThreeModuleContextTest.java` và `MilestoneWebMvcTest.java`.
- **Ghi nối nhật ký tiến độ đợt 1 (`2027-01-01 14:18 +07:00`)**: cập nhật `MODULE1.md`, `MODULE2.md`, `MODULE3.md`.
- **Kết quả kiểm thử đợt 1**: `prod verify` đạt **480/480**, `-Pdev` đạt **11/11**.

---

## Giai đoạn 3 · Đánh giá mức độ hoàn thành & Lập kế hoạch hoàn thiện bàn giao (5 gói V1–V5)

1. Kiểm tra lại toàn bộ dự án sau Giai đoạn 2 và xác định **5 hạng mục còn lại** để đạt 100% sẵn sàng bàn giao:
   - **V1**: Xóa 10 tệp stub dev cũ không còn sử dụng trong `src/dev/java/vn/edu/ptit/courseproject/support/stubs/` (giữ `DevStubConfiguration.java` và `support/seed/*`).
   - **V2**: Đồng bộ `README.md`, `docs/guides/GETTING_STARTED.md`, `docs/guides/BACKEND_GUIDE.md` từ trạng thái nền tảng M3 sang trạng thái tích hợp M4.
   - **V3**: Chạy lại kiểm thử trình duyệt Chrome thực tế (`Base UI` + `E2E` xuyên 4 vai trò trên desktop `1280×800` và mobile `390×844`).
   - **V4**: Lập biên bản nghiệm thu tích hợp giai đoạn M4 trong `docs/testing/`.
   - **V5**: Xác minh đủ 3 chế độ build (`-Pdev`, `-Pdemo`, `prod verify`), kiểm kê JAR/`@Primary`, tích checkbox thỏa điều kiện theo yêu cầu người dùng và chuẩn bị sạch working tree để người dùng tự commit.
2. **Thống nhất với người dùng**:
   - Người dùng xác nhận xóa 10 tệp stub cũ và cho phép tích `[x]` các checkbox trong `docs/modules/assessment/REQUIREMENTS.md` **với điều kiện chỉ tích những mục thực sự thỏa mãn**.

---

## Giai đoạn 4 · Thực thi kế hoạch hoàn thiện M4 & Sửa 2 lỗi thực tế phát hiện qua E2E Chrome

### 4.1. Dọn 10 tệp stub cũ & cập nhật bộ tài liệu hướng dẫn (`V1`, `V2`)
- **Xóa 10 tệp stub không còn dùng**: `DevScenarioData.java`, `academic/{ClassQueryStub,LecturerQueryStub,RubricQueryStub}.java`, `assessment/MilestoneQueryStub.java`, `registration/{AssignmentQueryStub,BusinessExceptionQueryStub,EnrollmentQueryStub,GroupQueryStub,ProjectQueryStub}.java` cùng 3 thư mục con rỗng `stubs/{academic,assessment,registration}`. Giữ nguyên `DevStubConfiguration.java` và 5 tệp `support/seed/*`.
- **Cập nhật tài liệu cổng vào**: cập nhật [README.md](../../README.md), [GETTING_STARTED.md](../guides/GETTING_STARTED.md) và [BACKEND_GUIDE.md](../guides/BACKEND_GUIDE.md) khớp trạng thái M4 (`70/70 UC`, `20 interface / 70 phương thức`, `GET / → /login`, quy tắc mật khẩu Phương án A, bỏ mô tả 9 stub phát triển cũ).

### 4.2. Kiểm thử trình duyệt Chrome (`V3`) & Khắc phục 2 lỗi thực tế phát hiện được
- Chạy Base UI Chrome (`LoginTemplateTest,SemesterExampleTest` 8/8 + `$env:UI_CHECK_08='1'; npm run test:ui`): **210/210 viewport checks OK, `errors: []`**.
- Chạy E2E Chrome thực tế trên `ThreeModuleBrowserScenario` (`CPM01`, PostgreSQL 18.7, 46 trang × 2 viewport `1280×800` & `390×844` = 92 kiểm tra). Lượt chạy đầu phát hiện **2 lỗi thực tế** và đã sửa triệt để:
  1. **Lỗi 1 — HTTP 500 `UnexpectedRollbackException` trên `/dashboard?classId=...`**:
     - *Nguyên nhân*: `DashboardService.buildDashboard(...)` gắn `@Transactional(readOnly = true)` bao ngoài `safeCall(() -> ...)` gọi các bean hợp đồng `@Transactional` bên trong; khi `gv07` (được phân công lớp `L01`–`L03` với `0` đồ án) gặp `ContractException(ACCESS_DENIED)`, Spring đánh dấu giao dịch dùng chung `rollbackOnly = true` trước khi `safeCall` bắt ngoại lệ.
     - *Khắc phục*: gỡ `@Transactional(readOnly = true)` khỏi `DashboardService.buildDashboard(...)` trong [DashboardService.java](../../src/main/java/vn/edu/ptit/courseproject/academic/dashboard/application/DashboardService.java) và thêm ca kiểm thử hồi quy cho `gv07` vào [ThreeModuleContextTest.java](../../src/test/java/vn/edu/ptit/courseproject/integration/ThreeModuleContextTest.java).
  2. **Lỗi 2 — Tràn ngang ở viewport di động `390×844` trên `UI10`**:
     - *Nguyên nhân*: 4 bảng trong `templates/assessment/publication/` dùng lớp `table-wrap` không tồn tại trong Base UI thay vì lớp `.scroll` (`components.css`).
     - *Khắc phục*: đổi `class="table-wrap"` → `class="scroll"` tại [list.html](../../src/main/resources/templates/assessment/publication/list.html), [finalization-matrix.html](../../src/main/resources/templates/assessment/publication/fragments/finalization-matrix.html) và 2 bảng trong [publication-history.html](../../src/main/resources/templates/assessment/publication/fragments/publication-history.html), dựng lại CSS qua `npm run build:css`.
- Chạy lại E2E Chrome sau khi sửa: đạt **92/92 checks OK (`46` trang × `2` viewport), `errors: []`** (đã kiểm chứng khách, `sv09` đổi mật khẩu tạm, `admin01`, `gv04`, `gv07` trên `L01`–`L06` + xuất CSV có UTF-8 BOM, `sv43`, `sv77` chỉ đọc `UI07`, `sv01` tự hiển thị kết quả công bố tại `/reports/results`).

### 4.3. Xác minh 3 chế độ build, kiểm kê JAR, checkbox, biên bản M4 & nhật ký module (`V4`, `V5`)
- **Chạy kiểm chứng 3 chế độ build + kiểm kê**:
  - `-Pdev -Dspring.profiles.active=dev`: **11/11 đạt**.
  - `-Pdemo -Dspring.profiles.active=docker`: **9/9 đạt**.
  - Mặc định `prod` (`.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify`): **95 lớp · 480/480 đạt**, `BUILD SUCCESS`.
  - Kiểm kê JAR `prod`: **0** tệp stub/seed/`CPM01`; **16** migration; **1** CSS nén; **97** template.
  - Quét `@Primary` trong `src/main/java`: **0** annotation, **0** import.
- **Cập nhật checkbox** tại [docs/modules/assessment/REQUIREMENTS.md](../modules/assessment/REQUIREMENTS.md):
  - Tích `[x]` **83/86** mục đáp ứng đầy đủ (`2.1.1`–`2.6.2`: 25, `3.1.1`–`3.6.1`: 17, `4.1.1`–`4.6.2`: 19, `5.1.1`–`5.6.2`: 22).
  - Giữ `[ ]` **3/86** mục (`3.6.2`, `4.6.3`, `5.6.3`) do câu chữ gốc yêu cầu *"không thay đổi `public-api.txt`, vùng dùng chung hoặc `DevStubConfiguration`"* — không còn đúng nguyên văn sau bước tích hợp 3 module có chủ đích.
- **Tạo biên bản nghiệm thu M4**: [2027-01-01-tich-hop-3-module-v1.0.md](2027-01-01-tich-hop-3-module-v1.0.md) (đầy đủ môi trường, số liệu 3 chế độ build, 2 lỗi E2E đã sửa, ánh xạ `AT01`–`AT23` / `NFR01`–`NFR08`, hướng dẫn demo không chứa mật khẩu).
- **Ghi nối nhật ký tiến độ đợt 2 (`2027-01-01 17:12 +07:00`)**: cập nhật nối thêm vào [MODULE1.md](../modules/assessment/MODULE1.md), [MODULE2.md](../modules/registration/MODULE2.md), [MODULE3.md](../modules/academic/MODULE3.md).
- **Kiểm tra chất lượng cuối cùng**: `138/138` liên kết markdown nội bộ hợp lệ (`0` hỏng), `git diff --check` exit `0`, không có tệp tạm/scratch/`.env` lọt vào workspace.

---

## Việc còn lại thuộc quyền quyết định của người dùng
- Thực hiện `git add -A` và `git commit` (không tự động thực hiện theo quy tắc `AGENTS.md`).
- Nếu đóng gói gửi file nén cho giảng viên/nhóm, loại trừ `.env`, `target/`, `node_modules/` theo [GETTING_STARTED.md](../guides/GETTING_STARTED.md).
