# Phân tầng backend

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §8.2, 16, NFR07 · Kiến trúc 1.1

[Hồ sơ Java](../profiles/backend-java-spring.md) · [12 nhóm xử lý](../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [Cây package](../../architecture/ARCHITECTURE_MAP.md)

1. Đặt mã theo module → nhóm chức năng → tầng. Controller nhận Form DTO, kiểm tra dữ liệu đầu vào và trả View Model. Chỉ nhận trường mà tác nhân được phép nhập. Lấy tài khoản thao tác từ phiên và tra lại phạm vi trên máy chủ.

2. Service điều phối Use Case, kiểm tra quyền và điều kiện, mở giao dịch khi cần, gọi hợp đồng của chủ dữ liệu và lưu lịch sử. Với UC-070, xác minh tư cách tham gia lớp rồi trả tiêu chí ở chế độ chỉ đọc kể cả trước khi lập nhóm.

3. Đặt quy tắc tính điểm, hạn và chuyển trạng thái tại nhóm chức năng sở hữu. Repository chịu trách nhiệm truy cập dữ liệu. Với CRUD đơn giản, chỉ tạo lớp có trách nhiệm cụ thể. Dùng thành phần chung cho thời gian máy chủ, phân trang và xử lý lỗi.

4. Khi quyền hoặc phiên bản đã thay đổi, trả lỗi phù hợp và giữ trạng thái hợp lệ. Kiểm tra qua điểm vào thực tế với cả đối tượng trong và ngoài phạm vi.
