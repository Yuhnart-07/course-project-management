# Giao dịch và thao tác đồng thời

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.18, 14.5, 16.2–16.11, NFR03 · Kiến trúc 1.1

[Điều kiện đầy đủ và xử lý lỗi](../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [Kho tệp](file-storage.md) · [Ngoại lệ](../../business/07-BUSINESS_EXCEPTIONS.md)

1. Service chủ trì xác định tập dữ liệu chịu tác động trước khi ghi. Thống nhất thứ tự khóa cho các luồng giao nhau, sau đó đọc lại quyền, thời gian hiệu lực, trạng thái, tập liên quan, phiên bản và lần chốt. Các thay đổi CSDL và lịch sử thuộc cùng quyết định phải cùng thành công hoặc cùng hủy.

2. Đối chiếu mở đăng ký với dời lịch và kết thúc lớp. Đồng bộ thay danh sách với thao tác trên nhóm nháp và khóa thành viên. Khi nhiều nhóm đủ điều kiện gửi lần đầu, tính cảnh báo trên dữ liệu sau khóa theo §3.5. Kiểm tra cạnh tranh duyệt cùng đề tài, xét cuối đợt và cấp hạn.

3. Đối chiếu thay GVHD với bắt đầu chấm. Tuần tự hóa nộp, gia hạn, khóa chấm và xác nhận thiếu bài. Khi trả lại và công bố cùng một lần chốt, chỉ một thao tác được ghi. Yêu cầu cũ không được chuyển sang lần chốt hoặc phân công khác.

4. Khi người dùng gửi lặp, tuân theo thứ tự xác minh của §16.8 đối với bài nộp. Dùng ràng buộc CSDL bảo vệ tính duy nhất. Kiểm tra từng thứ tự hoàn tất bằng PostgreSQL, đối chiếu cả dữ liệu và nhật ký.
