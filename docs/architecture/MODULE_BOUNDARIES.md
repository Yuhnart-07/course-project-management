# Ranh giới module và trách nhiệm tích hợp · 1.1

[Kiến trúc dự án](PROJECT_ARCHITECTURE.md) · [Cấu trúc thư mục](ARCHITECTURE_MAP.md) · [Phân công 5.0](../../REQUIREMENTS.md)

## 1. Quyền sở hữu

| Module | Chủ trì | Nhóm chức năng | UC | Bảng | Ca nghiệm thu |
| --- | --- | --- | ---: | ---: | ---: |
| `assessment` | Trần Huy | Lịch nộp, gia hạn, bài nộp và phiên bản, phản hồi, chấm, trả lại và công bố | 21 | 10 | 43 |
| `registration` | Nguyễn Đức Vinh | Danh sách sinh viên trong lớp, nhóm, đề tài, đăng ký, xét duyệt, phân công, kết thúc hồ sơ và ngoại lệ | 20 | 13 | 47 |
| `academic` | Trần Thảo Nhi | Tài khoản, xác thực, danh mục, lớp, tiêu chí, tra cứu, thống kê, xuất CSV và nhật ký | 29 | 10 | 40 |
| **Tổng** | | | **70** | **33** | **130** |

Danh sách bảng, từng UC, trang UI và ca AT theo [phân công chính thức](../../REQUIREMENTS.md). Mỗi người quản lý package Java, template, JavaScript, CSS, test và migration thuộc dữ liệu của mình. Phân công lập trình độc lập với quyền tác nhân tại mục 3.3 của Rule.

| Phần chung | Người điều phối và ranh giới |
| --- | --- |
| Build, cấu hình, Docker, tích hợp, thứ tự migration | Huy điều phối. Chủ module chuẩn bị thay đổi, dữ liệu mẫu và kiểm thử phần mình. |
| Layout, fragment, CSS nền, JavaScript dùng chung | Huy chuẩn bị Base UI, trang đăng nhập mẫu, CRUD mẫu và hướng dẫn. Chủ module viết nội dung trang theo UI01–UI11. |
| Spring Security | Huy chuẩn bị hạ tầng và cách lấy người dùng hiện tại. Nhi quản lý đăng nhập, mật khẩu, tài khoản và phiên. Chủ chức năng kiểm tra quyền theo đối tượng. |
| Nhật ký | Nhi cung cấp cơ chế ghi `audit_logs`. Người thực hiện thao tác ghi lịch sử nghiệp vụ của module mình trong giao dịch liên quan. |
| Tra cứu và dashboard | Nhi dựng trang và xuất CSV. Huy và Vinh cung cấp dữ liệu thuộc phạm vi đã kiểm quyền. |
| Tiện ích kỹ thuật | `shared` chứa phân trang, lỗi, thông báo, validation chung và thời gian máy chủ. Quy định về điểm, hạn, sĩ số và trạng thái thuộc module nghiệp vụ. |

## 2. Giao tiếp qua hợp đồng

Module gọi chỉ phụ thuộc vào `contracts/` và `contracts/dto/` của bên cung cấp. Entity JPA, Repository và Service nội bộ thuộc phạm vi riêng. Bảng liên module dùng khóa ngoại PostgreSQL, mã Java tham chiếu bằng định danh. Mọi thao tác ghi đi qua chủ dữ liệu. Truy vấn tổng hợp cần thống nhất phạm vi quyền và hình thức lấy dữ liệu theo tập ở bước 3.

| Bên cung cấp | Năng lực cần công khai | Bên sử dụng |
| --- | --- | --- |
| Academic | Tài khoản, phạm vi lớp, kế hoạch, giảng viên thuộc lớp, tiêu chí đã khóa và ghi nhật ký | Huy và Vinh theo từng luồng |
| Registration | Danh sách lớp, nhóm, hồ sơ, phân công, định mức và ngoại lệ. Chuyển trạng thái `projects` và kết thúc phân công khi đáp ứng điều kiện | Huy và Nhi theo từng luồng |
| Assessment | Lịch hiệu lực, tình trạng bài nộp, căn cứ chấm, cập nhật trách nhiệm chấm khi thay GVHD và kết quả được phép xem | Vinh và Nhi theo từng luồng |

Bước 3 đã đặc tả [lược đồ](../database/schema.dbml), [migration](../database/MIGRATION_GUIDE.md) và [các hợp đồng, thứ tự khóa và phạm vi giao dịch](../contracts/CROSS_MODULE_TRANSACTIONS.md). Tách dịch vụ điều phối khỏi phần cung cấp dữ liệu để tránh hai service gọi vòng vào nhau. Ví dụ khi Huy công bố điểm, thao tác đóng phân công của Vinh nhận đủ căn cứ trong giao dịch và tránh gọi ngược lại luồng công bố.

## 3. Giao dịch liên module

| Tình huống | Chủ trì | Điều kiện cần bảo toàn |
| --- | --- | --- |
| Kích hoạt lớp, mở đăng ký và điều chỉnh kế hoạch | Nhi | Đối chiếu lịch nộp của Huy, danh sách, năng lực và ngoại lệ của Vinh. Kiểm tra lại dưới khóa lớp, ghi mốc mở thực tế và khóa cấu hình khi mở thành công. |
| Sửa danh sách khi nhóm gửi đăng ký | Vinh | Dùng trạng thái lớp từ Nhi. Đồng bộ nhóm nháp, đại diện và lời mời. Bảo toàn thành viên nếu lượt gửi đầu đã khóa nhóm. |
| Phân công muộn | Vinh | Huy xác định lịch hiệu lực và cơ hội nộp đúng hạn. Nhi xử lý điều chỉnh vượt kế hoạch theo quyền. Phân biệt nguyên nhân chậm và ngoại lệ điều phối. |
| Thay GVHD đang chấm | Vinh | Huy giữ bài khóa, bảng Nháp và nguồn gốc điểm, cập nhật trách nhiệm chấm và dấu rà soát trong cùng giao dịch thay phân công. |
| Nộp, gia hạn và bắt đầu chấm | Huy | Đồng bộ với trạng thái hồ sơ của Vinh. Chọn bản cuối kỳ hợp lệ mới nhất kể cả bản nộp đúng thời điểm đóng. Chỉ bắt đầu chấm sau khi đóng. |
| Chốt, trả lại và công bố | Huy | Vinh chuyển trạng thái hồ sơ và kết thúc phân công khi công bố. Kiểm tra đúng lần chốt, chỉ một thao tác trả hoặc công bố cạnh tranh được ghi. |
| Xác nhận Không hoàn thành hoặc chưa tham gia | Vinh | Kiểm tra đúng căn cứ, hạn, ngoại lệ và mốc mở thực tế theo trường hợp. Huy cung cấp bằng chứng bài nộp và cơ hội nộp khi cần. |
| Kết thúc lớp | Nhi | Đối chiếu toàn bộ sinh viên, hồ sơ, phân công, ngoại lệ và kết quả liên quan dưới phạm vi khóa quy định trước khi đóng lớp. |

Các điều kiện đầy đủ theo mục 3, 14.5 và 16 của Rule. Mỗi thao tác phải xử lý yêu cầu lặp và dữ liệu người dùng đã xác nhận nhưng hiện hết hiệu lực. Các thay đổi cùng giao dịch CSDL phải cùng thành công hoặc cùng hủy.

## 4. Phát triển độc lập và kiểm thử

- Huy cần lớp, nhóm đã khóa, hồ sơ đang thực hiện, GVHD và tiêu chí đã khóa. Kiểm tra các phiên bản nộp, khóa bài, chốt, trả lại và công bố.
- Vinh cần tài khoản, lớp đã mở đăng ký, lịch và giảng viên. Kiểm tra từ phân bổ sinh viên đến phân công GVHD.
- Nhi cần tài khoản các vai trò, lớp ở các trạng thái, hồ sơ, phân công, bài nộp và kết quả mẫu. Kiểm tra cấu hình, mở lớp, tra cứu, xuất dữ liệu và kết thúc lớp.

Khi phụ thuộc chưa sẵn sàng, dùng stub trong `src/dev` để thử giao diện hoặc fake trong `src/test` để kiểm thử tự động. Đối chiếu hợp đồng với triển khai thật trước khi tích hợp. Các ca về khóa, cạnh tranh, rollback và tính nhất quán cần chạy trên PostgreSQL với các module thật. Bằng chứng nghiệm thu ghi theo mã AT và người chủ trì trong [bảng phân công](../../REQUIREMENTS.md#phân-công-nghiệm-thu).
