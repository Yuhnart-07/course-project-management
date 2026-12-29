# Kho tệp và phiên bản nộp

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.2, 3.10, 3.18, 16.8–16.9, NFR02, NFR06 · Kiến trúc 1.1

[Mốc nộp](../../business/06-BUSINESS_FLOWS.md#muc-3-10) · [Thứ tự xử lý](../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [Volumes](../profiles/devops-docker.md)

1. Assessment kiểm tra quyền theo nhóm, trạng thái hồ sơ, mốc, lịch hiệu lực và khóa chấm. Xác minh nội dung PDF hoặc ZIP, giới hạn 20 MiB (20.971.520 byte). Máy chủ sinh khóa lưu trữ và giữ tệp ngoài thư mục web công khai. Từng lần tải cần kiểm tra quyền trên đúng phiên bản.

2. Sau kiểm tra quyền, phân giải định danh gửi lặp trước khi kiểm tra phiên bản dự kiến. Với lần nộp mới, lưu tạm, kiểm tra lại điều kiện trong giao dịch và bảo đảm tệp sẵn sàng trước khi xác nhận siêu dữ liệu. Lưu người nộp, lịch tại lúc nộp và phân loại ban đầu.

3. Khi một phần thất bại, bảo toàn phiên bản và trạng thái hợp lệ trước đó. Xác minh kết quả giao dịch chưa rõ trước khi thử lại hoặc dọn tệp. Kiểm tra tham chiếu trước khi dọn tệp mồ côi.

4. Kiểm tra AT07–AT09, AT13–AT14 và AT16, gồm tệp sai định dạng, truy cập ngoài nhóm, đúng thời điểm đóng, hai người nộp cùng phiên bản, mất kết nối và phục hồi đồng bộ tệp với CSDL.
