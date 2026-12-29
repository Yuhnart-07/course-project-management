# Bắt đầu từ bản sao sạch · Đề tài 33

[Trang chủ](../../README.md) · [Docker](DOCKER_GUIDE.md) · [Backend](BACKEND_GUIDE.md) · [Frontend](FRONTEND_GUIDE.md) · [Thành phần UI](UI_COMPONENTS.md) · [Git & Hợp đồng](GIT_WORKFLOW.md) · [Xử lý sự cố](TROUBLESHOOTING.md)

Hướng dẫn này giúp **Trần Huy**, **Nguyễn Đức Vinh** và **Trần Thảo Nhi** dựng môi trường hoàn chỉnh từ một bản sao sạch chỉ chứa thư mục `course-project-management/`.

## 1. Kiểm tra công cụ trên máy

Đối chiếu đúng phiên bản trong [TECHNOLOGY_PROFILE.md](../../TECHNOLOGY_PROFILE.md). Chạy các lệnh PowerShell tại thư mục chứa `pom.xml`:

```powershell
java -version
javac -version
.\mvnw.cmd -v
node --version
npm --version
git --version
docker version
docker compose version
docker context show
```

Yêu cầu tối thiểu:
- **JDK**: Eclipse Temurin `17.0.21.1+2` (có đủ `jdeps` cho `ContractSurfaceTest`).
- **Maven**: dùng Maven Wrapper `.\mvnw.cmd` (tự dùng Maven `3.10.3`).
- **Node.js / npm**: `24.21.0 LTS` / `11.19.0`.
- **Docker Desktop**: đang chạy với **Linux containers / WSL 2** (`docker version` hiển thị cả Client và Server).

## 2. Thiết lập biến môi trường cục bộ

Không bao giờ commit tệp `.env` thật vào Git. Tạo `.env` từ [.env.example](../../.env.example):

```powershell
Copy-Item .env.example .env
```

Điền các biến trống trong `.env` (chế độ **Development**):
- `POSTGRES_PASSWORD`: chuỗi ngẫu nhiên riêng trên máy bạn (gợi ý 48–64 ký tự hex).
- `SUBMISSION_STORAGE_ROOT`: đường dẫn tuyệt đối **nằm ngoài** thư mục mã nguồn và web công khai, trên phân vùng hỗ trợ hard-link (NTFS trên Windows), dùng dấu gạch chéo xuôi, ví dụ `D:/cpm-private/submission_storage`.
- `DEMO_SEED=false` (chỉ bật `true` khi cần nạp bộ mẫu CPM01 lần đầu, sau đó tắt về `false`).
- Khi cần nạp CPM01, bổ sung `SEED_REFERENCE_TIME=2026-12-29T10:00:00+07:00` và `SEED_ACCOUNT_PASSWORD` dài `10–72 byte UTF-8` (không đưa mật khẩu vào log hay Git).

## 3. Chạy nhanh theo hai chế độ

### Chế độ A · Development (lập trình hàng ngày)

```powershell
docker compose config --quiet
docker compose up -d --wait postgres
npm ci
npm run build:css
```

Mở hai terminal tại gốc dự án:
- Terminal 1 (theo dõi CSS): `npm run watch:css`
- Terminal 2 (chạy Spring Boot với profile `dev`):
  ```powershell
  .\mvnw.cmd -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"
  ```

Xem hướng dẫn chi tiết PostgreSQL tại [docker/postgres/README.md](../../docker/postgres/README.md) và giao diện tại [FRONTEND_GUIDE.md](FRONTEND_GUIDE.md).

### Chế độ B · Full Docker (tích hợp, demo, nghiệm thu sạch)

Chi tiết từng chế độ `prod` và `demo` nằm ở [DOCKER_GUIDE.md](DOCKER_GUIDE.md). Lưu ý dừng môi trường Development trước khi dùng lại cổng mặc định `5432` và `8080`.

```powershell
# Dựng bản prod sạch (mặc định APP_BUILD_MODE=prod, DEMO_SEED=false)
docker compose up --build -d --wait
```

## 4. Dữ liệu mẫu CPM01 và trạng thái khả dụng hiện tại

- Danh mục 6 lớp (`L01`–`L06`), 25 nhóm, 25 hồ sơ, 40 đề tài và 26 tệp mẫu xem tại [SEED_DATA.md](../database/SEED_DATA.md).
- Tài khoản mẫu trong CPM01 gồm `admin01`–`admin02`, `gv01`–`gv10`, `sv01`–`sv90` (`sv09` yêu cầu đổi mật khẩu tạm, `sv10` bị khóa). Mật khẩu khởi tạo lấy từ `SEED_ACCOUNT_PASSWORD` trên máy của bạn và lưu bằng BCrypt.
- **Trạng thái khả dụng ở mốc M3**: Nền tảng cung cấp hạ tầng Spring Security, 16 migration Flyway, kho tệp, Base UI 1.0, mẫu hiển thị BM01, ví dụ xuyên tầng BM02.2 và 9 stub cho phát triển độc lập. **Chưa có đăng nhập thật UI01** (thuộc module Academic của Nhi ở giai đoạn nghiệp vụ M4), nên khách truy cập `/` hoặc `/login` nhận `403` theo thiết kế; các tài nguyên công khai (`/css/app.css`, `/images/brand/logo.svg`, font Inter, icon) trả `200`. Để xem đầy đủ 6 mẫu màn hình giao diện, chạy:
  ```powershell
  npm run preview:ui
  ```
  rồi mở `http://127.0.0.1:4173/`.

## 5. Lệnh kiểm thử theo từng thành viên

Chạy sau khi đã chạy `npm run build:css` và có Docker Desktop hoạt động:

| Thành viên | Module | Lệnh kiểm tra nhận khung (M1/M2) |
| --- | --- | --- |
| **Trần Thảo Nhi** | Academic (`academic`) | `.\mvnw.cmd -B -ntp "-Dtest=DatabaseStartupTest,ContractSurfaceTest,AcademicConsumerTest" test` |
| **Nguyễn Đức Vinh** | Registration (`registration`) | `.\mvnw.cmd -B -ntp "-Dtest=DatabaseStartupTest,ContractSurfaceTest,RegistrationConsumerTest" test` |
| **Trần Huy** | Assessment (`assessment`) | `.\mvnw.cmd -B -ntp "-Dtest=DatabaseStartupTest,ContractSurfaceTest,AssessmentConsumerTest" test` |

Để kiểm tra thêm với 9 stub của build `dev`:

```powershell
.\mvnw.cmd -B -ntp -Pdev "-Dtest=ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest" test
```

Kiểm tra các ví dụ mẫu và trình duyệt Chrome:

```powershell
.\mvnw.cmd -B -ntp "-Dtest=LoginTemplateTest,SemesterExampleTest" test
$env:UI_CHECK_08 = '1'
npm run test:ui
Remove-Item Env:UI_CHECK_08
```

## 6. Vị trí mã nguồn và tài liệu trong bản sao độc lập

- Cấu trúc thư mục đầy đủ: [ARCHITECTURE_MAP.md](../architecture/ARCHITECTURE_MAP.md).
- Phân công module và quyền sở hữu bảng/UC/UI: [REQUIREMENTS.md](../../REQUIREMENTS.md) và [MODULE_BOUNDARIES.md](../architecture/MODULE_BOUNDARIES.md).
- **Lưu ý khi chỉ có bản sao dự án**: Ba tài liệu gốc (`PROJECT_ARCHITECTURE.md`, `REQUIREMENTS.md`, `TECHNOLOGY_PROFILE.md`) có liên kết tham chiếu `../RULE_ver12.md` nằm ở workspace báo cáo bên ngoài thư mục dự án. Thành viên nhận bản sao độc lập tra cứu toàn bộ đặc tả nghiệp vụ đã trích đầy đủ tại [docs/business/00-OVERVIEW.md](../business/00-OVERVIEW.md) và quy tắc kỹ thuật tại [docs/rules/00-CORE_PRINCIPLES.md](../rules/00-CORE_PRINCIPLES.md).
