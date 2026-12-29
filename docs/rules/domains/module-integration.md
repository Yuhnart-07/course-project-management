# Hợp đồng giữa ba module

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.18, 14.5, 16 và phân công 5.0 · Kiến trúc 1.1

[Ranh giới và phối hợp](../../architecture/MODULE_BOUNDARIES.md) · [Yêu cầu xử lý](../../contracts/CROSS_MODULE_TRANSACTIONS.md)

1. Điểm vào liên module là Java interface và DTO trong contracts của bên cung cấp. Entity JPA, Repository và Service nội bộ được sử dụng trong phạm vi chủ quản. Từng chủ dữ liệu thực hiện thao tác ghi thuộc module của mình.

2. Trước khi sử dụng hợp đồng, đối chiếu đầu vào, đầu ra, người có quyền, lỗi, trạng thái và phiên bản cần xác minh, phạm vi khóa và giao dịch. Kiểm tra cả phía gọi và phía cung cấp. Tách thao tác điều phối khỏi thao tác cung cấp dữ liệu để tránh vòng gọi.

3. Assessment giữ lịch, bài nộp và điểm. Registration quản lý thay đổi trạng thái hồ sơ, phân công và ngoại lệ. Academic quản lý lớp, tiêu chí, tài khoản và cơ chế ghi nhật ký. Bên thực hiện nghiệp vụ chịu trách nhiệm ghi lịch sử tương ứng.

4. Thử độc lập bằng stub phát triển hoặc fake kiểm thử theo hợp đồng. Khi tích hợp, kiểm chứng quyền, rollback, cạnh tranh và dữ liệu thực qua các module thật. Chữ ký cụ thể và thứ tự khóa thuộc bước 3.
