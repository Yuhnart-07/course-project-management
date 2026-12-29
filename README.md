# Hệ thống quản lý đồ án môn học · Đề tài 33

Ứng dụng web **Modular Monolith** (Java 17, Spring Boot 4.2.0, Spring MVC, Thymeleaf, Tailwind CSS 4.3.5, Spring Security, Spring Data JPA, Flyway, PostgreSQL 18.7) phục vụ ba module nghiệp vụ độc lập theo [Phân công 5.0](REQUIREMENTS.md) và [Kiến trúc 1.1](docs/architecture/PROJECT_ARCHITECTURE.md).

| Module | Phụ trách | Package | UC | Bảng | Ca AT |
| --- | --- | --- | ---: | ---: | ---: |
| **M1 · Assessment** | Trần Huy (`N23DCCN095`) | `assessment` | 21 | 10 | 43 |
| **M2 · Registration** | Nguyễn Đức Vinh (`N23DCCN136`) | `registration` | 20 | 13 | 47 |
| **M3 · Academic** | Trần Thảo Nhi (`N23DCCN180`) | `academic` | 29 | 10 | 40 |

## Tài liệu hướng dẫn

| Tài liệu | Nội dung |
| --- | --- |
| [GETTING_STARTED.md](docs/guides/GETTING_STARTED.md) | Kiểm tra công cụ, thiết lập `.env`, dựng mới từ bản sao sạch, lệnh test theo từng thành viên |
| [DOCKER_GUIDE.md](docs/guides/DOCKER_GUIDE.md) | Hai chế độ Development & Full Docker, cơ chế `APP_BUILD_MODE`/`DEMO_SEED`, sao lưu & phục hồi đồng bộ |
| [BACKEND_GUIDE.md](docs/guides/BACKEND_GUIDE.md) | Hợp đồng liên module, bảo mật phiên/CSRF, kho tệp cục bộ, nạp CPM01, 9 stub phát triển |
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
.\mvnw.cmd -B -ntp -Pdev "-Dtest=ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest" test
```

Kiểm tra mẫu BM01, BM02.2 và trình duyệt Chrome:

```powershell
.\mvnw.cmd -B -ntp "-Dtest=LoginTemplateTest,SemesterExampleTest,LayoutRenderingTest,UiResourceTest,UiFormTest" test
$env:UI_CHECK_08 = '1'
npm run test:ui
Remove-Item Env:UI_CHECK_08
```

## Trạng thái nền tảng (M3) và phạm vi tiếp theo (M4)

- **Đã hoàn tất trên máy Huy (Công việc 01–10)**: Maven Wrapper, Docker Compose (`cpm-dev` và Full Docker `prod`/`demo`), 18 hợp đồng (57 phương thức), 16 migration Flyway (33 bảng, 298 cột, 78 FK, 6 chỉ mục duy nhất có điều kiện, 14 chỉ mục truy vấn), bộ seed CPM01 (13 SQL, 26 tệp), Spring Security + 5 trang lỗi + kho bài nộp, Base UI 1.0, mẫu BM01/BM02.2, 9 stub phát triển, sao lưu & phục hồi đồng bộ DB + kho tệp.
- **Chưa triển khai (thuộc các module nghiệp vụ & M4)**: Đăng nhập thật UI01 (nên khách truy cập `/` hoặc `/login` hiện nhận `403`, còn 6 tài nguyên tĩnh công khai trả `200`), 70 Use Case thật, 11 luồng giao dịch liên module thật và nghiệm thu 23 nhóm AT / 130 ca chi tiết.

[Thiết kế UI](design-system/MASTER.md) · [CSDL](docs/database/DATABASE.md) · [Hợp đồng](docs/contracts/CROSS_MODULE_TRANSACTIONS.md) · [Kế hoạch nền tảng](docs/superpowers/plans/2026-12-28-nen-tang-dung-chung-v1.0.md) · [Biên bản kiểm thử](docs/testing/)
