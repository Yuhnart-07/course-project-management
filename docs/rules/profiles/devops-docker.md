# Docker Compose cho phát triển và demo

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · Kiến trúc 1.1 · [Công nghệ và phiên bản](../../../TECHNOLOGY_PROFILE.md) · RULE_ver12 §8, 14–16, 18–19

Thiết kế dùng `docker-compose.yml` ở gốc và `docker/app/Dockerfile`. Các lệnh dưới đây mô tả bộ khung đích. Tra [phiên bản](../../../TECHNOLOGY_PROFILE.md) và [kiến trúc vận hành](../../architecture/PROJECT_ARCHITECTURE.md#5-hai-chế-độ-chạy-docker).

**Development.** Chạy `docker compose up -d postgres`. Dùng JDK và Maven Wrapper trên máy với profile `dev`. Cài dependency CSS từ tệp khóa bằng `npm ci`, chạy `npm run watch:css`. Kết nối PostgreSQL qua cổng công bố và cấu hình kho tệp riêng trên máy.

**Full Docker.** Chạy `docker compose up --build -d`. Build CSS rồi đóng gói JAR. Service `app` dùng profile `docker`, kết nối service `postgres` sau kiểm tra sẵn sàng. PostgreSQL lưu dữ liệu trong `postgres_data`, ứng dụng lưu bài nộp trong `submission_storage`. Bật seed riêng khi cần demo.

Truy cập dự kiến tại `http://localhost:8080`. Khi chuyển chế độ, tránh xung đột cổng và bảo đảm kho tệp khớp với dữ liệu PostgreSQL. Đối chiếu cả hai chế độ bằng AT01 và thử phục hồi đồng bộ bằng AT16.

[Vận hành và bàn giao](../domains/devops-deployment.md) · [Kho tệp](../domains/file-storage.md)
