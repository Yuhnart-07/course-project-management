# Hệ thống quản lý đồ án môn học · Đề tài 33

Ứng dụng web **Modular Monolith** (Java 17, Spring Boot 4.2.0, Spring MVC, Thymeleaf, Tailwind CSS 4.3.5, Spring Security, Spring Data JPA, Flyway, PostgreSQL 18.7) phục vụ ba module nghiệp vụ độc lập theo [Phân công 5.0](REQUIREMENTS.md) và [Kiến trúc 1.1](docs/architecture/PROJECT_ARCHITECTURE.md).

| Module | Phụ trách | Package |
| --- | --- | --- |
| **M1 · Assessment** | Trần Huy (`N23DCCN095`) | `assessment` |
| **M2 · Registration** | Nguyễn Đức Vinh (`N23DCCN136`) | `registration` |
| **M3 · Academic** | Trần Thảo Nhi (`N23DCCN180`) | `academic` |

## Tài liệu hướng dẫn

| Tài liệu | Nội dung |
| --- | --- |
| [GETTING_STARTED.md](docs/guides/GETTING_STARTED.md) | Kiểm tra công cụ, thiết lập `.env`, dựng mới từ bản sao sạch, lệnh test theo từng thành viên |
| [DOCKER_GUIDE.md](docs/guides/DOCKER_GUIDE.md) | Hai chế độ Development & Full Docker, cơ chế `APP_BUILD_MODE`/`DEMO_SEED`, sao lưu & phục hồi đồng bộ |
| [BACKEND_GUIDE.md](docs/guides/BACKEND_GUIDE.md) | 20 hợp đồng / 70 phương thức, bảo mật phiên/CSRF, kho tệp cục bộ, nạp CPM01 |
| [FRONTEND_GUIDE.md](docs/guides/FRONTEND_GUIDE.md) | Giao diện UI01–UI11, Base UI 1.0, CSS watch/build, mẫu BM01 và BM02.2 |
| [UI_COMPONENTS.md](docs/guides/UI_COMPONENTS.md) | Danh mục 2 layout và 36 fragment Thymeleaf dùng chung |
| [GIT_WORKFLOW.md](docs/guides/GIT_WORKFLOW.md) | Phân nhánh theo module, cấp số migration từ `V017+`, phối hợp sửa hợp đồng |
| [TROUBLESHOOTING.md](docs/guides/TROUBLESHOOTING.md) | Chẩn đoán nhanh các lỗi thường gặp (Docker, múi giờ, `28P01`, cổng, CSS, kho tệp, seed) |
| [docker/postgres/README.md](docker/postgres/README.md) | Khởi tạo và kiểm tra PostgreSQL 18.7 cục bộ |

## Khởi chạy nhanh

Xem hướng dẫn đầy đủ tại [GETTING_STARTED.md](docs/guides/GETTING_STARTED.md). Chạy tại thư mục chứa `pom.xml`:

```powershell
# 1. Xem 6 mẫu giao diện Base UI 1.0 (không cần PostgreSQL)
npm ci
npm run build:css
npm run preview:ui
```

Mở `http://127.0.0.1:4173/`. Dừng bằng `Ctrl+C`.

```powershell
# 2. Chế độ Development (PostgreSQL Docker + Spring Boot profile dev + watch CSS)
docker compose up -d --wait postgres
npm run watch:css                                                   # Terminal 1
.\mvnw.cmd -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"   # Terminal 2

# 3. Chế độ Full Docker (dừng cpm-dev trước khi dùng lại cổng 5432/8080)
docker compose up --build -d --wait
```

Chạy `npm run build:css` trước Maven `package`/`verify` cho cả ba chế độ (`dev`, mặc định `prod`, `demo`). Sau `.\mvnw.cmd clean` phải build CSS lại. Đừng chép `target/generated-resources/static/css/app.css` vào `src/`.

## Kiểm thử theo thành viên và ví dụ xuyên tầng

Cần Docker Desktop (Linux containers) cho Testcontainers PostgreSQL 18.7:

```powershell
.\mvnw.cmd -B -ntp "-Dtest=DatabaseStartupTest,ContractSurfaceTest,AcademicConsumerTest" test       # Nhi
.\mvnw.cmd -B -ntp "-Dtest=DatabaseStartupTest,ContractSurfaceTest,RegistrationConsumerTest" test   # Vinh
.\mvnw.cmd -B -ntp "-Dtest=DatabaseStartupTest,ContractSurfaceTest,AssessmentConsumerTest" test     # Huy
.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ThreeModuleContextTest,ThreeModuleProjectFlowTest,ThreeModuleConcurrencyTest" test
.\mvnw.cmd -B -ntp -Pdev "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dspring.profiles.active=dev" "-Dtest=ContractSurfaceTest,ProviderSelectionTest,ThreeModuleContextTest" test
```

Kiểm tra mẫu BM01, BM02.2 và trình duyệt Chrome:

```powershell
.\mvnw.cmd -B -ntp "-Dtest=LoginTemplateTest,SemesterExampleTest,LayoutRenderingTest,UiResourceTest,UiFormTest" test
$env:UI_CHECK_08 = '1'
npm run test:ui
Remove-Item Env:UI_CHECK_08
```

## Trạng thái tích hợp 3 module (M4)

- **Nền tảng & CSDL**: Maven Wrapper, Docker Compose (`dev` & Full Docker `prod`/`demo`), **20 hợp đồng công khai (70 phương thức)**, 16 migration Flyway (`V001`–`V016`, 33 bảng), bộ seed `CPM01` (13 SQL, 26 tệp), Base UI 1.0 (2 layout, 36 fragment), sao lưu & phục hồi đồng bộ CSDL + kho tệp.
- **Nghiệp vụ 3 module đã tích hợp đầy đủ**: **70/70 Use Case** (`M1 · assessment`: 21 UC; `M2 · registration`: 20 UC; `M3 · academic`: 29 UC), **UI01–UI11** (97 template Thymeleaf), `GET /` tự chuyển hướng theo trạng thái phiên (`/login`, `/change-password`, `/dashboard`), **11/11 luồng giao dịch liên module** dùng provider thật trên PostgreSQL 18.7 (`DevStubConfiguration` chỉ giữ vai trò kiểm tra duy nhất 1 provider thật ở chế độ `dev`; đã dọn 10 tệp stub phát triển cũ).
- **Kiểm thử & xác minh**: `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify` đạt **480/480** ca (0 lỗi, 0 bỏ qua), JAR production sạch (0 stub, 0 seed), Base UI Chrome **210/210** viewport checks và kiểm thử trình duyệt E2E xuyên 4 vai trò. Xem chi tiết tại [Biên bản tích hợp 3 module](docs/testing/2027-01-01-tich-hop-3-module-v1.0.md).

[Thiết kế UI](design-system/MASTER.md) · [CSDL](docs/database/DATABASE.md) · [Hợp đồng](docs/contracts/CROSS_MODULE_TRANSACTIONS.md) · [Kế hoạch nền tảng](docs/superpowers/plans/2026-12-28-nen-tang-dung-chung-v1.0.md) · [Biên bản kiểm thử](docs/testing/)
