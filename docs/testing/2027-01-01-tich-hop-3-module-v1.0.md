# Biên bản nghiệm thu tích hợp 3 module — Mốc M4 (v1.0)

**Ngày chốt: 01/01/2027 (`Asia/Ho_Chi_Minh`) · Đạt toàn bộ kiểm chứng tích hợp 3 module (`assessment`, `registration`, `academic`) trên cả 3 chế độ build (`-Pdev`, `-Pdemo`, mặc định `prod`) và trình duyệt Chrome thực tế.**

Tài liệu nối tiếp [biên bản nền tảng M3](2026-12-29-nen-tang-v1.0-10.md) và làm căn cứ bàn giao, trình diễn và bảo vệ Đề tài 33.

## 1. Môi trường thực thi

| Thành phần | Phiên bản / cấu hình |
| --- | --- |
| Hệ điều hành | Windows 11 (PowerShell 5.1) |
| JDK / Build | Eclipse Temurin `17.0.21.1` · Maven Wrapper `3.10.3` · Spring Boot `4.2.0` |
| Giao diện | Node `24.21.0 LTS` · Tailwind CSS `4.3.5` (nén `--minify`) |
| Cơ sở dữ liệu | PostgreSQL `18.7` (Testcontainers, `-Duser.timezone=Asia/Ho_Chi_Minh`) |
| Lược đồ Flyway | `V001`–`V016` (16 migration, giữ nguyên không sửa đổi) |
| Trình duyệt kiểm chứng | Chrome `159.0.8154.113` headless (Playwright Core `1.66.1`) |

## 2. Phạm vi tích hợp & hợp đồng liên module

- **70/70 UC** đã triển khai thật qua 3 module:
  - `M1 · assessment` (Trần Huy): `milestone`, `submission`, `feedback`, `grading`, `publication` (`UC-028`–`041`, `UC-048`–`052`, `UC-055`–`056`).
  - `M2 · registration` (Nguyễn Đức Vinh): `roster`, `group`, `topic`, `registrationrequest`, `review`, `assignment`, `closure` (`UC-012`–`027`, `UC-057`–`067`, `UC-069`–`070`).
  - `M3 · academic` (Trần Thảo Nhi): `authentication`, `account`, `semester`, `courseclass`, `lecturer`, `rubric`, `lookup`, `report`, `dashboard`, `audit` (`UC-001`–`011`, `UC-042`–`047`, `UC-053`–`054`, `UC-068`).
- **Hợp đồng công khai** ([public-api.txt](../../src/test/resources/contracts/public-api.txt)): **20 interface / 70 phương thức** (`Academic`: 5/18, `Registration`: 9/36, `Assessment`: 6/16). `ContractSurfaceTest` xác nhận không có import nội bộ xuyên module (`jdeps`).
- **Provider thật & dọn dẹp stub cũ**: `ProviderSelectionTest` xác nhận mỗi hợp đồng có duy nhất **1 provider thật**; **0 annotation `@Primary`** (và `0` import `Primary`) trong `src/main/java`. Đã xóa 10 tệp stub cũ không còn tham chiếu trong `src/dev/java/vn/edu/ptit/courseproject/support/stubs/`, giữ nguyên `DevStubConfiguration.java` và bộ seed `CPM01` (`support/seed/*`).
- **Quy tắc mật khẩu (Phương án A)**: `10–15` ký tự, ít nhất `1` chữ số, tối đa `72` byte UTF-8; tài liệu đã đồng bộ thống nhất với `PasswordPolicy`.

## 3. Hai lỗi thực tế phát hiện và khắc phục trong đợt E2E Chrome

1. **`DashboardService.buildDashboard` gây HTTP 500 (`UnexpectedRollbackException`)**:
   - **Hiện tượng**: Giảng viên `gv07` được phân công lớp `L01`–`L03` nhưng có `0` đồ án hướng dẫn khi truy cập `/dashboard?classId=1..3` nhận HTTP 500.
   - **Nguyên nhân gốc**: `buildDashboard(...)` gắn `@Transactional(readOnly = true)` bao ngoài `safeCall(() -> ...)` khi gọi các bean hợp đồng liên module cũng có `@Transactional(readOnly = true)` (`SubmissionQuery`, `GradingQuery`, `PublishedResultQuery`). Khi bean trong ném `ContractException(ACCESS_DENIED)`, Spring đánh dấu giao dịch dùng chung là `rollbackOnly = true` trước khi `safeCall` bắt ngoại lệ, dẫn đến `UnexpectedRollbackException` lúc thoát hàm.
   - **Khắc phục & hồi quy**: Gỡ `@Transactional(readOnly = true)` khỏi `DashboardService.buildDashboard(...)` (mỗi truy vấn bên trong tự đọc hoặc quản lý biên giao dịch riêng) và bổ sung kiểm thử hồi quy `gv07` mở `/dashboard?classId={zeroProjectClassId}` đạt `200 OK` trong `ThreeModuleContextTest`.
2. **Tràn ngang trên di động (`390×844`) ở các màn hình `UI10`**:
   - **Hiện tượng**: `/publications` (`940 > 390`), `/publications?tab=published` (`915 > 390`), `/projects/18/publication` và `/projects/19/publication` (`620 > 390`) tràn ngang trên viewport `390×844`.
   - **Nguyên nhân gốc**: 4 vị trí trong `templates/assessment/publication/` dùng lớp `table-wrap` không tồn tại trong Base UI thay vì lớp `.scroll` (`overflow-x: auto; max-width: 100%`) định nghĩa ở `src/main/frontend/css/components.css`.
   - **Khắc phục**: Đổi `table-wrap` → `scroll` tại `list.html`, `fragments/finalization-matrix.html` và 2 bảng trong `fragments/publication-history.html`, sau đó chạy lại `npm run build:css`.

## 4. Kết quả kiểm thử tổng hợp (3 chế độ build + E2E + JAR)

| Hạng mục | Lệnh / phạm vi | Kết quả |
| --- | --- | --- |
| Build CSS | `npm run build:css` (Tailwind v4.3.5) | Đạt (`71 ms`) |
| Kiểm thử `-Pdev` | `-Pdev -Dspring.profiles.active=dev -Dtest=ContractSurfaceTest,ProviderSelectionTest,ThreeModuleContextTest test` | **11/11 đạt** (0 lỗi, 0 bỏ qua) |
| Kiểm thử `-Pdemo` | `-Pdemo -Dspring.profiles.active=docker -Dtest=ContractSurfaceTest,ThreeModuleContextTest test` | **9/9 đạt** (0 lỗi, 0 bỏ qua) |
| Kiểm thử toàn bộ `prod` | `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify` | **95 lớp · 480/480 đạt** (0 lỗi, 0 thất bại, 0 bỏ qua), `BUILD SUCCESS` |
| Base UI Chrome | `$env:UI_CHECK_08='1'; npm run test:ui` (với `LoginTemplateTest,SemesterExampleTest` 8/8) | **210/210 viewport checks OK**, `errors: []` |
| E2E Chrome thực tế | `ThreeModuleBrowserScenario` (`CPM01`, PostgreSQL 18.7) · 46 trang × 2 viewport (`1280×800`, `390×844`) | **92/92 checks OK**, `errors: []`, kiểm chứng đầy đủ khách, `sv09` đổi mật khẩu tạm, `admin01`, `gv04`, `gv07` (`L01`–`L06` + xuất CSV có UTF-8 BOM), `sv43`, `sv77` (`UI07` chỉ đọc), `sv01` (`/reports/results` tự hiển thị điểm công bố) |
| Kiểm kê JAR `prod` | `target/course-project-management-0.0.1-SNAPSHOT.jar` | **0** tệp seed/stub/`CPM01`; **16** migration `V001`–`V016`; **1** CSS nén; **97** template |
| Kiểm tra `@Primary` | Quét toàn bộ `src/main/java` | **0** annotation `@Primary`, **0** import `Primary` |

## 5. Ánh xạ `AT01`–`AT23` và `NFR01`–`NFR08`

Đối chiếu với [ACCEPTANCE_MATRIX.md](ACCEPTANCE_MATRIX.md):

| Nhóm AT / NFR | Chủ trì | Bằng chứng tự động / E2E chính | Trạng thái |
| --- | --- | --- | --- |
| `AT01` · Khởi dựng & đăng nhập | Chung | `DatabaseStartupTest`, `SchemaMigrationTest`, `SeedModeTest`, `ThreeModuleContextTest`, `e2e-verify.mjs` | Đạt |
| `AT02`–`AT05` · Nhóm, sĩ số, đề tài, gửi lại | M2 | `GroupFlowTest` (45/45), `GroupSizePolicyTest` (7/7), `ResubmissionWindowTest` (3/3), `ThreeModuleProjectFlowTest`, `ThreeModuleConcurrencyTest` | Đạt |
| `AT06`–`AT07` · Phân công, lịch & gia hạn | M1/M2/M3 | `MilestoneServiceIntegrationTest`, `MilestoneQueryIntegrationTest`, `ThreeModuleConcurrencyTest`, `M1M2EndToEndFlowIntegrationTest` | Đạt |
| `AT08`–`AT09` · Kho tệp, nộp bài & khóa chấm | M1 | `StorageTest` (8/8), `MultipartUploadTest` (3/3), `StorageTransactionTest` (10/10), `SubmissionHttpIntegrationTest` (5/5), `SubmissionPendingEvidenceTest` | Đạt |
| `AT10`–`AT11`, `AT23` · Trọng số & làm tròn `HALF_UP` | M1/M3 | `RubricIntegrationTest` (3/3), `RubricPolicyAndFeasibilityTest` (2/2), bộ test `assessment/grading` & `assessment/publication` | Đạt |
| `AT12` · Trả lại, chốt lại, công bố & đồng thời | M1/M3 | `PublicationWorkflowIntegrationTest`, `PublicationSeedIntegrationTest`, `ThreeModuleContextTest`, E2E `UI10` | Đạt |
| `AT13` · Phân quyền theo đối tượng & `403`-trước-`400` | M1/M2/M3 | `WebSecurityTest` (16/16), `AcademicActorGuardTest`, `FeedbackAccessTest`, `MilestoneWebMvcTest`, `ThreeModuleContextTest` | Đạt |
| `AT14` · Chống gửi lặp & phục hồi giao dịch | M1 | `FeedbackConcurrencyIntegrationTest` (5/5), `StorageTransactionTest` (10/10), `SubmissionHttpIntegrationTest` | Đạt |
| `AT15` · Xuất CSV chống công thức Excel | M3 | `CsvFormulaSanitizerTest` (2/2), `LookupReportDashboardIntegrationTest` (4/4), E2E `gv07` xuất CSV `L06` (HTTP 200, `text/csv`, UTF-8 BOM) | Đạt |
| `AT16` · Sao lưu & phục hồi đồng bộ DB + kho tệp | Chung | Kiểm chứng ở [biên bản M3 §10.2](2026-12-29-nen-tang-v1.0-10.md) (`0` diff 34/34 bảng, `26/26` tệp SHA-256) và `MODULE1.md` | Đạt |
| `AT17` · Mật khẩu tạm, khóa tài khoản, `10–15` ký tự | M3 | `PasswordPolicyTest` (3/3), `AuthenticationIntegrationTest` (4/4), `AccountManagementIntegrationTest` (2/2), E2E `sv09` | Đạt |
| `AT18`–`AT22` · Vòng đời lớp, nhóm, ngoại lệ, phản hồi, kết thúc lớp | M1/M2/M3 | `ClassLifecycleIntegrationTest` (9/9), `ClassLifecycleServiceTest` (8/8), `RegistrationOpeningSchedulerTest`, `LecturerAllocationIntegrationTest`, `ThreeModuleProjectFlowTest` | Đạt |
| `NFR01`–`NFR03`, `NFR06`–`NFR08` | Chung | Bảo mật CSRF/escape/`403`-trước-`400`, kho tệp ngoài webroot, giao dịch ACID, Flyway `V001`–`V016`, `AuditLogWriterIntegrationTest` (4/4) | Đạt |
| `NFR04`–`NFR05` (tham khảo) | Chung | Số đo tải tham khảo ghi trong [MODULE1.md](../modules/assessment/MODULE1.md) (p95 `397 ms`); Responsive `1280×800` & `390×844` đạt `210/210` (Base UI) + `92/92` (E2E) | Đạt |

## 6. Trạng thái checklist `REQUIREMENTS.md` của M1

Tại [docs/modules/assessment/REQUIREMENTS.md](../modules/assessment/REQUIREMENTS.md):

- Đã tích `[x]`: **83/86** mục đáp ứng đầy đủ (`2.1.1`–`2.6.2`: 25 mục, `3.1.1`–`3.6.1`: 17 mục, `4.1.1`–`4.6.2`: 19 mục, `5.1.1`–`5.6.2`: 22 mục).
- Giữ nguyên `[ ]`: **3/86** mục (`3.6.2`, `4.6.3`, `5.6.3`) do câu chữ gốc yêu cầu *"không thay đổi `public-api.txt`, vùng dùng chung hoặc `DevStubConfiguration`"* — các mục này đúng ở giai đoạn phát triển từng sub-module độc lập nhưng không còn đúng nguyên văn sau bước tích hợp 3 module có chủ đích (`public-api.txt` mở rộng `18/57 → 20/70`, cập nhật `DevStubConfiguration`, `SecurityConfig` và nối `MilestoneProviderBeans → JdbcAssessmentEvidence`).

## 7. Hướng dẫn trình diễn nhanh (Demo Walkthrough)

Tài khoản demo và quy ước dữ liệu mẫu `CPM01` xem tại [SEED_DATA.md](../database/SEED_DATA.md) (không ghi mật khẩu trong biên bản). Cách khởi chạy chi tiết theo [README.md](../../README.md), [GETTING_STARTED.md](../guides/GETTING_STARTED.md) và [DOCKER_GUIDE.md](../guides/DOCKER_GUIDE.md).

1. Khởi chạy ở chế độ `demo` (`docker compose up -d --build --wait` với `APP_BUILD_MODE=demo`, `DEMO_SEED=true`) hoặc chế độ `dev` (`docker compose up -d --wait postgres` + `.\mvnw.cmd -B -ntp -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"`).
2. **Khách & mật khẩu tạm (`UI01`)**: mở `/` → tự chuyển `/login`; đăng nhập tài khoản có cờ đổi mật khẩu tạm (vd `sv09`) → bắt buộc chuyển sang `/change-password` theo chính sách `10–15` ký tự có ít nhất `1` chữ số (≤ `72` byte UTF-8).
3. **Phòng Giáo vụ (`admin01`)**: `/` → `/dashboard` → kiểm tra danh mục `/admin/accounts`, `/admin/semesters`, `/admin/courses`, `/admin/classes`, `/admin/coordination` → mở `/publications` (`UI10`) xem hàng chờ/lịch sử, kiểm tra toàn vẹn & cảnh báo trước khi công bố.
4. **Giảng viên phụ trách (`gv04` trên `L04`)**: mở `/dashboard` → đi qua vòng đời `/lifecycle`, tiêu chí `/rubric`, mốc nộp `/milestones`, đề tài `/topic`, xét duyệt `/review/queue`, phân công `/assignment`, kết thúc `/closure`.
5. **Giảng viên hướng dẫn (`gv07` trên `L05`/`L06`)**: mở `/dashboard?classId=...` (kể cả lớp `L01` không có đồ án vẫn `200 OK`) → mở `/projects/{id}/supervision`, `/submissions`, `/grading` trên `L05` → xem kết quả và xuất CSV có UTF-8 BOM trên `L06` (`/reports/results`).
6. **Sinh viên**: `sv43` (lớp hoạt động) mở nhóm/đề tài/tiêu chí; `sv77` (`GRADING`) xem `/projects/{id}/submissions` ở chế độ chỉ đọc; `sv01` (`COMPLETED`) mở `/reports/results` xem trực tiếp điểm công bố mà không cần truyền `?projectId=`.
