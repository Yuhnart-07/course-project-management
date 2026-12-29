# Môi trường phát triển, demo và bàn giao

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §8, 18–19, NFR06–NFR07 · Kiến trúc 1.1

[Hai chế độ Docker](../profiles/devops-docker.md) · [Kiểm thử và demo](../../testing/TESTING_GUIDE.md)

1. Dùng chung một cấu hình Compose cho chế độ phát triển và Full Docker. Mỗi máy có PostgreSQL riêng, cùng phiên bản, migration và dữ liệu mẫu. Lấy cấu hình từ môi trường. Git quản lý tệp mẫu, nguồn và phiên bản phụ thuộc.

2. Chờ PostgreSQL sẵn sàng trước khi khởi động ứng dụng. Flyway cập nhật lược đồ trước khi sử dụng. Nạp dữ liệu mẫu có chủ đích trong môi trường phát triển hoặc demo. Bản chính thức loại stub, fixture và dữ liệu demo.

3. Đối chiếu AT01 từ bộ bàn giao sạch. Khi chuyển môi trường, đối chiếu đường dẫn kho tệp với database. Với AT16, phục hồi cả hai kho, mở lại lịch sử, tải đúng bài và xác minh kết quả công bố.

4. Bàn giao cấu hình mẫu, cách dựng và chạy, tài khoản demo, sao lưu, khôi phục, kịch bản, phiên bản thực tế và bằng chứng theo §19.
