# PostgreSQL 18.7 cho Development

Chạy các lệnh PowerShell tại thư mục chứa `pom.xml`. Dùng Docker Desktop với Linux containers. Mỗi thành viên có database và volume trên máy riêng. Xem [kế hoạch 1.0](../../docs/superpowers/plans/2026-12-28-nen-tang-dung-chung-v1.0.md).

## Khởi tạo

1. Kiểm tra `docker version` có thông tin Server và `docker compose version` hoạt động.
2. Khi chưa có `.env`, chạy `Copy-Item .env.example .env` và đặt `POSTGRES_PASSWORD` riêng trước lần tạo volume đầu tiên. Dùng chuỗi hex ngẫu nhiên 64 ký tự để Compose và Spring đọc giống nhau. Giữ bí mật trong tệp cục bộ. Khi volume đã có dữ liệu, biến khởi tạo chỉ có tác dụng với cụm mới. Nếu đổi mật khẩu, đồng bộ tài khoản PostgreSQL và cấu hình máy.
3. Dùng `COMPOSE_PROJECT_NAME=cpm-dev`. Mặc định PostgreSQL lắng nghe trên máy tại `127.0.0.1:5432`. Nếu cổng bận, đổi `POSTGRES_PORT` trong .env sang cổng trống.

```powershell
docker compose config --quiet
docker compose up -d postgres
docker compose ps
```

Chờ trạng thái healthy. Có thể dùng `docker compose up -d --wait postgres` để đợi tự động. Khi cần chẩn đoán, dùng `docker compose logs --tail 40 postgres`. Kiểm tra thông số mặc định với lệnh sau, thay tên tài khoản và database nếu đã tùy chỉnh.

```powershell
docker compose exec -T postgres psql -U course_project -d course_project_management -c "SELECT current_database(), current_schema(), current_setting('server_encoding'), current_setting('server_version'), current_setting('data_directory');"
docker inspect cpm-dev-postgres-1 --format "{{range .Mounts}}{{.Name}} {{.Destination}}{{end}}"
```

Kỳ vọng database `course_project_management`, schema `public`, UTF8, phiên bản 18.7. Image PostgreSQL 18 lưu cụm tại `/var/lib/postgresql/18/docker` bên dưới điểm gắn `/var/lib/postgresql` của volume `cpm-dev_postgres_data`. Dùng `docker compose stop postgres` để dừng và lệnh up để chạy lại. Giữ volume khi cần giữ dữ liệu.

## Kết nối Spring Boot

Compose đọc .env tại gốc dự án. Spring Boot cần chọn profile trước khi nhập tệp. Trong IDE, chọn thư mục làm việc chứa pom.xml và đặt `SPRING_PROFILES_ACTIVE=dev` trong cấu hình chạy. Maven Wrapper có thể chọn profile trực tiếp như sau.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev" "-Dspring-boot.run.arguments=--spring.main.web-application-type=none"
```

Lệnh kiểm tra mở kết nối, chạy Flyway và Hibernate rồi thoát. Profile dev nhập .env dạng Java properties UTF-8. Biến môi trường JVM ưu tiên cao hơn. Dùng dấu / cho đường dẫn Windows trong tệp. JVM ứng dụng dùng Asia/Ho_Chi_Minh để JDBC gửi tên múi giờ PostgreSQL nhận diện được.

| Profile | Nguồn kết nối |
| --- | --- |
| dev | POSTGRES_HOST, POSTGRES_PORT, POSTGRES_DB, POSTGRES_USER, POSTGRES_PASSWORD từ .env hoặc môi trường |
| docker | Cấp POSTGRES_DB, POSTGRES_USER, POSTGRES_PASSWORD cho ứng dụng ở công việc 09, kết nối postgres:5432 trong mạng Compose |
| prod | Cấp đủ năm biến POSTGRES_* như dev từ môi trường triển khai |
| test | DatabaseStartupTest cấp URL, tên người dùng và mật khẩu theo cổng động của container riêng. Dùng môi trường thử riêng, tránh đặt biến SPRING_DATASOURCE_* toàn máy |

## Kiểm thử độc lập

```powershell
.\mvnw.cmd "-Dtest=DatabaseStartupTest" test
```

Docker Engine cần sẵn sàng. Testcontainers quản lý vòng đời database `course_project_management_test`. Kiểm tra phiên bản, encoding, schema, múi giờ, Flyway, cấu hình Hibernate, dữ liệu còn sau hai lần mở ứng dụng và lỗi xác thực 28P01. Xem kết quả trong `target/surefire-reports/`. Chuỗi migration 33 bảng thuộc công việc 04.
