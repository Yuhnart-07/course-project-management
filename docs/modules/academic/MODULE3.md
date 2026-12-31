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
