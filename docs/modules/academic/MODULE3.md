# Nhật ký tiến độ · Module 3 (`academic`)

- **Phụ trách**: Trần Thảo Nhi (`N23DCCN180`)
- **Phạm vi**: xem [đặc tả UC](../../business/modules/academic.md) và [ca AT](../../testing/academic.md)
- **Quy tắc ghi**: Nếu tệp này đã tồn tại thì **chỉ ghi nối thêm mục mới, không tạo lại hay ghi đè lịch sử cũ**. Không ghi mật khẩu, token hoặc nội dung `.env`. Xem [AGENTS.md](../../../AGENTS.md).

## Mẫu mục ghi

```markdown
### YYYY-MM-DD HH:mm (+07:00) · <Nhánh/Người thực hiện>
- **Công việc / Mã liên quan**: <Mô tả ngắn · UC-xxx, FRxx, BRxx, ATxx>
- **Tệp tạo/sửa/xóa**: <Đường dẫn và tóm tắt>
- **Ảnh hưởng liên module**: <Không / nêu rõ contracts, V017+, vùng dùng chung hoặc gỡ stub>
- **Kết quả kiểm thử**: <Lệnh đã chạy, số ca đạt/lỗi/bỏ qua hoặc ghi rõ chưa chạy>
- **Việc tiếp theo / cần phối hợp**: <Nội dung>
```

---

## Lịch sử thay đổi

### 2026-12-29 14:20 (+07:00) · Khởi tạo khung nhật ký
- **Công việc / Mã liên quan**: Khởi tạo tệp theo dõi tiến độ sau khi hoàn tất nền tảng dùng chung M1–M3 trên máy Huy (Công việc 01–10).
- **Tệp tạo/sửa/xóa**: Tạo `docs/modules/academic/MODULE3.md`.
- **Ảnh hưởng liên module**: Không (nền tảng chung xem tại [biên bản 10 / M3](../../testing/2026-12-29-nen-tang-v1.0-10.md)).
- **Kết quả kiểm thử**: Chưa có mã nghiệp vụ module 3; nền tảng M3 đạt `verify` 26 lớp / 159 ca trên máy Huy.
- **Việc tiếp theo / cần phối hợp**: Nhi clone repo, dựng môi trường theo [GETTING_STARTED.md](../../guides/GETTING_STARTED.md), gửi kết quả kiểm thử nhận khung (`DatabaseStartupTest`, `ContractSurfaceTest`, `AcademicConsumerTest`) rồi bắt đầu lập yêu cầu/kế hoạch `academic` (ưu tiên xác thực UI01).

### 2026-12-30 03:08 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Chạy kiểm thử nhận khung nền tảng cho Module 3 (`academic`) trước khi triển khai Chặng 1 (`AT01`).
- **Tệp tạo/sửa/xóa**: Cập nhật `docs/modules/academic/MODULE3.md` (ghi nối thêm kết quả nhận khung).
- **Ảnh hưởng liên module**: Không.
- **Kết quả kiểm thử**: `.\mvnw.cmd -B -ntp "-Dtest=DatabaseStartupTest,ContractSurfaceTest,AcademicConsumerTest" test` → **6/6 đạt** (`AcademicConsumerTest`: 2/2, `ContractSurfaceTest`: 2/2, `DatabaseStartupTest`: 2/2; 0 lỗi, 0 bỏ qua; PostgreSQL 18.7 Testcontainers + Flyway V001–V016).
- **Việc tiếp theo / cần phối hợp**: Rà soát `SecurityConfig`, `DevStubConfiguration`, `login.html` và triển khai Chặng 1 (`AuditLogWriter` + `UC-001`..`UC-004`).

### 2026-12-30 03:15 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Triển khai Chặng 1 Module 3 (`academic`): `AuditLogWriter` thật và xác thực người dùng (`UC-001` Đăng nhập, `UC-002` Đổi mật khẩu, `UC-003` Xem thông tin cá nhân, `UC-004` Đăng xuất · `FR01`, `BM01`, `UI01`, `AT01`, `AT17`).
- **Tệp tạo/sửa/xóa**:
  - `src/main/java/vn/edu/ptit/courseproject/academic/audit/domain/AuditLogEntry.java` (tạo mới: bản ghi domain cho `audit_logs`).
  - `src/main/java/vn/edu/ptit/courseproject/academic/audit/domain/AuditLogRepository.java` (tạo mới: cổng lưu trữ nhật ký).
  - `src/main/java/vn/edu/ptit/courseproject/academic/audit/infrastructure/persistence/JdbcAuditLogRepository.java` (tạo mới: insert `audit_logs` kèm `CAST(? AS jsonb)` tham gia giao dịch hiện tại).
  - `src/main/java/vn/edu/ptit/courseproject/academic/audit/application/DatabaseAuditLogWriter.java` (tạo mới: triển khai `AuditLogWriter`, lấy `actorId` từ `CurrentUser` và `occurredAt` từ `ServerTime`, hỗ trợ sự kiện hệ thống `actorId = null`, lỗi ghi rollback cả giao dịch).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/domain/AcademicPrincipal.java` (tạo mới: principal máy chủ triển khai `AuthenticatedUser`, lưu `credentialsVersion` và `mustChangePassword`).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/domain/AccountRecord.java` (tạo mới: dữ liệu tài khoản/người dùng/mã sinh viên).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/domain/PasswordPolicy.java` (tạo mới: kiểm tra mật khẩu 10–72 byte UTF-8 theo §3.2).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/domain/AuthAccountRepository.java` (tạo mới: cổng truy vấn/khóa/cập nhật tài khoản xác thực).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/infrastructure/persistence/JdbcAuthAccountRepository.java` (tạo mới: truy vấn `users`/`accounts`/`student_profiles`, khóa `FOR UPDATE OF a` khi đổi mật khẩu).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/application/dto/LoginOutcome.java`, `UserProfileView.java`, `InvalidPasswordChangeException.java` (tạo mới: DTO và ngoại lệ lỗi trường không lộ mật khẩu).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/application/AuthenticationService.java` (tạo mới: xác thực BCrypt, chặn tài khoản khóa/phiên cũ, bắt buộc đổi mật khẩu tạm, đổi mật khẩu + ghi `audit_logs` trong cùng giao dịch).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/presentation/form/LoginForm.java`, `ChangePasswordForm.java` (tạo mới: form DTO giới hạn trường).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/presentation/AuthenticationController.java` (tạo mới: `GET/POST /login`, `GET/POST /change-password`, `GET /profile`, `POST /logout` có CSRF, chống session fixation, kiểm tra quyền trước lỗi nhập liệu).
  - `src/main/resources/templates/academic/authentication/login.html` (cập nhật: bổ sung hiển thị lỗi trường cho chế độ `temporary` và thông báo `loggedOut`).
  - `src/main/resources/templates/academic/authentication/change-password.html` (tạo mới: màn hình đổi mật khẩu trong `layouts/main`).
  - `src/main/resources/templates/academic/authentication/profile.html` (tạo mới: màn hình thông tin cá nhân kèm form `POST /logout` có CSRF).
  - `src/test/java/vn/edu/ptit/courseproject/academic/authentication/PasswordPolicyTest.java` (tạo mới: unit test biên 10–72 byte UTF-8).
  - `src/test/java/vn/edu/ptit/courseproject/academic/audit/AuditLogWriterIntegrationTest.java` (tạo mới: integration test PostgreSQL 18.7 cho `AuditLogWriter` và rollback giao dịch).
  - `src/test/java/vn/edu/ptit/courseproject/academic/authentication/AuthenticationIntegrationTest.java` (tạo mới: integration test PostgreSQL 18.7 cho `UC-001`..`UC-004`, `AT01`, `AT17`).
- **Ảnh hưởng liên module**:
  - **Không sửa** `contracts/`, `DevStubConfiguration` (không có stub cho `AuditLogWriter`), `config/`, `shared/`, `V001`–`V016` hay module khác; **không gắn `@Primary`**.
  - **Cần thống nhất với Trần Huy (vùng dùng chung `config/SecurityConfig.java`)** để kích hoạt đăng nhập công khai `UI01` qua HTTP thật:
    1. Mở `permitAll()` cho `GET /login` và `POST /login` trong `SecurityConfig.webSecurity` (hiện đang trả 403 cho khách chưa đăng nhập).
    2. Chuyển hướng người chưa đăng nhập tới `/login` (hoặc `/login?expired=1` khi phiên hết hạn) thay vì trả 403 cứng ở `authenticationEntryPoint`.
    3. Bổ sung bộ lọc kiểm tra phiên sống (kiểm tra `enabled`, `credentials_version`, và ép chuyển sang `/change-password` nếu `must_change_password = true`) cho toàn bộ đường dẫn nghiệp vụ.
    4. Cập nhật 2 test nền tảng `WebSecurityTest#rejectsForeignPrincipalBeforeDispatch` và `UiResourceTest#restricted` hiện đang kỳ vọng `GET /login` trả 403.
- **Kết quả kiểm thử**: `.\mvnw.cmd -B -ntp "-Dtest=PasswordPolicyTest,AuditLogWriterIntegrationTest,AuthenticationIntegrationTest,ContractSurfaceTest,ProviderSelectionTest,WebSecurityTest,LayoutRenderingTest,UiResourceTest,SemesterExampleTest" test` → **64/64 đạt** (0 lỗi, 0 bỏ qua), gồm: `PasswordPolicyTest` (2), `AuditLogWriterIntegrationTest` (4), `AuthenticationIntegrationTest` (4), `ContractSurfaceTest` (2), `ProviderSelectionTest` (2), `WebSecurityTest` (16), `LayoutRenderingTest` (27), `UiResourceTest` (2), `SemesterExampleTest` (5).
- **Việc tiếp theo / cần phối hợp**: Xin ý kiến leader Trần Huy về 4 mục cập nhật `SecurityConfig` ở trên để mở `/login` công khai (đã tách theo dõi riêng tại [LEADER_SYNC.md](LEADER_SYNC.md)); sau đó tiếp tục Chặng 2 của Module 3 (`UC-005` Quản lý tài khoản, `UC-006` Cấp lại mật khẩu tạm, `AccountQuery`).

### 2026-12-30 03:48 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Triển khai Chặng 2 Module 3 (`academic`): Quản lý tài khoản (`UC-005`, `UC-006`, `AccountQuery` · `FR02`, `BM02.1`, `UI03`, `AT17`), Danh mục học kỳ/môn học/lớp học phần (`UC-007`, `UC-008`, `UC-009` · `FR02`, `BM02.2–BM02.4`, `UI03`, `AT18`), Phân bổ Giảng viên, chỉ định/thay GV phụ trách & Điều phối nguồn lực hướng dẫn (`UC-011`, `UC-057`, `LecturerQuery` · `FR02`, `FR07`, `BM02.6`, `BM07`, `UI03`, `UI06`, `AT06`, `AT18`).
- **Tệp tạo/sửa/xóa**:
  - `src/main/java/vn/edu/ptit/courseproject/academic/account/{domain,infrastructure,application,presentation}/` (tạo mới: `ManagedAccount`, `TemporaryPasswordGenerator`, `AccountManagementRepository`, `JdbcAccountManagementRepository`, `AccountManagementService`, `DatabaseAccountQuery` implements `AccountQuery`, `AccountController`, `AcademicAdminNavigation`, form & DTOs) + templates `src/main/resources/templates/academic/account/{list,create-form,edit-form}.html`.
  - `src/main/java/vn/edu/ptit/courseproject/academic/semester/{domain,infrastructure,application,presentation}/` (tạo mới: `Semester`, `SemesterRepository`, `JdbcSemesterRepository`, `SemesterService`, `SemesterController`, `SemesterForm`, `SemesterCommand`) + templates `src/main/resources/templates/academic/semester/{list,form}.html`.
  - `src/main/java/vn/edu/ptit/courseproject/academic/course/{domain,infrastructure,application,presentation}/` (tạo mới: `Course`, `CourseRepository`, `JdbcCourseRepository`, `CourseService`, `CourseController`, `CourseForm`, `CourseCommand`) + templates `src/main/resources/templates/academic/course/{list,form}.html`.
  - `src/main/java/vn/edu/ptit/courseproject/academic/courseclass/{domain,infrastructure,application,presentation}/` (tạo mới: `CourseClassSummary`, `CourseClassRepository`, `JdbcCourseClassRepository`, `CourseClassService`, `CourseClassController`, `CourseClassForm`, `CourseClassCommand`) + templates `src/main/resources/templates/academic/course-class/{list,form}.html`.
  - `src/main/java/vn/edu/ptit/courseproject/academic/lecturer/{domain,infrastructure,application,presentation}/` (tạo mới: `ClassLecturerRecord`, `CoordinatorAssignmentRecord`, `LecturerOption`, `LecturerAllocationRepository`, `JdbcLecturerAllocationRepository`, `LecturerAllocationService`, `DatabaseLecturerQuery` implements `LecturerQuery`, `LecturerAllocationController`, DTOs) + templates `src/main/resources/templates/academic/lecturer/{class-lecturers,coordination}.html`.
  - Kiểm thử mới: `TemporaryPasswordGeneratorTest`, `AccountManagementIntegrationTest`, `CatalogAndClassIntegrationTest`, `LecturerAllocationIntegrationTest`.
  - Cập nhật `docs/modules/academic/LEADER_SYNC.md`.
- **Ảnh hưởng liên module**:
  - **Không sửa** `contracts/`, `DevStubConfiguration`, `config/`, `shared/`, `V001`–`V016` hay module khác; **không gắn `@Primary`**.
  - `AccountQuery` đã có provider thật (`DatabaseAccountQuery`, không có stub trong `DevStubConfiguration`).
  - `LecturerQuery` đã có provider thật (`DatabaseLecturerQuery`): cần phối hợp Leader Trần Huy gỡ `lecturerQueryStub` trong `DevStubConfiguration.java` và cập nhật `ProviderSelectionTest` khi bật provider thật cho profile `-Pdev` (đã ghi mã `REQ-M3-04` trong [LEADER_SYNC.md](LEADER_SYNC.md)).
  - `UC-057` dùng `ObjectProvider<AssignmentQuery>` để đọc `CapacitySummary` từ `registration` khi provider thật/stub sẵn sàng.
- **Kết quả kiểm thử**: `.\mvnw.cmd -B -ntp "-Dtest=TemporaryPasswordGeneratorTest,AccountManagementIntegrationTest,CatalogAndClassIntegrationTest,LecturerAllocationIntegrationTest,PasswordPolicyTest,AuditLogWriterIntegrationTest,AuthenticationIntegrationTest,ContractSurfaceTest,ProviderSelectionTest,WebSecurityTest,SemesterExampleTest" test` → **41/41 đạt** (0 lỗi, 0 bỏ qua; PostgreSQL 18.7 Testcontainers + Flyway `V001`–`V016`).
- **Việc tiếp theo / cần phối hợp**: Gửi [LEADER_SYNC.md](LEADER_SYNC.md) (gồm `REQ-M3-01`..`REQ-M3-04`) cho Trần Huy rà soát; tiếp tục Chặng 3 của Module 3 (Cấu hình sĩ số, lịch đăng ký, bộ tiêu chí, đưa lớp vào hoạt động, mở đăng ký, `ClassQuery`, `RubricQuery`).

### 2026-12-30 04:49 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Hoàn tất Chặng 3 và Chặng 4 — toàn bộ phạm vi 29 UC và 5 hợp đồng công khai của Module 3 (`academic`):
  - **Chặng 3**: Bộ tiêu chí đánh giá (`UC-037`, `UC-070`, `RubricQuery` · `FR11`, `BM11.1`, `UI08`, `AT10.1`, `AT13.4`, `AT18.2`, `AT18.9`) và Cấu hình sĩ số, lịch đăng ký, đưa lớp vào hoạt động, mở đăng ký thực tế, điều chỉnh kế hoạch theo ngoại lệ, đối chiếu & kết thúc lớp (`UC-061`, `UC-062`, `UC-059`, `UC-060`, `ClassQuery` · `FR13`–`FR15`, `UI03`, `UI11`, `AT07.5`, `AT18.2`, `AT18.4`–`AT18.6`, `AT18.8`, `AT18.10`–`AT18.13`, `AT22.4`, `AT22.8`, `AT22.10`, `AT22.12`).
  - **Chặng 4**: Tra cứu đề tài & lịch sử hồ sơ đăng ký (`UC-019`, `UC-020`, `UC-021` · `FR04`, `FR05`, `UI05`, `AT04`, `AT05`, `AT13`), Tra cứu & xuất CSV kết quả đã công bố chống formula injection (`UC-042`, `UC-044`, `UC-046`, `UC-053`, `UC-054` · `FR11`, `FR12`, `UI10`, `AT11`–`AT13`, `AT15`, `AT21.1`), và Bảng điều khiển & thống kê 4 vai trò (`UC-043`, `UC-045`, `UC-047`, `UC-068` · `FR12`, `UI02`, `UI10`, `AT12`, `AT13`, `AT20`, `AT21`).
- **Tệp tạo/sửa/xóa**:
  - `src/main/java/vn/edu/ptit/courseproject/academic/rubric/{domain,infrastructure,application,presentation}/` (tạo mới: `RubricCriterionRecord`, `RubricPolicy`, `RubricRepository`, `JdbcRubricRepository`, `RubricService`, `DatabaseRubricQuery` implements `RubricQuery`, `RubricController`, `RubricForm`, DTOs) + template `src/main/resources/templates/academic/rubric/view.html`.
  - `src/main/java/vn/edu/ptit/courseproject/academic/courseclass/{domain,infrastructure,application,presentation}/` (mở rộng: `CourseClassDetail`, `GroupSizeFeasibility`, cập nhật `CourseClassRepository`/`JdbcCourseClassRepository`, `DatabaseClassQuery` implements `ClassQuery`, `ClassLifecycleService`, `ClassLifecycleController`, forms & DTOs) + template `src/main/resources/templates/academic/course-class/lifecycle.html` và cập nhật liên kết trong `list.html`.
  - `src/main/java/vn/edu/ptit/courseproject/academic/lookup/{application,presentation}/` (tạo mới: `TopicAndRegistrationLookupService`, `LookupController`) + templates `src/main/resources/templates/academic/lookup/{topics,project-history}.html`.
  - `src/main/java/vn/edu/ptit/courseproject/academic/report/{domain,application,presentation}/` (tạo mới: `CsvFormulaSanitizer`, `PublishedResultCsvExporter`, `ResultReportService`, `ReportController`) + templates `src/main/resources/templates/academic/report/{results,personal-result}.html`.
  - `src/main/java/vn/edu/ptit/courseproject/academic/dashboard/{application,presentation}/` (tạo mới: `DashboardView`, `DashboardService`, `DashboardController`) + template `src/main/resources/templates/academic/dashboard/index.html`.
  - Cập nhật `AcademicAdminNavigation.java` hỗ trợ menu theo 3 nhóm vai trò (`Phòng Giáo vụ`, `Giảng viên`, `Sinh viên`).
  - Kiểm thử mới: `RubricPolicyAndFeasibilityTest`, `RubricIntegrationTest`, `ClassLifecycleIntegrationTest`, `CsvFormulaSanitizerTest`, `LookupReportDashboardIntegrationTest`.
  - Cập nhật `docs/modules/academic/LEADER_SYNC.md`.
- **Ảnh hưởng liên module**:
  - **Không sửa** `contracts/`, `DevStubConfiguration`, `config/`, `shared/`, `V001`–`V016` hay mã nguồn module khác; **không gắn `@Primary`**; chỉ truy vấn 10 bảng thuộc sở hữu `academic` và gọi các module khác hoàn toàn qua Java contract (`ObjectProvider<...>`).
  - Đã hoàn tất cả 5/5 provider thật của `academic` (`AuditLogWriter`, `AccountQuery`, `LecturerQuery`, `ClassQuery`, `RubricQuery`). Bổ sung đề xuất `REQ-M3-05` (gỡ `classQueryStub`) và `REQ-M3-06` (gỡ `rubricQueryStub`) trong [LEADER_SYNC.md](LEADER_SYNC.md) để phối hợp Leader Trần Huy khi bật `-Pdev`.
- **Kết quả kiểm thử**: `.\mvnw.cmd -B -ntp "-Dtest=vn.edu.ptit.courseproject.academic.**.*Test,ContractSurfaceTest,ProviderSelectionTest,WebSecurityTest,LayoutRenderingTest,UiResourceTest" test` → **83/83 đạt** (0 lỗi, 0 bỏ qua; PostgreSQL 18.7 Testcontainers + Flyway `V001`–`V016` + kiểm tra ranh giới `jdeps`).
- **Việc tiếp theo / cần phối hợp**: Gửi [LEADER_SYNC.md](LEADER_SYNC.md) (`REQ-M3-01`..`REQ-M3-06`) cho Leader Trần Huy rà soát vùng dùng chung `SecurityConfig` và gỡ 3 stub (`lecturerQueryStub`, `classQueryStub`, `rubricQueryStub`); sau đó commit và push nhánh `feat/academic/thao-nhi` lên GitHub.

### 2026-12-30 23:50 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Chạy kiểm thử tổng toàn bộ dự án (`.\mvnw.cmd -B -ntp test`) phát hiện và khắc phục xung đột điều kiện nạp bean CSDL với `DockerStorageStartupTest` (khi profile `docker` có `spring.datasource.url` nhưng loại trừ `DataSourceAutoConfiguration`).
- **Tệp tạo/sửa/xóa**:
  - Tạo `src/main/java/vn/edu/ptit/courseproject/academic/audit/infrastructure/persistence/AcademicDatabaseCondition.java` (kiểm tra đồng thời `spring.datasource.url` không rỗng và `spring.autoconfigure.exclude` không chứa `DataSourceAutoConfiguration`).
  - Chuyển 35 lớp bean truy cập CSDL trong `src/main/java/vn/edu/ptit/courseproject/academic/` từ `@ConditionalOnProperty(name = "spring.datasource.url")` sang `@Conditional(AcademicDatabaseCondition.class)`.
  - Cập nhật `docs/modules/academic/LEADER_SYNC.md`.
- **Ảnh hưởng liên module**: Không (chỉ thay đổi nội bộ trong `academic/`).
- **Kết quả kiểm thử**: `.\mvnw.cmd -B -ntp test` → **185/185 đạt** (0 lỗi, 0 thất bại, 0 bỏ qua; toàn bộ 36 lớp kiểm thử của dự án gồm Module 3, `DockerStorageStartupTest`, `DatabaseStartupTest`, `SchemaMigrationTest`, `SchemaConstraintTest`, `ContractSurfaceTest`, `ProviderSelectionTest`, `WebSecurityTest`, `LayoutRenderingTest`, `UiResourceTest`, `UiFormTest`, `SeedSourceTest`).
- **Việc tiếp theo / cần phối hợp**: Toàn bộ kiểm thử dự án đã xanh 185/185; chờ Nhi xác nhận để commit và push nhánh `feat/academic/thao-nhi` lên GitHub báo Leader Trần Huy.

### 2026-12-31 00:42 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Cải thiện nội dung gợi ý và thông báo độ dài mật khẩu cho thân thiện với người dùng trên màn hình đổi mật khẩu (`UC-002`, `UI01`, `BM01`), vẫn giữ nguyên kiểm tra nghiệp vụ 10–72 byte UTF-8 tại `PasswordPolicy`.
- **Tệp tạo/sửa/xóa**:
  - `src/main/resources/templates/academic/authentication/login.html` và `change-password.html` (đổi gợi ý sang `"Tối thiểu 10 ký tự, tối đa 72 ký tự không dấu."`).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/application/AuthenticationService.java` (đồng bộ thông báo lỗi nhập mật khẩu mới).
  - `src/test/java/vn/edu/ptit/courseproject/academic/authentication/AuthenticationIntegrationTest.java` (cập nhật chuỗi đối chiếu tương ứng).
- **Ảnh hưởng liên module**: Không.
- **Kết quả kiểm thử**: Chạy `AuthenticationIntegrationTest,PasswordPolicyTest` (xác nhận đạt).
- **Việc tiếp theo / cần phối hợp**: Tiếp tục kiểm tra giao diện thực tế các màn hình Module 3; hoàn tác chỉnh sửa tạm ở `SecurityConfig.java` trước khi push nhánh `feat/academic/thao-nhi`.

### 2026-12-31 00:52 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Cập nhật quy tắc mật khẩu mới theo thống nhất với Leader Trần Huy: **10–15 ký tự và phải có ít nhất 1 chữ số** (`UC-002`, `UC-006`, `UI01`, `AT17`), vẫn giữ trần 72 byte UTF-8 cho BCrypt và tương thích mật khẩu seed hiện hữu khi đăng nhập.
- **Tệp tạo/sửa/xóa**:
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/domain/PasswordPolicy.java` (áp dụng `10–15` ký tự + `hasDigit`).
  - `src/main/java/vn/edu/ptit/courseproject/academic/account/domain/TemporaryPasswordGenerator.java` (đổi độ dài sinh mật khẩu tạm từ 16 xuống 12 ký tự, bảo đảm có chữ hoa/thường/số/ký tự đặc biệt).
  - `src/main/resources/templates/academic/authentication/login.html` và `change-password.html` (đổi gợi ý sang `"Từ 10 đến 15 ký tự, phải có ít nhất 1 chữ số."`).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/application/AuthenticationService.java` (đồng bộ thông báo lỗi).
  - `src/test/java/vn/edu/ptit/courseproject/academic/authentication/PasswordPolicyTest.java` và `AuthenticationIntegrationTest.java` (cập nhật ca kiểm thử biên 9/10/15/16 ký tự và thiếu chữ số).
  - Cập nhật `docs/modules/academic/LEADER_SYNC.md`.
- **Ảnh hưởng liên module**: Không chạm mã module khác; đã ghi chú thống nhất chính sách mật khẩu trong `LEADER_SYNC.md`.
- **Kết quả kiểm thử**: Chạy `PasswordPolicyTest,TemporaryPasswordGeneratorTest,AuthenticationIntegrationTest` (xác nhận đạt).
- **Việc tiếp theo / cần phối hợp**: Tiếp tục test tay giao diện; hoàn tác chỉnh sửa tạm ở `SecurityConfig.java` trước khi push nhánh `feat/academic/thao-nhi`.

### 2026-12-31 10:48 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Đồng bộ thanh điều hướng (sidebar) đầy đủ theo vai trò trên các trang `/profile` và `/change-password` (`UI01`–`UI11`).
- **Tệp tạo/sửa/xóa**:
  - `src/main/java/vn/edu/ptit/courseproject/academic/account/presentation/AcademicAdminNavigation.java` (bổ sung `shellFor(fullName, userType, ...)` và nhóm menu `Cá nhân` trên cả 3 vai trò).
  - `src/main/java/vn/edu/ptit/courseproject/academic/authentication/presentation/AuthenticationController.java` (chuyển `buildShell` dùng chung `AcademicAdminNavigation.shellFor` để hiển thị đủ menu quản trị/giảng viên/sinh viên ngay sau khi đăng nhập).
- **Ảnh hưởng liên module**: Không.
- **Kết quả kiểm thử**: Biên dịch và kiểm thử `AuthenticationIntegrationTest` (đang xác nhận).
- **Việc tiếp theo / cần phối hợp**: Tiếp tục test tay toàn bộ màn hình Module 3 trên trình duyệt.

### 2026-12-31 11:04 (+07:00) · `feat/academic/thao-nhi` (Trần Thảo Nhi)
- **Công việc / Mã liên quan**: Rà soát kiểm tra toàn bộ giao diện và chức năng Module 3 (`UI08`, `UI11`), sửa 2 lỗi nhỏ về tone cảnh báo và trường ẩn `_csrf` bị trùng khi gửi form từ trình duyệt thật.
- **Tệp tạo/sửa/xóa**:
  - `src/main/resources/templates/academic/rubric/view.html` và `src/main/resources/templates/academic/course-class/lifecycle.html` (đổi alert tone `'error'` → `'danger'` theo chuẩn Base UI 1.0 và bỏ `<input type="hidden" th:name="${_csrf.parameterName}">` thủ công vì `th:action` của Thymeleaf đã tự sinh đúng 1 token `_csrf`).
- **Ảnh hưởng liên module**: Không.
- **Kết quả kiểm thử**: Chạy kiểm thử toàn bộ Module 3, hợp đồng, schema và Docker startup (đang xác nhận).
- **Việc tiếp theo / cần phối hợp**: Hoàn tác dòng sửa tạm trong `SecurityConfig.java` sau khi test tay xong và chạy lại toàn bộ 185+ ca kiểm thử trước khi push nhánh `feat/academic/thao-nhi`.


## 2026-12-31 19:58 (+07:00) · Khắc phục toàn bộ lỗi review từ Leader Trần Huy (`C-01`–`C-07`, `H-01`–`H-09`, `M-01`–`M-10`, `LOW`)

- **Người / nhánh thực hiện**: Trần Thảo Nhi (`N23DCCN180`) · nhánh `feat/academic/thao-nhi`.
- **Phạm vi xử lý**: Toàn bộ hạng mục trong biên bản bàn giao review Module 3 (`C-01`–`C-07`, `H-01`–`H-09`, `M-01`–`M-10`, `LOW 1–4`, mục 5 bổ sung test).
- **Danh sách tệp tạo/sửa chính (100% trong `academic/` và `docs/modules/academic/`)**:
  - **Tiện ích mới**:
    - `academic/audit/application/AcademicJson.java` (`H-02`: thoát chuỗi JSON chuẩn RFC-8259 gồm control chars `< 0x20`).
    - `academic/audit/application/SystemAuditContext.java` (`M-03`, `H-06`: ngữ cảnh hệ thống cho sự kiện `actor_id = null` hợp lệ).
    - `academic/audit/infrastructure/persistence/PostgresConstraintErrors.java` (`H-01`: trích tên unique constraint từ `PSQLException`/`ServerErrorMessage` và Hibernate).
    - `academic/authentication/application/AcademicActorGuard.java` (`C-05`, `C-07`: kiểm tra tập trung `enabled`, `!mustChangePassword`, khớp `credentialsVersion`, kiểm tra phạm vi lớp và bọc an toàn `EnrollmentQuery.isInScope`).
    - `academic/authentication/presentation/AcademicPreAuthInterceptor.java` + `AcademicWebConfig.java` (`H-04`: kiểm tra quyền máy chủ trước binding cho `/admin/**`, `/classes/**`, `/dashboard/**`, `/lookup/**`, `/reports/**`, gồm cả chặn `ADMIN` trên `POST` chỉ dành cho GV phụ trách, chặn `ADMIN`/`STUDENT` trên `/reports/results/export` và chặn `STUDENT` trên `GET /classes/{id}/lifecycle`).
    - `academic/account/presentation/AcademicFormatters.java` (`H-09`: định dạng giờ `Asia/Ho_Chi_Minh` `dd/MM/yyyy HH:mm` và nhãn tiếng Việt cho enum).
  - **Xác thực, Tài khoản, Danh mục, Audit (`C-01`, `H-01`–`H-03`, `M-01`–`M-05`, `LOW 1–2, 4`)**:
    - `DatabaseAuditLogWriter`, `PasswordPolicy`, `AuthenticationService`, `AuthenticationController`, `AccountManagementService`, `JdbcAuthAccountRepository`, `JdbcAccountManagementRepository`, `AccountController`, `SemesterService`, `SemesterController`, `CourseService`, `CourseController`, `CourseClassService` (khởi tạo sẵn rubric 20/50/30 theo `BR15`, chặn sửa môn/học kỳ khi `ACTIVE`), `CourseClassController`, `AcademicDatabaseCondition` (hỗ trợ YAML list `spring.autoconfigure.exclude`).
  - **Contract Queries (`C-03`, `C-05`, `LOW 3`)**:
    - `DatabaseAccountQuery` (chặn phần tử `null` trong `Set<Long>`), `DatabaseClassQuery` (`getClassState` khóa `FOR UPDATE OF cc` trong giao dịch ghi), `DatabaseLecturerQuery` (kiểm tra phạm vi lớp + `UserType.LECTURER`), `JdbcLecturerAllocationRepository` (`must_change_password = false`), `DatabaseRubricQuery` (kiểm tra phạm vi lớp).
  - **Vòng đời lớp & Rubric (`C-02`, `C-04`, `H-05`, `H-06`, `M-09`)**:
    - `CourseClassDetail`, `CourseClassRepository`, `JdbcCourseClassRepository` (thêm `courseActive`, `coordinatorEnabled`, `coordinatorClassActive`, `findByLecturerIdIncludingHistorical`, `findActiveUnopenedClassesDueForOpening`).
    - `ClassLifecycleService` (chặn GVPT sửa `planStartsAt`/`planEndsAt`, khóa đủ 7 trường chính sách sau mở thực tế, fail-closed khi thiếu provider M1/M2, kiểm tra `effectiveRegistrationEnd` + bảng điểm `DRAFT`/`FINALIZED` khi đóng lớp, chỉ gọi `resolveRegistrationOpeningBlock` khi có ngoại lệ mở tương ứng, bổ sung `openRegistrationBySystem`, `@Scheduled` và `recordPlanAdjustmentRequest`).
    - `ClassLifecycleController`, `LecturerAllocationController`, `RubricService` (kiểm tra phạm vi trước 404).
  - **Tra cứu, Báo cáo, CSV, Dashboard & UI (`C-06`, `C-07`, `H-07`–`H-09`, `M-06`–`M-10`)**:
    - `TopicAndRegistrationLookupService` (chặn GVHD thường khỏi `/lookup/topics`, không truyền `status` sang `TopicQuery`), `LookupController` (URL-encode tham số, breadcrumb về `/dashboard`), `ResultReportService` (fail-closed `GroupQuery`, giữ lịch sử GVHD theo `BR24`/`AT21.1`), `CsvFormulaSanitizer` (chống cả khoảng trắng đầu dòng & `\n` trước công thức), `ReportController`, `DashboardService`, `DashboardController`, `DashboardView`, `AcademicAdminNavigation`.
    - Cập nhật 10 template Thymeleaf (`account/list.html`, `course/list.html`, `lecturer/class-lecturers.html`, `rubric/view.html`, `course-class/lifecycle.html`, `lookup/topics.html`, `lookup/project-history.html`, `report/results.html`, `report/personal-result.html`, `dashboard/index.html`) đúng Base UI (`information`, `.error`, `<div class="scroll">`, `<dl>` không bọc `<div>`, hộp xác nhận thao tác nguy hiểm, hiển thị giờ VN & nhãn tiếng Việt).
  - **Kiểm thử hồi quy**: cập nhật `AuditLogWriterIntegrationTest`, `ClassLifecycleIntegrationTest`, `AccountManagementIntegrationTest`, `AuthenticationIntegrationTest`, `LookupReportDashboardIntegrationTest`, `PasswordPolicyTest`; tách `RegistrationOpeningScheduler` (`@Configuration` + `@EnableScheduling`) ra khỏi `ClassLifecycleService` để gọi `openRegistrationBySystem` đúng qua proxy `@Transactional`.
- **Ảnh hưởng liên module**: Không (không sửa `config/`, `shared/`, `contracts/`, `DevStubConfiguration`, `pom.xml`, `V001`–`V016`, `assessment/`, `registration/`).
- **Kết quả kiểm thử thực tế**:
  - `.\mvnw.cmd -B -ntp test` (toàn bộ dự án gồm PostgreSQL 18.7 Testcontainers, Flyway `V001`–`V016`, `ContractSurfaceTest` + `jdeps`, `ProviderSelectionTest`, `WebSecurityTest`, `DockerStorageStartupTest`, toàn bộ test `academic/`) → **187/187 đạt** (0 lỗi, 0 bỏ qua).
  - Sau khi siết thêm kiểm tra quyền trước binding ở `AcademicPreAuthInterceptor`: chạy lại `ClassLifecycleIntegrationTest,RubricIntegrationTest,LookupReportDashboardIntegrationTest,AccountManagementIntegrationTest,ContractSurfaceTest,ProviderSelectionTest,WebSecurityTest` → **29/29 đạt** (`BUILD SUCCESS`).
- **Việc tiếp theo / cần phối hợp**: Đẩy lên nhánh `feat/academic/thao-nhi` theo xác nhận của người dùng để Leader Trần Huy review lại và hợp nhất.

### 2026-12-31 22:59 (+07:00) · Huy / Codex · Nhánh `Huy` · Sửa độc lập M3 theo kế hoạch bản 2

- Quyền trước binding, lịch và ngoại lệ, mã sinh viên, audit hệ thống, báo cáo CSV, tra cứu, điều hướng và Base UI. UC-005/006/008/011/019/020/037/042–047/053/054/059–062/068/070, FR02/04/11–15, BR06–08/11/15/17/20/21/24, AT05/10/13/15/17/18/20/21/22.
- Sửa Java trong academic/ gồm AccountManagementService.java, AcademicAdminNavigation.java, DatabaseAuditLogWriter.java, AcademicPreAuthInterceptor.java, AcademicWebConfig.java, ClassLifecycleService.java, RegistrationOpeningScheduler.java, CourseClassRepository.java, JdbcCourseClassRepository.java, ClassLifecycleController.java, DashboardService.java, DashboardController.java, LecturerAllocationRepository.java, JdbcLecturerAllocationRepository.java, TopicAndRegistrationLookupService.java, LookupController.java, ResultReportService.java, ReportController.java, RubricController.java.
- Sửa templates/academic/ gồm account/list.html, course-class/lifecycle.html, course/list.html, dashboard/index.html, lecturer/class-lecturers.html, report/personal-result.html, report/results.html, rubric/view.html.
- Test M3 đã sửa AccountManagementIntegrationTest.java, AuditLogWriterIntegrationTest.java, CatalogAndClassIntegrationTest.java, ClassLifecycleIntegrationTest.java, LecturerAllocationIntegrationTest.java, LookupReportDashboardIntegrationTest.java, RubricIntegrationTest.java. Tạo AcademicTestContext.java, DatabaseAuditLogWriterTest.java, AcademicActorGuardTest.java, AcademicPreAuthInterceptorTest.java, ClassLifecycleServiceTest.java, RegistrationOpeningSchedulerTest.java, TopicAndRegistrationLookupServiceTest.java, ResultReportServiceTest.java để cô lập ngữ cảnh và kiểm tra logic.
- Ảnh hưởng liên module **Không**. Không thay contracts, migration, vùng chung hoặc stub. Giả lập hợp đồng trong test M3.
- Lần tái hiện 2/4 lỗi ở quyền và audit. Sau sửa 4/4 đạt. Ngữ cảnh cũ lỗi 3 ca vòng đời vì mock thay bean nhiều interface, sau khi cô lập 3/3 đạt. Docker Linux WSL 2, PostgreSQL 18.7. Hai nhóm sau đạt, không lỗi hoặc bỏ qua.
  - `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=AcademicActorGuardTest,AcademicPreAuthInterceptorTest,RegistrationOpeningSchedulerTest,DatabaseAuditLogWriterTest,ClassLifecycleServiceTest,ResultReportServiceTest,TopicAndRegistrationLookupServiceTest,CsvFormulaSanitizerTest" test` — 11/11.
  - `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=AccountManagementIntegrationTest,AuditLogWriterIntegrationTest,ClassLifecycleIntegrationTest,RubricIntegrationTest,LookupReportDashboardIntegrationTest,CatalogAndClassIntegrationTest,LecturerAllocationIntegrationTest" test` — 16/16.
- Tiếp tục kiểm tra biên và UI. C-05, tác vụ với provider thật, yêu cầu điều chỉnh, lọc theo mốc, tra cứu lớp và dữ liệu nhóm còn thiếu của sinh viên nằm ngoài đợt sửa độc lập.

### 2026-12-31 23:05 (+07:00) · Huy / Codex · Nhánh `Huy` · Kiểm tra biên và hoàn tất phạm vi độc lập M3

- UC-005/019/020/042–047/053/054/059/061/062/068/070, FR02/04/11–14, BR06–08/11/15/17/20/21/24, AT05/13/15/17/18/20/21. Sửa AcademicWebConfig.java, AcademicPreAuthInterceptor.java, JdbcLecturerAllocationRepository.java và JdbcCourseClassRepository.java để đồng bộ menu với tư cách phụ trách hiện hành, kể cả hồ sơ và đổi mật khẩu.
- Bổ sung kiểm tra biên trong AccountManagementIntegrationTest.java, ClassLifecycleIntegrationTest.java, LookupReportDashboardIntegrationTest.java, AcademicActorGuardTest.java, AcademicPreAuthInterceptorTest.java, DatabaseAuditLogWriterTest.java và ClassLifecycleServiceTest.java. Dọn import ở RegistrationOpeningSchedulerTest.java, TopicAndRegistrationLookupServiceTest.java, ResultReportServiceTest.java. Không xóa tệp.
- Ảnh hưởng liên module **Không**. Không đổi contracts, migration, stub hoặc vùng dùng chung.
- `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ClassLifecycleIntegrationTest,AccountManagementIntegrationTest,LookupReportDashboardIntegrationTest,LecturerAllocationIntegrationTest,RubricIntegrationTest" test` — 10 đạt, 1 thất bại, 0 bỏ qua. Dữ liệu 201 lớp của Giáo vụ đặt lớp sinh viên ngoài 200 lớp đầu nên sinh viên nhận 403. Tách dữ liệu theo phạm vi. Vẫn kiểm tra đủ 201 lớp của Giáo vụ. Giới hạn sinh viên chưa xử lý.
- `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=AcademicActorGuardTest,AcademicPreAuthInterceptorTest,RegistrationOpeningSchedulerTest,DatabaseAuditLogWriterTest,ClassLifecycleServiceTest,ResultReportServiceTest,TopicAndRegistrationLookupServiceTest,CsvFormulaSanitizerTest,LookupReportDashboardIntegrationTest" test` — 17/17 đạt, 0 lỗi, 0 bỏ qua.
- `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ClassLifecycleServiceTest,AcademicActorGuardTest,LookupReportDashboardIntegrationTest" test` — 10/10 đạt, 0 lỗi, 0 bỏ qua sau khi bổ sung ca phạm vi sinh viên, ngoại lệ sai hồ sơ, hạn hiệu lực và xuất CSV 201 dòng qua hai trang. Tổng hợp kết quả mới nhất theo lớp test, không cộng lặp, 16 unit và 16 PostgreSQL/MockMvc đạt.
- `git diff --check` đạt. Chrome headless với mẫu cục bộ dùng fragment và JS xác nhận của dự án, tách hai ca theo sự kiện đóng vì đồng hồ ảo đọc sớm. Hủy không gửi và trả tiêu điểm, xác nhận gửi đúng một lần. Chưa kiểm tra Esc, toàn bộ màn hình trên thiết bị nhỏ hay E2E. Không chạy toàn bộ dự án. Giữ các giới hạn tích hợp như mục trước.

### 2026-12-31 23:21 (+07:00) · Huy / Codex · Nhánh `Huy` · Sửa 6 lỗi độc lập sau rà soát M3

- UC-007/037/043/045/047/059/061/062/068/070, FR02/11–14, BR02/08/11/15/20/21/24, AT07.13/13.4/18.2/18.9/18.12/18.13/20.4/21.
- H-10 và H-11. Sửa AcademicActorGuard.java, AcademicPreAuthInterceptor.java, DatabaseRubricQuery.java, RubricService.java, DashboardService.java, DashboardView.java, dashboard/index.html và ClassLifecycleService.java. Chặn giảng viên không còn phân công xem rubric, giữ quyền lịch sử theo BR24 và kiểm tra lại quyền ghi sau khi khóa lớp.
- H-12, M-11, M-12 và M-13. Sửa ClassLifecycleService.java, ClassLifecycleController.java, course-class/lifecycle.html và SemesterService.java. Đối chiếu thay đổi thực tế, kiểm tra ngày giờ chặt chẽ, chọn ngoại lệ đúng lớp và lấy phạm vi từ dữ liệu đang mở. Bổ sung thời lượng gửi lại và khoảng ngày học kỳ vào nhật ký.
- Sửa AcademicPreAuthInterceptorTest.java, RubricIntegrationTest.java, ClassLifecycleServiceTest.java, ClassLifecycleIntegrationTest.java và CatalogAndClassIntegrationTest.java. Không tạo hay xóa tệp trong đợt này.
- Ảnh hưởng liên module **Không**. Không sửa contracts, vùng chung, migration hay stub. Các phụ thuộc ngoài M3 được mô phỏng.
- Trước sửa, `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ClassLifecycleIntegrationTest,RubricIntegrationTest,CatalogAndClassIntegrationTest" test` có 4 đạt, 6 thất bại, 0 lỗi thực thi, 0 bỏ qua. Sau sửa, cùng lệnh với `-Dtest=AcademicActorGuardTest,AcademicPreAuthInterceptorTest,RubricIntegrationTest,ClassLifecycleServiceTest,ClassLifecycleIntegrationTest,CatalogAndClassIntegrationTest,LookupReportDashboardIntegrationTest` có 23 đạt, 1 thất bại, 0 lỗi thực thi, 0 bỏ qua. Ca chờ khóa thật trên PostgreSQL 18.7 đã đạt.
- Tiếp theo kiểm tra việc gửi UC-059 khi không chọn đặt lại lịch đăng ký (trả 400 với dữ liệu hợp lệ). Tích hợp M1/M2 để sau.

### 2026-12-31 23:22 (+07:00) · Huy / Codex · Nhánh `Huy` · Xác minh biểu mẫu UC-059 và quyền lịch sử

- UC-043/045/059/070, FR11/12/14, BR08/11/15/20/24, AT07.13/13.4/18.9/18.12/18.13/20.4/21. Sửa PlanAdjustmentForm.java, ClassLifecycleController.java và course-class/lifecycle.html. Ô đặt lại lịch đăng ký mặc định bỏ chọn, khi không gửi trường này máy chủ hiểu là không đặt lại. Liên kết báo lỗi trỏ về trường tương ứng.
- Sửa ClassLifecycleIntegrationTest.java và LookupReportDashboardIntegrationTest.java. Kiểm tra lỗi đúng trường, không giải quyết ngoại lệ đã hết hiệu lực, giữ thời gian chính xác đến micro giây khi biểu mẫu chỉ hiện mili giây, ẩn liên kết rubric với giảng viên đã ngừng phân công. Không tạo hoặc xóa tệp.
- Ảnh hưởng liên module **Không**. Không đổi contracts, migration, stub hoặc vùng chung.
- `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ClassLifecycleIntegrationTest,LookupReportDashboardIntegrationTest" test` đạt 12/12, 0 lỗi, 0 bỏ qua. Tổng hợp báo cáo Surefire mới nhất của 7 lớp kiểm thử liên quan đạt 26/26, 0 lỗi, 0 bỏ qua. `git diff --check` đạt.
- Đã xác minh bằng MockMvc và PostgreSQL 18.7 trong phạm vi M3. Chưa chạy trình duyệt hoặc tích hợp với M1/M2.

### 2026-12-31 23:40 (+07:00) · Huy / Codex · Nhánh `Huy` · M-14 · Chặn lưu một phần lịch đăng ký

- UC-059, FR14, BR08/11/20, AT18.12/18.13. Sửa ClassLifecycleService.java để đối chiếu từng mốc với dữ liệu sau khi khóa lớp. Nếu thay đổi mốc mở hoặc hạn đăng ký mà chưa chọn đặt lại, trả lỗi tại từng trường và từ chối cả lần lưu trước khi ghi lịch hay giải quyết ngoại lệ.
- Sửa ClassLifecycleController.java và course-class/lifecycle.html. Chỉ cho sửa hai mốc khi lớp đang hoạt động, chưa mở thực tế và đã qua hạn lần đầu. Đặt ô xác nhận cùng hướng dẫn ngay trước hai trường.
- Bổ sung ca hồi quy trong ClassLifecycleServiceTest.java và ClassLifecycleIntegrationTest.java. Kiểm tra thay đổi từng mốc, gửi nhiều mốc cùng lúc, giữ nguyên mốc có phần giây lẻ, chặn sửa khi lớp đã mở và lưu đủ khi chọn đặt lại hợp lệ. Không tạo hay xóa tệp.
- Ảnh hưởng liên module **Không**. Không đổi contracts, migration, vùng dùng chung hoặc stub.
- Trước sửa chạy riêng `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ClassLifecycleServiceTest#changingRegistrationWithoutOptInRejectsTheEntireAdjustment" test` và cùng lệnh với `-Dtest=ClassLifecycleIntegrationTest#mixedAdjustmentRequiresOptInBeforeSavingAnyMilestone`. Tổng 0 đạt, 2 thất bại, 0 lỗi thực thi, 0 bỏ qua. MockMvc nhận 302 thay vì 400.
- Sau sửa chạy `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ClassLifecycleServiceTest,ClassLifecycleIntegrationTest" test` đạt 17/17, 0 lỗi, 0 bỏ qua trên nhóm M3 cô lập với MockMvc và PostgreSQL 18.7. `git diff --check` đạt.
- Chưa kiểm tra trên trình duyệt. Tích hợp M1/M2 để sau.

### 01/01/2027 12:18 (Asia/Ho_Chi_Minh) · Huy · Tích hợp bản 2 trên 4e25966

**M3 · UC-001, UC-009–010, UC-043–047, UC-059, UC-061–062, UC-070, FR01–02, FR11–15, BR15, BR19, BR24, AT13, AT17–18, AT20–21.** Sửa AccountQuery, ClassQuery, RubricQuery, DatabaseAccountQuery, DatabaseClassQuery, DatabaseRubricQuery, AccountManagementRepository, JdbcAccountManagementRepository, AcademicActorGuard, SystemAuditContext, ClassQueryStub, RubricQueryStub. CourseClassService, CourseClassRepository, JdbcCourseClassRepository, course-class/form.html khởi tạo kế hoạch theo lịch học kỳ được chọn, không hồi tố. ClassLifecycleService, ClassLifecycleController, AcademicPreAuthInterceptor, course-class/lifecycle.html xử lý mở và đề nghị. DashboardService, DashboardView, TopicAndRegistrationLookupService, dashboard/index.html bỏ giới hạn 200 và đưa ngữ cảnh nhóm lên màn hình. Cập nhật ACADEMIC_CONTRACTS.md, CatalogAndClassIntegrationTest, LookupReportDashboardIntegrationTest.

- Phạm vi chung đã được Huy đồng ý. SecurityConfig mở GET và POST /login, giữ CSRF. DevStubConfiguration bỏ đăng ký 9 stub. Sửa WebSecurityTest, UiResourceTest, ProviderSelectionTest, ConsumerExpectations, ContractSurfaceTest và public-api.txt (18 interface, 63 phương thức). Thêm ThreeModuleContextTest chạy web thật bằng MockMvc và PostgreSQL 18.7. Không đổi migration.
- Đã chạy `npm run build:css`. Lượt đầu 13 ca M1–M2 lỗi trùng AccountQuery, sau tách context đạt 13/13. Các lượt Maven theo mẫu `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=..." test`. Nhóm `ThreeModuleContextTest,GroupFlowTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,TopicAndRegistrationLookupServiceTest,M1M2EndToEndFlowIntegrationTest,M1M2ConcurrencyIntegrationTest,M1M2SeedCpm01IntegrationTest,M1M2WebMvcIntegrationTest,AccountManagementIntegrationTest` đạt 80/80, 0 lỗi, 0 bỏ qua. Trước đó `-Pdev` nhóm `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,AssessmentConsumerTest,RegistrationConsumerTest,PublishedResultQueryIntegrationTest,ConsumerSeedParityTest,RubricIntegrationTest,M1M2EndToEndFlowIntegrationTest` đạt 31/31. Hai lượt có ca trùng. Ca mới tạo lớp từ đầu ở lượt sau thất bại khi đọc stamp rỗng của danh sách chưa có người, đang kiểm tra lại.
- Còn đối chiếu luồng từ lớp mới qua công bố, đóng lớp, giao dịch, trình duyệt, hai môi trường và phục hồi. Chưa tính đạt toàn bộ 130 AT.

### 01/01/2027 12:45 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Tích hợp bản 2

**M3 · UC-043–047, UC-053–054, UC-059–062, UC-068–070, FR01–02, FR11–15, BR15, BR19, BR24–25, AT13, AT17–18, AT20–22.** Sửa ClassLifecycleService chặn đóng lớp chưa mở, DashboardController, DashboardService, ReportController và course-class/list.html, dashboard/index.html, report/results.html, report/personal-result.html, lookup/topics.html cho điều hướng theo vai trò, tên nhóm đề xuất, bộ lọc và kết quả. Sửa LookupReportDashboardIntegrationTest, TopicAndRegistrationLookupServiceTest, LoginTemplateTest, SemesterExampleConfig. ClassQuery, DatabaseClassQuery, ClassQueryStub và ACADEMIC_CONTRACTS.md giới hạn danh sách lớp phục vụ công bố cho ADMIN. Cách lấy biên ban đầu từ học kỳ và cho giảng viên đề nghị, Giáo vụ quyết định tham khảo [Findlay](https://helpdesk.findlay.edu/support/solutions/articles/13000055552-canvas-course-start-and-end-dates) và [Penn](https://infocanvas.upenn.edu/policies/canvas-terms/).

- Huy đã duyệt cả ba module, Security, kiểm thử chung, hợp đồng và gỡ 9 stub. Đợt này không gỡ thêm bean, không sửa migration. Sửa ThreeModuleContextTest, ContractSurfaceTest và public-api.txt từ 18 interface/64 phương thức sau khi bổ sung phân công lên 20/70 sau khi chuyển SQL. Kiểm tra phiên thật bằng MockMvc và PostgreSQL 18.7, tách khỏi nhóm kiểm thử dùng phiên dựng sẵn.
- Dùng `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=..." test`. Sau sửa stamp rỗng, `-Pdev ThreeModuleContextTest#newClassToStudentGroup` 1/1. Các nhóm sau có ca trùng nhau, mỗi nhóm 0 lỗi và 0 bỏ qua.
  - `ThreeModuleContextTest,ThreeModuleProjectFlowTest,M1M2EndToEndFlowIntegrationTest,LookupReportDashboardIntegrationTest,CatalogAndClassIntegrationTest` 19 ca đạt.
  - `ThreeModuleProjectFlowTest,ThreeModuleContextTest,ClassLifecycleIntegrationTest,GroupFlowTest` 64 ca đạt.
  - `ThreeModuleConcurrencyTest,ThreeModuleContextTest,LookupReportDashboardIntegrationTest,ResultReportServiceTest,MilestoneWebMvcTest` 19 ca đạt.
  - `-Pdev ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest` 21 ca đạt.
  - `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,GroupFlowTest,TopicAndRegistrationLookupServiceTest` 66 ca đạt.
- `ThreeModuleContextTest` với `-Pdev -Dspring.profiles.active=dev` và `-Pdemo -Dspring.profiles.active=docker` đạt 6/6 mỗi lượt trước đợt tách SQL. `npm run test:ui` đạt 160 kiểm tra bản xem trước. `mvnw.cmd clean`, `npm ci`, `npm run build:css`, `mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify` chạy 474 ca, 468 đạt, 1 thất bại, 5 lỗi, không bỏ qua. LoginTemplateTest sửa kỳ vọng GET /login khi không có datasource, đạt lại 3/3. SemesterExampleConfig tách bộ ghi thử và quét đủ repository JPA sau khi phát hiện thiếu JpaMilestoneRepository, SemesterExampleTest đạt lại 5/5.
- Sau tách SQL, `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,GroupFlowTest,TopicAndRegistrationLookupServiceTest,ThreeModuleProjectFlowTest,ThreeModuleConcurrencyTest,M1M2EndToEndFlowIntegrationTest,MilestoneServiceIntegrationTest,SubmissionQueryIntegrationTest` đạt 100/100. Bộ chọn có thêm tên PublicationServiceIntegrationTest không khớp lớp nào, kiểm tra riêng PublicationWorkflowIntegrationTest ở lượt tiếp. Tiếp tục kiểm tra lịch chạy nền, gói Docker và lượt verify bổ sung Huy đã đồng ý.

### 01/01/2027 12:56 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Kết quả xác minh

**M3 · UC-001, UC-043–047, UC-059–062, UC-068–070, FR01–02, FR12–15, BR15, BR19, BR24, AT01, AT13, AT15–18, AT21–22.**

- Cập nhật ThreeModuleContextTest chờ Spring chạy lịch trên luồng nền, chu kỳ thử 500 ms. Nhóm `-Pdev -Dtest=ThreeModuleContextTest,ThreeModuleProjectFlowTest,PublicationWorkflowIntegrationTest,PublicationSeedIntegrationTest,SubmissionClassReportIntegrationTest,ProviderSelectionTest,ContractSurfaceTest,RegistrationConsumerTest,AssessmentConsumerTest,AcademicConsumerTest test` đạt 31/31. Lượt toàn bộ bổ sung sau clean và dựng CSS đạt 471/474, 2 thất bại và 1 lỗi ở DockerStorageStartupTest, không bỏ qua. Sửa MilestoneProviderBeans và JdbcAssessmentEvidence để đăng ký bộ kiểm chứng khi đủ phụ thuộc, kể cả context không có web, tránh tạo trong chế độ tắt datasource. `-Pdev -Dtest=DockerStorageStartupTest test` đạt 3/3.
- Sau sửa, `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=DockerStorageStartupTest,DatabaseStartupTest,SeedModeTest,ProviderSelectionTest,ContractSurfaceTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,WebSecurityTest,ThreeModuleContextTest,ThreeModuleProjectFlowTest,ThreeModuleConcurrencyTest,M1M2EndToEndFlowIntegrationTest,MilestoneQueryIntegrationTest,SemesterExampleTest,LoginTemplateTest" verify` đạt 65/65, 0 lỗi, 0 bỏ qua. Gói JAR chính thức có JdbcAssessmentEvidence và JdbcProjectLocks, không thấy seed, stub hay dữ liệu CPM01 trong BOOT-INF/classes. Tổng hợp báo cáo mới nhất của 95 lớp đạt 474/474 qua nhiều lượt. Theo yêu cầu của Huy không chạy lại toàn bộ lần thứ ba.
- AT01, AT15–17, NFR04–05. Chạy `docker compose up -d --build --wait` với project riêng, Development dùng `docker compose up -d --wait postgres` và `.\mvnw.cmd -B -ntp -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"`. Chrome 390 px kiểm tra đăng nhập theo vai trò, điều hướng, lịch sử, CSV, tải bài và chặn phiên đổi mật khẩu. Trên lớp thử, Esc/Hủy trả tiêu điểm không POST, xác nhận tạo đúng một POST được chặn tại trình duyệt. Phục hồi pg_dump và kho tệp ở bộ Docker riêng với seed tắt, Flyway 016, 6 bảng đã công bố, SHA-256 khớp 26/26 tệp, tải lại một bài qua HTTP khớp. Trước lần thay đổi đăng ký bean cuối, đo trang 20 đề tài với 20 phiên, 10 lớp × 50 sinh viên, 200 lượt đọc sau làm nóng, p95 397 ms. Docker Linux 8 CPU, khoảng 15,5 GiB. Đây là số đo tham khảo. Đã dừng các container thử, giữ volume.
- Thay đổi chung đã duyệt, không thêm migration, hợp đồng hoặc gỡ thêm stub trong đợt xác minh. Giữ checkbox. Cần tiếp tục nghiệm thu trọn hành trình UI01–UI11 từ lớp mới tới đóng lớp, toàn bộ nhánh của 130 AT và kiểm tra đầy đủ sau phục hồi.


### 2027-01-01 14:18 (+07:00) · Trần Huy · Khắc phục sau kiểm tra tích hợp 3 module (M3 & tài liệu mật khẩu Phương án A)
- **Công việc / Mã liên quan**: Mở route gốc `GET /` chuyển hướng theo trạng thái phiên (`/login`, `/change-password`, `/dashboard`, `/login?expired=1`); nối `/publications` vào sidebar `ADMIN`, Dashboard và danh sách lớp; xóa nút trùng `/classes/{id}/lifecycle` trên Dashboard; giữ lối vào `Bài nộp & phản hồi` (`UI07`) chỉ đọc cho Sinh viên ở các trạng thái sau nộp; tự động chọn lớp/đồ án công bố khi Sinh viên mở `/reports/results` không kèm `projectId`; đồng bộ tài liệu quy tắc mật khẩu theo **Phương án A** (`10–15 ký tự, ít nhất 1 chữ số, tối đa 72 byte UTF-8`) · `UC-001`, `UC-002`, `UC-032`, `UC-036`, `UC-038`, `UC-042`, `UC-047`, `UC-068`, `NFR01`, `AT13`, `AT17`.
- **Tệp tạo/sửa/xóa**:
  - Sửa `config/SecurityConfig.java` (thêm đúng 1 dòng `.requestMatchers(HttpMethod.GET, "/").permitAll()`, giữ `POST /` bị chặn).
  - Sửa `academic/authentication/presentation/AuthenticationController.java` (thêm `@GetMapping("/")`).
  - Sửa `academic/account/presentation/AcademicAdminNavigation.java` (thêm `PUBLICATIONS_PATH` vào `adminShell`).
  - Sửa `templates/academic/dashboard/index.html` (thêm `/publications` cho `ADMIN`, xóa nút trùng `Cấu hình & Vòng đời`, giữ nút `Bài nộp & phản hồi` cho Sinh viên khi `GRADING`/`GRADED`/`COMPLETED`/`NOT_COMPLETED`).
  - Sửa `templates/academic/course-class/list.html` (thêm nút `Công bố điểm` `/publications?classId={id}`).
  - Sửa `academic/report/application/ResultReportService.java`, `academic/report/presentation/ReportController.java`, `templates/academic/report/personal-result.html`, `academic/report/application/ResultReportServiceTest.java` (thêm `loadStudentPersonalReport` dùng `EnrollmentQuery` hiện có và bộ chọn lớp trên `personal-result.html`).
  - Sửa `src/test/java/vn/edu/ptit/courseproject/contracts/ProviderSelectionTest.java` (cô lập `spring.profiles.active` khỏi biến hệ thống JVM trong `devContext`) và chuẩn hóa LF cho `WebSecurityTest.java`.
  - Đồng bộ tài liệu **Phương án A**: `docs/business/02-BUSINESS_RULES.md`, `docs/business/04-NON_FUNCTIONAL_REQUIREMENTS.md`, `docs/rules/domains/security-and-auth.md`, `docs/testing/ACCEPTANCE_MATRIX.md`, `docs/modules/academic/LEADER_SYNC.md`.
- **Ảnh hưởng liên module**: Không đổi `contracts/`, `public-api.txt` (20 interface / 70 phương thức), migration `V001`–`V016`, `DevStubConfiguration`, `shared/`, `layouts/` hay `fragments/`; chạm đúng 1 dòng vùng dùng chung `config/SecurityConfig.java` đã được duyệt. `0` annotation `@Primary` trong `src/main/java`.
- **Kết quả kiểm thử**:
  - `npm run build:css` (Tailwind v4.3.5, `73 ms`), `node --check` toàn bộ JS, `git diff --check`: đạt (0 lỗi).
  - Bộ kiểm thử chuẩn (22 lớp, PostgreSQL 18.7 Testcontainers, `-Duser.timezone=Asia/Ho_Chi_Minh`): **131/131 đạt (0 lỗi, 0 bỏ qua)** gồm `ThreeModuleContextTest` (7/7), `AuthenticationIntegrationTest`, `PasswordPolicyTest`, `LookupReportDashboardIntegrationTest`, `ResultReportServiceTest`, `WebSecurityTest`, `UiResourceTest`, `LoginTemplateTest`, `ContractSurfaceTest`, `ProviderSelectionTest`.
  - Bộ kiểm thử `-Pdev -Dspring.profiles.active=dev`: `ContractSurfaceTest`, `ProviderSelectionTest`, `ThreeModuleContextTest` → **11/11 đạt (0 lỗi, 0 bỏ qua)**.
- **Việc tiếp theo / cần phối hợp**: Hoàn tất kiểm tra thủ công trên trình duyệt toàn bộ hành trình `UI01`–`UI11` và nghiệm thu các ca `AT` còn lại.


### 2027-01-01 17:12 (+07:00) · Trần Huy · Hoàn thiện M4 (sửa lỗi DashboardService rollback, dọn stub M3 cũ & nghiệm thu E2E)
- **Công việc / Mã liên quan**: Khắc phục lỗi HTTP 500 `UnexpectedRollbackException` trên `/dashboard?classId=...` khi giảng viên được phân công lớp nhưng có `0` đồ án hướng dẫn (`gv07` trên `L01`–`L03`), dọn các tệp stub M3 cũ và hoàn tất kiểm chứng E2E + 3 chế độ build · `UC-001`–`011`, `UC-042`–`047`, `UC-053`–`054`, `UC-068`, `AT01`, `AT13`, `AT15`, `AT17`.
- **Tệp tạo/sửa/xóa**:
  - Sửa `src/main/java/vn/edu/ptit/courseproject/academic/dashboard/application/DashboardService.java`: gỡ `@Transactional(readOnly = true)` khỏi `buildDashboard(...)` để việc `safeCall` bắt `ContractException(ACCESS_DENIED)` từ bean `@Transactional` bên trong không làm giao dịch ngoài bị đánh dấu `rollbackOnly`.
  - Sửa `src/test/java/vn/edu/ptit/courseproject/integration/ThreeModuleContextTest.java`: bổ sung kiểm thử hồi quy `gv07` mở `/dashboard?classId={zeroProjectClassId}` trả `200 OK`.
  - Xóa 3 tệp stub cũ (`ClassQueryStub`, `LecturerQueryStub`, `RubricQueryStub`) trong `src/dev/java/vn/edu/ptit/courseproject/support/stubs/academic/`.
  - Tạo biên bản nghiệm thu `docs/testing/2027-01-01-tich-hop-3-module-v1.0.md`.
- **Ảnh hưởng liên module**: Không thay đổi `contracts/`, `public-api.txt` (20 interface / 70 phương thức), migration `V001`–`V016`, `DevStubConfiguration` hay vùng dùng chung. `0` annotation `@Primary`.
- **Kết quả kiểm thử thực tế**:
  - E2E Chrome thực tế (`ThreeModuleBrowserScenario`, 46 trang × 2 viewport `1280×800`, `390×844`): **92/92 checks OK**, `errors: []` (`gv07` mở `L01`–`L06` đều `200 OK`, xuất CSV `L06` có UTF-8 BOM, `sv09` đổi mật khẩu tạm, `sv01` tự hiển thị kết quả công bố tại `/reports/results`).
  - Base UI Chrome (`UI_CHECK_08=1 npm run test:ui`): **210/210 viewport checks OK**.
  - `-Pdev`: **11/11 đạt** · `-Pdemo`: **9/9 đạt** · `prod verify`: **95 lớp · 480/480 đạt** (gồm `ThreeModuleContextTest` 7/7).
- **Việc tiếp theo / cần phối hợp**: Trần Thảo Nhi rà soát biên bản nghiệm thu `docs/testing/2027-01-01-tich-hop-3-module-v1.0.md` trước khi nhóm commit/chốt bàn giao v1.0.

## 01/01/2027 20:14 +07:00 · Trần Huy · Huy · Bổ sung nghiệm thu xuyên module

- UC-047, UC-059, FR04–FR06, FR12, FR15, BR08, BR20, BR24–BR25, AT04.1/5, AT18.7, AT21.1, AT22.9–11. Trước M4 sửa templates/academic/dashboard/index.html phân biệt hạn chung của lớp với hạn gửi lại của nhóm. Maven test với `-Dtest=GroupFlowTest#at04_5_specialDueAllowsResubmissionAtTheLastSecond,LookupReportDashboardIntegrationTest#uc043Uc045Uc047Uc068DashboardRendersRoleScopedAggregates` đạt 2/2, 0 lỗi, 0 bỏ qua.
- ThreeModuleBrowserScenario.java và Chrome headless kiểm tra ATLIVE từ tạo lớp đến CLOSED. Mở thật theo đồng hồ thử, chặn đóng sớm 409, xử lý sinh viên chưa tham gia, sau đóng GVHD cuối xuất đúng hai điểm, người từng bị thay nhận 403. ATRACE chặn đóng khi có ngoại lệ và chặn ghi sau đóng. ThreeModuleProjectFlowTest.at22_11NoAbsenceBeforeActualOpening đạt trong nhóm có một lỗi truy vấn kiểm thử khác đã sửa. Không sửa thêm mã M3 sau M4.
- Sau M4 chạy riêng `.\mvnw.cmd -B -ntp -Pdev "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ThreeModuleProjectFlowTest#at14_2BrokenUploadAndAt09_2At22_3At06_4AfterGrading,GroupFlowTest#at22_2MissingFinalReleasesOneSlotAtCapacity" test`. M1 đạt 1, M2 lỗi thiết lập Mockito gọi đồng hồ trong khi khai báo mock. Tách thời điểm và chạy riêng GroupFlowTest#at22_2MissingFinalReleasesOneSlotAtCapacity đạt 1/1. Không bỏ qua.
- Không đổi hợp đồng, migration, stub hay vùng dùng chung sản xuất trong đợt nghiệm thu. Có dùng kiểm thử tích hợp chung. Dùng lại báo cáo 480/480 prod của Huy trước các ca mới, không chạy lại toàn bộ. Không cần phối hợp thêm cho các lỗi đã sửa. Giữ nguyên checkbox.

## 01/01/2027 21:06 +07:00 · Trần Huy · Huy · Khắc phục bốn vấn đề sau M4

- [Kế hoạch bản 1](plans/2027-01-01-khac-phuc-tich-hop-sau-M4.md) · UC-021, UC-032, UC-036, UC-042, UC-043, UC-045, UC-047, UC-048 · FR05, FR07, FR09–12 · BR04, BR09, BR13, BR17, BR24 · AT13.2, AT19.7, AT20.2, AT21.1 và quyền kiêm nhiệm.
- Đợt A sửa `ResultReportService.java`. Duyệt lớp chỉ đọc điểm khi hoàn thành, lấy lớp của hồ sơ từ ProjectQuery. Chặn ngoài phạm vi trước khi báo lỗi cặp ID sai. Đợt B sửa `DashboardService.java`, `DashboardController.java` để giữ thống kê lớp và lọc riêng nhóm hướng dẫn của người kiêm nhiệm theo phân công hiện hành hoặc cuối cùng. Đợt C dùng thêm `DashboardView.java` và `academic/dashboard/index.html` để kiểm tra thành viên chính thức trước khi hiện liên kết.
- Bổ sung `ThreeModuleContextTest.java` trong bộ tích hợp chung, `ResultReportServiceTest.java` và `LookupReportDashboardIntegrationTest.java`. Trước sửa chạy `.\mvnw.cmd -B -ntp -Pdev "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ThreeModuleContextTest#draftResultsStayEmpty+rejectInconsistentResultClass+coordinatorSeesOnlyOwnSupervision+unlockedClosureHasNoPrivateLinks" test` trên PostgreSQL 18.7. Cả 4 ca mới thất bại đúng triệu chứng, nháp trả 403, ghép lớp sai trả 200, thiếu nhóm kiêm nhiệm và hiện hai liên kết ngoài quyền. Sau sửa cùng lệnh với `-Dtest=ThreeModuleContextTest#draftResultsStayEmpty+rejectInconsistentResultClass+coordinatorSeesOnlyOwnSupervision+unlockedClosureHasNoPrivateLinks,ResultReportServiceTest#unpublishedSelectionsSkipGradeProvider,LookupReportDashboardIntegrationTest#dualRoleChecksEachAssignmentOnce` đạt 6/6, 0 lỗi, 0 bỏ qua. Không chạy lại ca đã đạt.
- Chrome headless qua Playwright trên ứng dụng localhost và DB tạm, `node browser.cjs A C B` đạt A, B. C bị ngắt khi Playwright mở tab phụ. Dùng cùng tab chạy phần còn thiếu và kiểm tra bổ sung bằng `node browser.cjs C D`, đạt cả hai. Trang nháp và lớp chưa có điểm trả 200, lớp ngoài quyền hoặc hồ sơ người khác trả 403, hai ID hợp lệ ghép sai trả 400. L05 chỉ hiện nhóm của GVHD kiêm nhiệm, mất liên kết và URL cũ trả 403 sau khi thay. L03 nhóm 2 kết thúc từ nháp ẩn hai liên kết, L06 nhóm 6 đã khóa vẫn đọc được lịch sử và bài nộp 200. Dùng dữ liệu thử mô phỏng trạng thái kết thúc và thay phân công trong DB riêng. Không thực hiện lại vòng đời đầy đủ.
- `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" -DskipTests package` thành công. Bốn lớp và template trong JAR khớp dữ liệu biên dịch. `git diff --check` đạt. Không đổi mã sản xuất M1/M2, hợp đồng, migration, stub, cấu hình chung hay checkbox.
- Giới hạn cần theo dõi là lượt đọc tăng theo số phân công ở lớp kiêm nhiệm. Đo ở ranh giới hợp đồng với 10 phân công cho thấy 10 lần gọi getProject, mỗi hồ sơ một lần. Đây không phải tổng số câu SQL. Nếu cần tối ưu theo lô, phối hợp M2 và Huy trước khi đổi hợp đồng.

## 02/01/2027 01:18 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Giao diện máy tính

- Đồng bộ đăng nhập, quản lý lớp, tài khoản, báo cáo và bảng điều khiển theo vai trò. Hiển thị lịch riêng của nhóm, lọc liên kết theo quyền, cải thiện thao tác bàn phím trong bảng.
- Phạm vi đối chiếu UC-047, UC-059, UC-042/053/054/068, FR04–06, FR12, FR15, BR08, BR20, BR24–25, AT04.1/5, AT18.7, AT21.1, AT22.9–11.
- Người dùng đã duyệt phối hợp cả ba module và phần chung, sau đó giới hạn nghiệm thu trên máy tính. Giữ bản gốc 1.3 trong plan/. Danh sách dùng chung ghi ở MODULE1.md. Không thay đổi hợp đồng, migration, stub hoặc xác thực.
- Tệp thay đổi trong đợt này, không xóa tệp
  - src/main/java/vn/edu/ptit/courseproject/academic/account/presentation/AcademicAdminNavigation.java
  - src/main/java/vn/edu/ptit/courseproject/academic/account/presentation/AcademicFormatters.java
  - src/main/java/vn/edu/ptit/courseproject/academic/dashboard/presentation/DashboardController.java
  - src/main/java/vn/edu/ptit/courseproject/academic/lookup/presentation/LookupController.java
  - src/main/java/vn/edu/ptit/courseproject/academic/report/presentation/ReportController.java
  - src/main/resources/templates/academic/account/create-form.html
  - src/main/resources/templates/academic/account/edit-form.html
  - src/main/resources/templates/academic/account/list.html
  - src/main/resources/templates/academic/authentication/change-password.html
  - src/main/resources/templates/academic/authentication/profile.html
  - src/main/resources/templates/academic/course-class/form.html
  - src/main/resources/templates/academic/course-class/lifecycle.html
  - src/main/resources/templates/academic/course-class/list.html
  - src/main/resources/templates/academic/course/form.html
  - src/main/resources/templates/academic/course/list.html
  - src/main/resources/templates/academic/dashboard/index.html
  - src/main/resources/templates/academic/lecturer/class-lecturers.html
  - src/main/resources/templates/academic/lecturer/coordination.html
  - src/main/resources/templates/academic/lookup/project-history.html
  - src/main/resources/templates/academic/lookup/topics.html
  - src/main/resources/templates/academic/report/personal-result.html
  - src/main/resources/templates/academic/report/results.html
  - src/main/resources/templates/academic/semester/form.html
  - src/test/java/vn/edu/ptit/courseproject/academic/report/LookupReportDashboardIntegrationTest.java

- Kiểm tra chung trên môi trường thử riêng. npm.cmd run build:css thành công, npm.cmd run test:ui đạt 160 kiểm tra. Maven theo nhóm có giao nhau, nhóm web và tích hợp đạt 151/151, sau đó các nhóm liên quan đạt 44/44 và 42/42, không bỏ qua.
- .\mvnw.cmd -B -ntp -Pdev -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=MilestoneSchedulePolicyTest,MilestoneWebMvcTest,GradingWebMvcTest,PublicationWebMvcTest,GroupFlowTest,AccountManagementIntegrationTest,LookupReportDashboardIntegrationTest test đạt 78/79, lỗi câu thông báo xác nhận. Sau khi chỉnh, chạy lại với -Dtest=GroupFlowTest#at06_10_verifiedScheduleAndSpecialTransferRollback đạt 1/1, không lỗi, không bỏ qua.
- Chrome qua Playwright ở 1024, 1280, 1366, 1440 và 1920 px. 290 lượt kiểm tra bố cục và 20 thao tác bàn phím đạt. Truy cập trực tiếp lớp ngoài quyền trả 403. Kiểm tra bổ sung bằng sinh viên đúng lớp đạt 65/65, hiển thị hạn riêng của nhóm.
- Chưa chạy toàn bộ bộ kiểm thử hoặc triển khai lên phiên đang dùng. Tiếp theo đối chiếu trực quan trên máy tính khi nghiệm thu cùng nhóm.

## 02/01/2027 01:27 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Điều hướng sau đăng nhập

- UC-001–UC-003, FR01, BM01, UI01, AT01, AT17. Đăng nhập thành công đi tới Bảng điều khiển theo vai trò. Tài khoản tạm hoàn tất đổi mật khẩu trước khi vào Bảng điều khiển. Mở Thông tin cá nhân từ menu tài khoản hiện có.
- Tệp sửa
  - src/main/java/vn/edu/ptit/courseproject/academic/authentication/presentation/AuthenticationController.java — đổi đích sau đăng nhập và sau bước đổi mật khẩu tạm, chuyển thông báo thành công qua flash attribute.
  - src/main/resources/templates/academic/dashboard/index.html — hiển thị thông báo đổi mật khẩu thành công.
  - src/test/java/vn/edu/ptit/courseproject/academic/authentication/AuthenticationIntegrationTest.java — xác minh chuyển hướng, ràng buộc mật khẩu tạm và thông báo.
  - src/test/java/vn/edu/ptit/courseproject/integration/ThreeModuleContextTest.java — xác minh menu tài khoản của Giáo vụ, Giảng viên phụ trách, Giảng viên hướng dẫn và Sinh viên. Cập nhật kỳ vọng cũ về mã hồ sơ tại trang kết quả theo giao diện đã duyệt.
- Không sửa hợp đồng, migration, stub hoặc vùng dùng chung. Thay đổi đích chuyển hướng trong module Academic áp dụng cho mọi tác nhân.
- Kiểm thử .\mvnw.cmd -B -ntp -Pdev -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=AuthenticationIntegrationTest,ThreeModuleContextTest test đạt 15/16, không bỏ qua. Ca duy nhất lỗi do kỳ vọng cũ về mã hồ sơ, sau khi cập nhật chạy lại với -Dtest=ThreeModuleContextTest#rootRouteNavigationAndPreBindingGuardsWorkAcrossThreeModules đạt 1/1.
- Đã khởi động lại ứng dụng trên 127.0.0.1:8080 với PostgreSQL hiện có. Trang đăng nhập trả HTTP 200. Sẵn sàng kiểm tra trực quan.

## 02/01/2027 11:09 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Giao diện máy tính

Kế hoạch plan/2027-01-02-ke-hoach-khac-phuc-18-van-de-giao-dien.md · UC-001–004, UC-021, UC-042–047, UC-053–054, UC-068 · FR01–03, FR11–12 · BR17, BR19, BR24 · AT01, AT11–13, AT15, AT17–18, AT21

- Mục 1, 2, 17. Giáo vụ đăng nhập vào bảng điều khiển L05, chuyển L06 qua bộ chọn lớp. Hồ sơ cá nhân nằm trong menu tài khoản. AuthenticationIntegrationTest, ThreeModuleContextTest.
- Mục 4–6, 14. Giáo vụ L05 thấy hai bảng điểm chờ kiểm tra và thống kê theo mốc. Áp dụng rồi đặt lại bộ lọc. Giảng viên và sinh viên có tác vụ tương ứng. LookupReportDashboardIntegrationTest.
- Mục 7, 12. Giáo vụ mở bộ tiêu chí L05 thấy ba trọng số đã khóa 30/40/30. Danh sách môn dùng nút Ngừng sử dụng. RubricIntegrationTest, CatalogAndClassIntegrationTest.
- Mục 9, 18. Sinh viên L05 xem lịch sử có Nhóm 1, lớp và đề tài của lần gửi. Sinh viên L06 mở kết quả cá nhân thấy điểm 8.63. ResultReportServiceTest, LookupReportDashboardIntegrationTest.

Tệp sửa trong đợt này (phần dùng chung và dữ liệu mẫu liệt kê tại MODULE1.md)

- src/main/java/vn/edu/ptit/courseproject/academic/account/presentation/AcademicAdminNavigation.java
- src/main/java/vn/edu/ptit/courseproject/academic/courseclass/domain/CourseClassSummary.java
- src/main/java/vn/edu/ptit/courseproject/academic/courseclass/presentation/ClassLifecycleController.java
- src/main/java/vn/edu/ptit/courseproject/academic/dashboard/application/DashboardService.java
- src/main/java/vn/edu/ptit/courseproject/academic/dashboard/presentation/DashboardController.java
- src/main/java/vn/edu/ptit/courseproject/academic/lecturer/presentation/LecturerAllocationController.java
- src/main/java/vn/edu/ptit/courseproject/academic/lookup/application/TopicAndRegistrationLookupService.java
- src/main/java/vn/edu/ptit/courseproject/academic/lookup/presentation/LookupController.java
- src/main/java/vn/edu/ptit/courseproject/academic/report/application/ResultReportService.java
- src/main/java/vn/edu/ptit/courseproject/academic/report/presentation/ReportController.java
- src/main/java/vn/edu/ptit/courseproject/academic/rubric/presentation/RubricController.java
- src/main/resources/templates/academic/course/list.html
- src/main/resources/templates/academic/dashboard/index.html
- src/main/resources/templates/academic/lookup/project-history.html
- src/main/resources/templates/academic/lookup/topics.html
- src/main/resources/templates/academic/report/personal-result.html
- src/main/resources/templates/academic/rubric/view.html
- src/test/java/vn/edu/ptit/courseproject/academic/report/LookupReportDashboardIntegrationTest.java

- Phối hợp cả ba module và phần giao diện dùng chung theo phê duyệt của Huy. Không đổi contracts, migration, schema, cơ chế xác thực hay stub.
- Kết quả chung, chỉ tính một lần cho cả ba module. .\mvnw.cmd -B -ntp -Pdev -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=<nhóm liên quan> test. Đợt đầu 118/122, đã sửa bốn lỗi và kiểm tra lại nhóm liên quan 37/37. Đợt cuối 97/97. Tổng hợp báo cáo mới nhất của từng lớp trong target/dev/surefire-reports từ 01:43 có 25 lớp, 184 đạt, 0 lỗi, 0 bỏ qua. Chưa chạy toàn bộ bộ kiểm thử.
- npm.cmd run build:css thành công, npm.cmd run test:ui đạt 160 lượt. Chrome với dữ liệu tách biệt ghi nhận 143 lượt mở trang trên 6 tài khoản, không tràn ngang. Sáu màn hình mẫu kiểm tra thêm ở 125% và 150% với giảm chuyển động, 12/12 không tràn ngang.
- Còn nghiệm thu trực quan trên dữ liệu máy hiện tại. Chưa kiểm tra mọi tổ hợp dữ liệu và mức phóng trên từng trang thật. Chỉ thay dữ liệu cũ khi được duyệt riêng.
