# Giao diện dùng chung và trang nghiệp vụ

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.3, 10.2, 15, NFR05 · Kiến trúc 1.1

[11 nhóm UI](../../guides/FRONTEND_GUIDE.md) · [Biểu mẫu](../../business/03-FUNCTIONAL_REQUIREMENTS.md) · [Thymeleaf và Tailwind](../profiles/frontend-thymeleaf-tailwind.md)

1. Xác định mã UI, chủ trang, tác nhân và mã biểu mẫu. Dùng lại layout, điều hướng và fragment của Huy. Đặt thành phần chỉ dùng trong một chức năng cạnh trang đó. Khi hai module cùng xuất hiện trên một màn hình, theo phân công UI01–UI11.

2. Hiển thị nhãn, lỗi nhập liệu, trạng thái bằng chữ và danh sách rỗng bằng tiếng Việt. Kiểm tra thao tác bàn phím. Giữ dữ liệu nhập còn được phép hiển thị khi ghi thất bại. Khi mất quyền, loại dữ liệu của đối tượng khỏi nội dung trả về.

3. Máy chủ tính các thao tác được phép theo phiên, quan hệ và trạng thái hiện tại. Kiểm tra lại khi gửi biểu mẫu dù nút đã bị ẩn. Ví dụ khi Sinh viên chuyển từ tra cứu sang đăng ký, Registration xác minh lại điều kiện gửi.

4. Kiểm tra kích thước giao diện theo mục tiêu đã xác nhận. Chiều rộng 390 px của NFR05 vẫn là đề xuất.
