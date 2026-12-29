# Xử lý sự cố thường gặp

[Trang chủ](../../README.md) · [Bắt đầu](GETTING_STARTED.md) · [Docker](DOCKER_GUIDE.md) · [Backend](BACKEND_GUIDE.md)

Tổng hợp các lỗi đã tái hiện và xác minh trong quá trình dựng nền tảng (Công việc 01–09) cùng cách chẩn đoán theo nguyên nhân gốc.

## 1. Docker Desktop không chạy hoặc không tìm thấy `docker`

- **Biểu hiện**: `docker version` báo không tìm thấy lệnh hoặc không kết nối được daemon.
- **Cách xử lý**:
  1. Mở **Docker Desktop** bằng đúng tài khoản Windows đã cài đặt, chờ Engine chuyển sang trạng thái Running (Linux containers / WSL 2).
  2. Kiểm tra lại `docker version`, `docker compose version` và `docker context show` (kỳ vọng `desktop-linux`).
  3. Lưu ý cả Docker Compose và **Testcontainers** đều cần Docker Engine hoạt động.

## 2. Lỗi múi giờ `FATAL: invalid value for parameter "TimeZone": "Asia/Saigon"`

- **Nguyên nhân**: Một số JVM trên Windows gửi tên múi giờ cũ `Asia/Saigon`, bị PostgreSQL 18.7 từ chối.
- **Cách xử lý**: Khởi động ứng dụng qua `CourseProjectApplication.application()` (đã đặt `TimeZone.setDefault` về `Asia/Ho_Chi_Minh`). Trong container Docker, biến `TZ=Asia/Ho_Chi_Minh` đã được khai báo sẵn. Khi viết test JDBC/Flyway độc lập, đặt múi giờ về `Asia/Ho_Chi_Minh` trước khi mở kết nối và khôi phục trong `@AfterAll`.

## 3. PostgreSQL báo `SQL State : 28P01` (`password authentication failed`)

- **Nguyên nhân**: `POSTGRES_PASSWORD` trong `.env` khác với mật khẩu đã dùng khi khởi tạo volume `postgres_data` lần đầu (PostgreSQL chỉ áp dụng `POSTGRES_PASSWORD` khi tạo cụm dữ liệu mới).
- **Cách xử lý**:
  - Khôi phục đúng `POSTGRES_PASSWORD` đã dùng lúc tạo volume, **hoặc** đổi mật khẩu tài khoản trong PostgreSQL đang chạy, **hoặc** tạo project/volume mới nếu là dữ liệu thử có thể bỏ. Không xóa nhầm volume `cpm-dev_postgres_data` khi đang có dữ liệu phát triển.

## 4. Lỗi xung đột cổng (`port is already allocated` / `Bind for 127.0.0.1:5432|8080 failed`)

- **Nguyên nhân**: Một container hoặc tiến trình khác đang giữ cổng `5432` hoặc `8080` (ví dụ đang chạy `cpm-dev-postgres-1` nhưng lại khởi động `cpm-demo` trên cùng cổng `5432`).
- **Cách xử lý**:
  - Dừng môi trường cũ trước khi dùng lại cổng (`docker compose stop postgres`, không dùng `-v`), **hoặc** đổi `POSTGRES_PORT` / `APP_PORT` trong tệp `.env` của môi trường thử sang cổng trống (lưu ý cổng `5433` có thể đang dùng bởi dự án khác).

## 5. Lỗi `Run npm run build:css before packaging`

- **Nguyên nhân**: Sau khi chạy `.\mvnw.cmd clean`, thư mục `target/generated-resources/static/css/app.css` bị xóa nên `maven-enforcer-plugin` (`require-ui`) chặn pha đóng gói.
- **Cách xử lý**: Luôn chạy `npm run build:css` **sau** `clean` và **trước** `package`/`verify`. Không chép `app.css` vào `src/`.

## 6. Lỗi `SUBMISSION_STORAGE_ROOT is required` hoặc `FILE_STORAGE_FAILED` lúc khởi động

- **Nguyên nhân**:
  - Đường dẫn kho tệp trống, là đường dẫn tương đối (`relative/storage`), nằm bên trong thư mục làm việc của ứng dụng (`/app/...` hoặc trong `course-project-management/`), không có quyền ghi, đi qua symlink hoặc phân vùng không hỗ trợ hard-link.
  - Trong Full Docker, truyền nhầm biến `SUBMISSION_STORAGE_ROOT` dạng đường dẫn Windows thay vì dùng `DOCKER_SUBMISSION_STORAGE_ROOT=/var/lib/course-project/storage`.
- **Cách xử lý**:
  - Development: đặt `SUBMISSION_STORAGE_ROOT` là đường dẫn tuyệt đối ngoài thư mục mã nguồn (ví dụ `D:/cpm-private/submission_storage`).
  - Full Docker: giữ mặc định `DOCKER_SUBMISSION_STORAGE_ROOT=/var/lib/course-project/storage` khớp với mount volume `submission_storage`.

## 7. Lỗi nạp CPM01 (`Ambiguous seed mode` hoặc còn tệp `temporary/seed.pending`)

- **Nguyên nhân**:
  - Bật `DEMO_SEED=true` nhưng kích hoạt nhiều hơn 1 Spring profile, hoặc dùng bản build mặc định/`prod` (không có `/seed-dev.mode` hay `/seed-docker.mode`).
  - Lần nạp trước bị ngắt giữa chừng để lại `temporary/seed.pending`, hoặc dữ liệu đã bị sửa đổi sau khi nạp nhưng vẫn bật `DEMO_SEED=true`.
- **Cách xử lý**:
  - Chỉ bật `DEMO_SEED=true` trên bản build `-Pdev` (profile `dev`) hoặc `-Pdemo` (profile `docker`). Sau khi nạp xong, đặt lại `DEMO_SEED=false`.
  - Khi còn `seed.pending`, kiểm tra trạng thái giao dịch và đối chiếu cặp CSDL–kho tệp gốc theo mục **Nạp CPM01** trong [BACKEND_GUIDE.md](BACKEND_GUIDE.md); không tự ý xóa `seed.receipt` để ép nạp lại.

## 8. Truy cập `http://localhost:8080/` hoặc `/login` nhận `403`

- **Nguyên nhân**: Ở mốc nền tảng M3, module Academic (UI01 đăng nhập thật) chưa triển khai nên `SecurityConfig` cố ý chỉ mở 6 tài nguyên tĩnh công khai (`/css/app.css`, `/images/brand/logo.svg`, 3 tệp font Inter và icon Font Awesome) và chặn `403` với khách trên mọi đường dẫn khác.
- **Cách kiểm tra đúng**: Kiểm tra `http://127.0.0.1:8080/css/app.css` trả `200 text/css`; để xem 6 mẫu giao diện, dùng `npm run preview:ui` tại `http://127.0.0.1:4173/`.

## 9. Cảnh báo Maven `HTTP 401` hoặc `@parcel/watcher`

- Maven có thể in cảnh báo `HTTP 401` khi quét metadata tiền tố plugin bên ngoài; nếu kết thúc `BUILD SUCCESS` thì không ảnh hưởng.
- `npm ci` có thể cảnh báo script cài đặt của `@parcel/watcher`; kiểm tra `npm run watch:css` cập nhật tệp `app.css` như hướng dẫn ở [FRONTEND_GUIDE.md](FRONTEND_GUIDE.md).
