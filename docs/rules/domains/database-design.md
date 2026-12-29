# Thiết kế dữ liệu và quản lý lược đồ

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §6.2, 14, NFR03, NFR07 · Kiến trúc 1.1

[Danh mục 33 bảng](../../database/DATABASE.md) · [PostgreSQL](../profiles/database-postgresql.md) · [Giao dịch](transaction-and-concurrency.md)

1. Đối chiếu 24 bảng nền và chín bảng bổ sung theo §14.3–14.4. Xác định chủ ghi từ phân công 5.0. Lưu quan hệ giữa module bằng khóa ngoại và định danh tham chiếu. Chuẩn hóa đến 3NF, giữ bản sao lịch sử khi cần diễn giải quyết định tại thời điểm phát sinh.

2. Với mỗi ràng buộc, ghi rõ phần do PostgreSQL bảo đảm, điều kiện phải kiểm tra tại dịch vụ và tập bản ghi cùng tham gia giao dịch. Đối chiếu khóa ghép cùng lớp hoặc hồ sơ, khóa duy nhất có điều kiện và FK lịch sử.

3. Phân biệt ngoại lệ cấp lớp, hồ sơ và Sinh viên. Kiểm tra căn cứ phát sinh, cách ngăn trùng ngoại lệ chưa giải quyết và bằng chứng giải quyết theo từng loại trong §14.4.

4. Mọi thay đổi lược đồ đi qua Flyway. Huy điều phối thứ tự chung. Khi có dữ liệu thật, lập ánh xạ cho cột kế thừa và xác minh phần thiếu căn cứ trước khi chuyển đổi.
