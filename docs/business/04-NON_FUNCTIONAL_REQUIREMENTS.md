# Yêu cầu chất lượng và điều kiện đo

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §11, 18.3, 20

Truy vết từng NFR tại [mục 17.2](08-TRACEABILITY_MATRIX.md#nfr). Phân biệt chỉ tiêu đề xuất của NFR04 và chiều rộng đề xuất của NFR05 với các điều kiện nghiệm thu đã xác nhận.

## 11. Yêu cầu phi chức năng

| Mã | Yêu cầu và cách kiểm chứng |
| --- | --- |
| NFR01 | BCrypt, mật khẩu mới 10–15 ký tự và có ít nhất 1 chữ số (tối đa 72 byte UTF-8), đổi mật khẩu tạm, hết phiên sau 30 phút không hoạt động và kiểm tra quyền ở máy chủ theo mục 3.2–3.3. Kiểm tra đăng nhập, khóa tài khoản, phạm vi đọc/ghi/tải tệp. Thiết kế chi tiết bảo vệ yêu cầu thay đổi dữ liệu theo cơ chế xác thực được chọn. |
| NFR02 | Chỉ nhận PDF/ZIP trong giới hạn. Kiểm tra nội dung định dạng, lưu bằng khóa do máy chủ sinh ở kho riêng, tải sau kiểm tra quyền. Kiểm chứng lỗi tệp, truy cập trái phạm vi và lỗi lưu một phần. |
| NFR03 | Bảo đảm giao dịch, chống gửi lặp, kiểm soát phiên bản và toàn vẹn liên bảng theo mục 3.18. Kiểm chứng cạnh tranh ghi trên CSDL mục tiêu. |
| NFR04 | Mục tiêu đề xuất gồm 500 Sinh viên trong 10 lớp đang hoạt động ở giai đoạn đăng ký. Mỗi lớp có 50 Sinh viên, 10 nhóm đang hoạt động gồm 3 thành viên, 30 Sinh viên đã có nhóm và 20 Sinh viên chưa có nhóm. Tổng cộng có 100 nhóm, 300 Sinh viên đã có nhóm và 200 Sinh viên chưa có nhóm. Bố trí năng lực hướng dẫn ở mỗi lớp theo mục 3.9. Bài đo đọc gồm trang 20 dòng, 20 phiên đồng thời, mục tiêu p95 dưới 2 giây, loại trừ truyền tệp và lần khởi động lạnh. Xác nhận chỉ tiêu trước khi dùng để nghiệm thu. Khi đo, ghi cấu hình, kịch bản, dữ liệu và kết quả. |
| NFR05 | Giao diện tiếng Việt, nhãn rõ, trạng thái đọc được bằng chữ và thao tác được bằng bàn phím. Chiều rộng 390 px là mục tiêu đề xuất. Kiểm tra các biểu mẫu, lỗi và trạng thái rỗng trên kích thước đã xác nhận. |
| NFR06 | Sao lưu và khôi phục nhất quán CSDL và kho tệp. Kiểm tra phục hồi bộ dữ liệu mẫu, gồm lịch sử, tệp và kết quả công bố. |
| NFR07 | Tách trách nhiệm tầng, quản lý thay đổi lược đồ có thứ tự, ghi cách chạy và cấu hình. Kiểm tra dựng môi trường từ bộ bàn giao sạch. |
| NFR08 | Ghi lịch sử theo mục 3.18, gồm người, thời điểm, trạng thái trước/sau và lý do khi cần. Log vận hành lược bỏ mật khẩu, token và dữ liệu nhạy cảm. Kiểm tra khả năng đối chiếu hồ sơ và lịch sử quyết định. |

## Dữ liệu cho bài đo NFR04

Đối với bài đo NFR04, đối chiếu mỗi lớp có 50 Sinh viên, 10 nhóm ba người và 20 Sinh viên chưa có nhóm. Với sĩ số 2–3, mỗi lớp có thể cần đến 25 suất hướng dẫn. Chẳng hạn, ba Giảng viên còn đủ 10 suất mỗi người đáp ứng mức đó. Ghi cấu hình, kịch bản đọc, số phiên, kích thước trang và p95 thực tế. Chỉ tiêu đo tiếp tục ở mức đề xuất cho tới khi được xác nhận.
