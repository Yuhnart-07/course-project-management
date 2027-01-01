# Xác thực và phân quyền theo đối tượng

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.2–3.3, 3.14, 16.1, 16.12, NFR01, NFR08 · Kiến trúc 1.1

[Ma trận quyền](../../business/01-ACTORS_AND_PERMISSIONS.md) · [Tài khoản và giới hạn](../../business/02-BUSINESS_RULES.md) · [Nghiệm thu](../../testing/ACCEPTANCE_MATRIX.md)

1. Phòng Giáo vụ cấp tài khoản cá nhân và cấp lại mật khẩu tạm. Áp dụng BCrypt và kiểm tra mật khẩu mới 10–15 ký tự, có ít nhất 1 chữ số (tối đa 72 byte UTF-8). Buộc đổi mật khẩu tạm trước khi tác nghiệp. Phiên hết hạn sau 30 phút không hoạt động. Kiểm tra khóa tài khoản, kể cả khi còn phân công hoặc quyền lịch sử.

2. Spring Security bảo vệ phiên và CSRF cho yêu cầu thay đổi dữ liệu. Academic quản lý tài khoản, mật khẩu và phiên. Từng service xác minh quyền cho hành động và đối tượng ở máy chủ. Kiểm tra đúng lớp, nhóm, hồ sơ, phân công, phiên bản hoặc lần chốt ngay cả khi định danh do giao diện gửi lên.

3. Đối chiếu riêng từng vai trò kiêm nhiệm. Khi thay Giảng viên phụ trách, kiểm tra lại quyền phụ trách và quyền hướng dẫn. Khi hồ sơ kết thúc, dùng phân công cuối cùng để xác định quyền lịch sử theo §3.14.

4. Lọc trước khi tổng hợp, xuất hoặc tải. Bảo vệ điểm nháp, lần chốt và kết quả đã công bố theo ma trận §3.3. Sinh viên chỉ xem kết quả của chính mình sau công bố. Xuất CSV theo phạm vi được phép, xử lý giá trị có thể bị bảng tính hiểu là công thức.

5. Ghi tài khoản, thời điểm, trạng thái trước và sau, lý do khi cần. Lược mật khẩu, token và dữ liệu nhạy cảm khỏi log vận hành. Kiểm tra AT08, AT12, AT13, AT15 và AT17.
