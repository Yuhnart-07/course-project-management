# Báo cáo & Đề xuất phối hợp gửi Leader Trần Huy · Module 3 (`academic`)

- **Người phụ trách**: Trần Thảo Nhi (`N23DCCN180`)
- **Nhánh làm việc**: `feat/academic/thao-nhi`
- **Nhật ký chi tiết**: [MODULE3.md](MODULE3.md)
- **Quy tắc duy trì**: Cập nhật tệp này ngay sau mỗi chặng hoặc mỗi thay đổi mới thuộc Module 3 (tiến độ hoàn thành, kết quả kiểm thử, provider thật đã sẵn sàng và mọi đề xuất chạm vùng dùng chung, stub `DevStubConfiguration`, `contracts/` hoặc migration `V017+`). Không ghi mật khẩu, token hoặc nội dung `.env`.

---

## 1. Tổng quan tiến độ bàn giao Module 3

| Chặng | Phạm vi (`UC` / `FR` / Hợp đồng) | Trạng thái | Kết quả kiểm thử gần nhất |
| --- | --- | --- | --- |
| Nhận khung | `DatabaseStartupTest`, `ContractSurfaceTest`, `AcademicConsumerTest` (`AT01`) | Hoàn tất | **6/6 đạt** (PostgreSQL 18.7 Testcontainers + Flyway `V001`–`V016`) |
| Chặng 1 | `AuditLogWriter` + Xác thực người dùng (`UC-001`..`UC-004`, `FR01`, `BM01`, `UI01`, `AT01`, `AT17`) | Hoàn tất phạm vi `academic` (chờ mở `/login` ở `SecurityConfig`) | **64/64 đạt** (gồm 10 ca mới của `academic` + 54 ca hợp đồng/bảo mật/UI nền tảng) |
| Chặng 2 | Quản lý tài khoản (`UC-005`, `UC-006`, `AccountQuery`), Danh mục & Lớp (`UC-007`..`UC-009`), Phân bổ GV & Điều phối (`UC-011`, `UC-057`, `LecturerQuery`) (`FR02`, `FR07`, `UI03`, `UI06`, `AT06`, `AT17`, `AT18`) | Hoàn tất phạm vi `academic` (chờ gỡ `lecturerQueryStub` khi chạy `-Pdev`) | **41/41 đạt** (gồm toàn bộ test Chặng 1–2 + `ContractSurfaceTest`, `ProviderSelectionTest`, `WebSecurityTest`, `SemesterExampleTest`) |
| Chặng 3 | Bộ tiêu chí (`UC-037`, `UC-070`, `RubricQuery`) + Cấu hình & Vòng đời lớp (`UC-061`, `UC-062`, `UC-059`, `UC-060`, `ClassQuery`) (`FR11`, `FR13`–`FR15`, `UI03`, `UI08`, `UI11`, `AT07.5`, `AT10.1`, `AT13.4`, `AT18`, `AT22`) | Hoàn tất phạm vi `academic` (chờ gỡ `classQueryStub` & `rubricQueryStub` khi chạy `-Pdev`) | **9/9 đạt** riêng Chặng 3 + hợp đồng (`RubricPolicyAndFeasibilityTest`, `RubricIntegrationTest`, `ClassLifecycleIntegrationTest`, `ContractSurfaceTest`, `ProviderSelectionTest`) |
| Chặng 4 | Tra cứu đề tài/hồ sơ (`UC-019`..`UC-021`), Tra cứu & Xuất CSV kết quả (`UC-042`, `UC-044`, `UC-046`, `UC-053`, `UC-054`), Dashboard 4 vai trò (`UC-043`, `UC-045`, `UC-047`, `UC-068`) (`FR04`, `FR05`, `FR11`, `FR12`, `UI02`, `UI05`, `UI10`, `AT12`, `AT13`, `AT15`, `AT21`) | **Hoàn tất 29/29 UC & 5/5 hợp đồng** của Module 3 (`academic`) | **83/83 đạt** (toàn bộ bộ kiểm thử `academic` Chặng 1–4 + `ContractSurfaceTest`, `ProviderSelectionTest`, `WebSecurityTest`, `LayoutRenderingTest`, `UiResourceTest`) |

---

## 2. Danh mục đề xuất cần Leader Trần Huy duyệt (Vùng dùng chung / Stub / Hợp đồng / Migration)

> Các hạng mục dưới đây **chưa chỉnh sửa** để giữ nguyên kỷ luật ranh giới trong `AGENTS.md` và `MODULE_BOUNDARIES.md`.

| Mã | Chặng | Mức độ | Vùng / Tệp tác động | Nội dung đề xuất | Lý do & Ảnh hưởng | Trạng thái |
| --- | --- | --- | --- | --- | --- | --- |
| `REQ-M3-01` | Chặng 1 | **Bắt buộc** (để mở đăng nhập thật `UI01` qua HTTP) | `config/SecurityConfig.java`<br>`integration/WebSecurityTest.java`<br>`integration/UiResourceTest.java` | 1. Mở `permitAll()` cho `GET /login` và `POST /login` trong `SecurityConfig.webSecurity`.<br>2. Cập nhật 2 dòng kiểm tra `GET /login` đang kỳ vọng `403` tại `WebSecurityTest#rejectsForeignPrincipalBeforeDispatch` (L78) và `UiResourceTest#restricted` (L31). | Hiện `SecurityConfig` chặn toàn bộ request chưa đăng nhập (kể cả `/login`) với HTTP `403` trước khi vào `AuthenticationController`. Đúng với ghi chú tích hợp `UI01` trong `BACKEND_GUIDE.md`. | Chờ duyệt |
| `REQ-M3-02` | Chặng 1 | Khuyến nghị (khi tích hợp `UI01`) | `config/SecurityConfig.java` (và test bảo mật liên quan nếu thay đổi mã phản hồi khách ẩn danh) | Điều chỉnh `authenticationEntryPoint` chuyển hướng khách chưa đăng nhập / hết phiên (30 phút) sang `/login` hoặc `/login?expired=1` đối với request `GET` HTML, giữ `403` cho thao tác ghi/CSRF lỗi. | Đáp ứng trải nghiệm `UI01` và thông báo `expired` đã có sẵn trong `login.html` theo `FRONTEND_GUIDE.md` và `AT17`. | Chờ duyệt |
| `REQ-M3-03` | Chặng 1 | Khuyến nghị (khi tích hợp 3 module) | `config/SecurityConfig.java` | Gắn bộ lọc kiểm tra phiên đang hoạt động (đối chiếu `accounts.enabled`, `accounts.credentials_version` và ép chuyển hướng `/change-password` nếu `must_change_password = true`) cho toàn bộ đường dẫn nghiệp vụ. | Trong nội bộ `academic`, `AuthenticationService` đã tự kiểm tra đầy đủ; tuy nhiên khi ghép cả 3 module, đặt filter tại `SecurityConfig` giúp chặn đồng nhất tài khoản bị khóa hoặc chưa đổi mật khẩu tạm truy cập sang route của `assessment` và `registration` (`AT17`). | Chờ duyệt |
| `REQ-M3-04` | Chặng 2 | **Bắt buộc** (khi bật profile `-Pdev` cùng provider thật `LecturerQuery`) | `src/dev/.../DevStubConfiguration.java`<br>`src/test/.../ProviderSelectionTest.java` | Gỡ bean `lecturerQueryStub` (và loại `LecturerQuery.class` khỏi danh sách stub dev trong `requireSingleDevProvider` + `ProviderSelectionTest`) để dùng triển khai thật `DatabaseLecturerQuery` mà không cần `@Primary`. | Hiện ở profile `test`/`docker`/`prod` thì `DatabaseLecturerQuery` hoạt động độc lập bình thường. Khi chạy `-Pdev` (có cả `spring.datasource.url` lẫn `DevStubConfiguration`), sẽ phát sinh 2 bean `LecturerQuery` nếu chưa gỡ stub theo đúng quy trình `AGENTS.md §2`. | Chờ duyệt |
| `REQ-M3-05` | Chặng 3 | **Bắt buộc** (khi bật profile `-Pdev` cùng provider thật `ClassQuery`) | `src/dev/.../DevStubConfiguration.java`<br>`src/test/.../ProviderSelectionTest.java` | Gỡ bean `classQueryStub` (và cập nhật danh sách kiểm tra bean dev tương ứng) để dùng triển khai thật `DatabaseClassQuery` mà không cần `@Primary`. | `DatabaseClassQuery` đã hoàn thiện đầy đủ 4 phương thức `getClassInfo`, `getRegistrationPolicy`, `getClassPlan`, `getClassState`. Cần gỡ stub để tránh xung đột 2 bean khi chạy `-Pdev`. | Chờ duyệt |
| `REQ-M3-06` | Chặng 3 | **Bắt buộc** (khi bật profile `-Pdev` cùng provider thật `RubricQuery`) | `src/dev/.../DevStubConfiguration.java`<br>`src/test/.../ProviderSelectionTest.java` | Gỡ bean `rubricQueryStub` (và cập nhật danh sách kiểm tra bean dev tương ứng) để dùng triển khai thật `DatabaseRubricQuery` mà không cần `@Primary`. | `DatabaseRubricQuery` đã hoàn thiện đầy đủ `getRubric` và `getLockedRubric` (kiểm tra khóa & đủ 3 tiêu chí tổng 100%). Cần gỡ stub để tránh xung đột 2 bean khi chạy `-Pdev`. | Chờ duyệt |

---

## 3. Tình trạng hợp đồng `academic` (Provider thật vs Stub)

| Hợp đồng (`academic/contracts/`) | Provider thật trong `academic` | Stub trong `DevStubConfiguration` | Hành động cần phối hợp |
| --- | --- | --- | --- |
| `command/AuditLogWriter` | **Đã triển khai** (`DatabaseAuditLogWriter`) | Không có stub | Không cần gỡ stub; sẵn sàng cho `assessment` và `registration` sử dụng trong cùng giao dịch `@Transactional`. |
| `query/AccountQuery` | **Đã triển khai** (`DatabaseAccountQuery`) | Không có stub | Không cần gỡ stub; sẵn sàng cho `assessment` và `registration` sử dụng. |
| `query/ClassQuery` | **Đã triển khai** (`DatabaseClassQuery`) | Đang dùng `ClassQueryStub` | Đã lập đề xuất `REQ-M3-05` nhờ Huy gỡ `classQueryStub` khỏi `DevStubConfiguration` khi chuyển `-Pdev` sang provider thật. |
| `query/LecturerQuery` | **Đã triển khai** (`DatabaseLecturerQuery`) | Đang dùng `LecturerQueryStub` | Đã lập đề xuất `REQ-M3-04` nhờ Huy gỡ `lecturerQueryStub` khỏi `DevStubConfiguration` khi chuyển `-Pdev` sang provider thật. |
| `query/RubricQuery` | **Đã triển khai** (`DatabaseRubricQuery`) | Đang dùng `RubricQueryStub` | Đã lập đề xuất `REQ-M3-06` nhờ Huy gỡ `rubricQueryStub` khỏi `DevStubConfiguration` khi chuyển `-Pdev` sang provider thật. |

---

## 4. Tóm tắt bàn giao chi tiết theo từng chặng

### Chặng 1 · `AuditLogWriter` + Xác thực người dùng (`UC-001`..`UC-004`)
- **Mã nguồn đã hoàn thiện**:
  - `academic/audit/`: `DatabaseAuditLogWriter` + `JdbcAuditLogRepository` ghi `audit_logs` (lấy `actor_id` từ `CurrentUser`, `occurred_at` từ `ServerTime`, hỗ trợ sự kiện hệ thống `actor_id = null`, lỗi ghi rollback cả giao dịch).
  - `academic/authentication/`: `AcademicPrincipal` (`implements AuthenticatedUser`), `PasswordPolicy` (10–15 ký tự, ít nhất 1 chữ số, tối đa 72 byte UTF-8), `JdbcAuthAccountRepository` (`FOR UPDATE OF a`), `AuthenticationService`, `AuthenticationController` (`GET /`, `GET/POST /login`, `GET/POST /change-password`, `GET /profile`, `POST /logout`).
  - Templates UI01: cập nhật `login.html`, tạo mới `change-password.html` và `profile.html` dùng lại layout/fragment `UI_COMPONENTS.md`, có CSRF và escape dữ liệu.
- **Kiểm thử đã chạy và đạt**:
  - `.\mvnw.cmd -B -ntp "-Dtest=PasswordPolicyTest,AuditLogWriterIntegrationTest,AuthenticationIntegrationTest,ContractSurfaceTest,ProviderSelectionTest,WebSecurityTest,LayoutRenderingTest,UiResourceTest,SemesterExampleTest" test` → **64/64 đạt** (0 lỗi, 0 bỏ qua).
- **Ghi chú kỹ thuật cho Huy**:
  - Các bean dùng CSDL của `academic` gắn `@Conditional(AcademicDatabaseCondition.class)` (kiểm tra đồng thời có `spring.datasource.url` và không loại trừ `DataSourceAutoConfiguration`) nên chạy đầy đủ khi có PostgreSQL (`dev`, `docker`, `prod`, Testcontainers) và tương thích hoàn toàn với cả các test tắt `DataSourceAutoConfiguration` (`WebSecurityTest`, `LayoutRenderingTest`, `UiResourceTest`, `UiFormTest`, `DockerStorageStartupTest`).
  - `AuthenticationService` inject trực tiếp `DatabaseAuditLogWriter` trong nội bộ `academic` nên không xung đột với `ExampleAudit` của `SemesterExampleTest` và không dùng `@Primary`.

### Chặng 2 · Tài khoản (`UC-005`, `UC-006`, `AccountQuery`), Danh mục & Lớp (`UC-007`..`UC-009`), Giảng viên & Điều phối (`UC-011`, `UC-057`, `LecturerQuery`)
- **Mã nguồn đã hoàn thiện**:
  - `academic/account/`: CRUD + khóa/mở khóa tài khoản (tách đúng 3 bảng `users`/`accounts`/`student_profiles`, khóa vô hiệu hóa phiên ngay qua `credentials_version`, chặn tự khóa), cấp lại mật khẩu tạm 12 ký tự ASCII (BCrypt, `must_change_password = true`, flash hiển thị 1 lần, không ghi bản rõ vào `audit_logs`), triển khai `DatabaseAccountQuery implements AccountQuery`.
  - `academic/semester/`, `academic/course/`, `academic/courseclass/`: quản lý học kỳ (`starts_on < ends_on`), môn học (bật/ngừng sử dụng thay cho xóa cứng), lớp học phần (khởi tạo `PREPARING`, chặn mọi thao tác ghi khi `CLOSED` theo `BR21`/`BR25`), phân trang 20 dòng/trang.
  - `academic/lecturer/`: phân bổ/ngừng tham gia GV trong lớp (`class_lecturers`, định mức 10), chỉ định/thay GV phụ trách trong cùng 1 giao dịch (`coordinator_assignments`, tối đa 1 người hiện hành theo `AT18.1`, bảo toàn `supervisor_assignments` theo `AT18.3`/`BR22`), màn hình điều phối `UC-057` tích hợp `AssignmentQuery.getCapacitySummary(classId)` qua `ObjectProvider<AssignmentQuery>`, triển khai `DatabaseLecturerQuery implements LecturerQuery`.
- **Kiểm thử đã chạy và đạt**:
  - `.\mvnw.cmd -B -ntp "-Dtest=TemporaryPasswordGeneratorTest,AccountManagementIntegrationTest,CatalogAndClassIntegrationTest,LecturerAllocationIntegrationTest,PasswordPolicyTest,AuditLogWriterIntegrationTest,AuthenticationIntegrationTest,ContractSurfaceTest,ProviderSelectionTest,WebSecurityTest,SemesterExampleTest" test` → **41/41 đạt** (0 lỗi, 0 bỏ qua).

### Chặng 3 · Tiêu chí đánh giá (`UC-037`, `UC-070`, `RubricQuery`) & Vòng đời lớp (`UC-061`, `UC-062`, `UC-059`, `UC-060`, `ClassQuery`)
- **Mã nguồn đã hoàn thiện**:
  - `academic/rubric/`: cấu hình 3 trọng số `PROGRESS`/`PRODUCT`/`REPORT` dương tổng 100% (`AT10.1`), khóa sửa sau mở đăng ký (`AT18.2`), sinh viên trong lớp xem tiêu chí trước khi có nhóm và sau khi khóa (`AT18.9`), chặn ngoài phạm vi & chặn sinh viên sửa (`AT13.4`), triển khai `DatabaseRubricQuery implements RubricQuery`.
  - `academic/courseclass/`: `ClassLifecycleService` (`UC-061` cấu hình sĩ số/lịch, `UC-062` đưa lớp vào hoạt động + mở đăng ký thực tế có kiểm tra khả thi `GroupSizeFeasibility`, định mức, lịch mốc, ghi/giải quyết ngoại lệ chưa mở qua `BusinessExceptionCommand`, `UC-059` điều chỉnh kế hoạch theo ngoại lệ dành riêng cho Phòng Giáo vụ, `UC-060` đối chiếu đủ điều kiện kết thúc lớp qua `ProjectQuery`, `BusinessExceptionQuery`, `GradingQuery`), triển khai `DatabaseClassQuery implements ClassQuery`.
- **Kiểm thử đã chạy và đạt**: `RubricPolicyAndFeasibilityTest`, `RubricIntegrationTest`, `ClassLifecycleIntegrationTest`, `ContractSurfaceTest`, `ProviderSelectionTest` → **9/9 đạt**.

### Chặng 4 · Tra cứu đề tài/hồ sơ (`UC-019`..`UC-021`), Tra cứu & Xuất CSV kết quả (`UC-042`, `UC-044`, `UC-046`, `UC-053`, `UC-054`), Dashboard 4 vai trò (`UC-043`, `UC-045`, `UC-047`, `UC-068`)
- **Mã nguồn đã hoàn thiện**:
  - `academic/lookup/`: tra cứu đề tài theo phạm vi lớp (`TopicQuery`) và lịch sử hồ sơ đăng ký (`ProjectQuery`, `GroupQuery`, `AssignmentQuery`).
  - `academic/report/`: xem điểm cá nhân đã công bố cho đúng thành viên (`UC-042`, `AT13.2`), tra cứu bảng điểm công bố theo vai trò (`UC-053`, `UC-054`), xuất CSV UTF-8 BOM chống CSV Formula Injection (`CsvFormulaSanitizer`, `PublishedResultCsvExporter`, chỉ cho phép GV phụ trách & GVHD theo `AT15`, `AT21.1`).
  - `academic/dashboard/`: bảng điều khiển tổng hợp số liệu theo đúng phạm vi 4 vai trò (`UC-043`, `UC-045`, `UC-047`, `UC-068`), không lộ điểm nháp cho Phòng Giáo vụ (`AT12.2`).
- **Kiểm thử tổng toàn bộ Module 3**:
  - `.\mvnw.cmd -B -ntp "-Dtest=vn.edu.ptit.courseproject.academic.**.*Test,ContractSurfaceTest,ProviderSelectionTest,WebSecurityTest,LayoutRenderingTest,UiResourceTest" test` → **83/83 đạt** (0 lỗi, 0 bỏ qua).

---

## 5. Lịch sử cập nhật báo cáo

- **2026-12-30 03:28 (+07:00)**: Khởi tạo tệp báo cáo phối hợp gửi Leader Trần Huy; ghi nhận hoàn tất nhận khung + Chặng 1 và 3 đề xuất `REQ-M3-01`..`REQ-M3-03`.
- **2026-12-30 03:48 (+07:00)**: Cập nhật hoàn tất Chặng 2 (`UC-005`..`UC-009`, `UC-011`, `UC-057`, `AccountQuery`, `LecturerQuery`, 41/41 test đạt) và bổ sung đề xuất `REQ-M3-04` về gỡ `lecturerQueryStub` trong `DevStubConfiguration`.
- **2026-12-30 04:49 (+07:00)**: Hoàn tất Chặng 3 & Chặng 4 (**29/29 UC**, **5/5 hợp đồng thật** của Module 3, **83/83 test đạt**), bổ sung đề xuất `REQ-M3-05` (gỡ `classQueryStub`) và `REQ-M3-06` (gỡ `rubricQueryStub`).
- **2026-12-30 23:50 (+07:00)**: Khắc phục điều kiện nạp bean cho `DockerStorageStartupTest` bằng `AcademicDatabaseCondition` (nội bộ `academic/`); chạy toàn bộ kiểm thử dự án (`.\mvnw.cmd -B -ntp test`) đạt **185/185 ca** (0 lỗi, 0 bỏ qua).
- **2026-12-31 00:52 (+07:00)**: Cập nhật quy tắc mật khẩu mới theo thống nhất với Leader Trần Huy sang **10–15 ký tự, bắt buộc có ít nhất 1 chữ số** (`PasswordPolicy`, `TemporaryPasswordGenerator` 12 ký tự, `login.html`, `change-password.html`, `AuthenticationService` và kiểm thử tương ứng).

- **2026-12-31 21:52 (+07:00)**: Khắc phục toàn bộ các phát hiện review của Leader Trần Huy (`C-01`–`C-07`, `H-01`–`H-09`, `M-01`–`M-10`, `LOW 1–4`), tách `RegistrationOpeningScheduler` (đảm bảo `@EnableScheduling` và gọi qua `@Transactional` proxy) và siết `AcademicPreAuthInterceptor` kiểm tra quyền trước binding cho mọi vai trò, 100% trong phạm vi `academic/` (chi tiết tại [MODULE3.md](MODULE3.md)); chạy trọn bộ kiểm thử dự án (`.\mvnw.cmd -B -ntp test`, PostgreSQL 18.7 Testcontainers + `ContractSurfaceTest` + `ProviderSelectionTest` + `WebSecurityTest`) đạt **187/187 ca** và tái kiểm thử tích hợp/hợp đồng sau bản siết cuối đạt **29/29 ca** (0 lỗi, 0 bỏ qua).
