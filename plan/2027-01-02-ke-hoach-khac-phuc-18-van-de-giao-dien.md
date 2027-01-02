# Kế hoạch khắc phục 18 vấn đề giao diện trên máy tính

**Bản 1.0 · 02/01/2027 · Chờ duyệt**
Phạm vi gồm phần dùng chung, Đánh giá, Đăng ký và Quản lý đào tạo. Tài liệu này bổ sung cho [kế hoạch giao diện hiện hành](2027-01-01-ke-hoach-dong-bo-giao-dien-ptit.md), giữ riêng [bản gốc 1.3](2027-01-01-ban-goc-da-duyet-1.3.md).

## 1. Trải nghiệm dự kiến sau khi sửa

Mở hệ thống, người dùng nhận ra ngay **đang ở lớp nào, việc nào cần làm và bấm vào đâu**. Khi quay lại từ một trang chi tiết, họ tiếp tục được công việc ở đúng lớp, đúng bộ lọc. Khi hồ sơ kết thúc, các trang chuyển sang tra cứu lịch sử theo quyền.

Đợt rà soát trước ghi nhận 111 lượt mở trang thuộc 42 dạng đường dẫn với 7 tài khoản thử. Đây là mốc đối chiếu ban đầu. Những thay đổi và ca nghiệm thu dưới đây đều là đề xuất. Số thứ tự 1–18 khớp báo cáo rà soát và chỉ dùng trong tài liệu.

### Ba lựa chọn đề nghị duyệt cùng kế hoạch

| Nội dung | Phương án đề xuất | Tác động người dùng sẽ thấy |
|---|---|---|
| Lớp mặc định | Ưu tiên liên kết có lớp hợp lệ, sau đó lớp đang xem trong phiên, rồi lớp đang hoạt động. Phiên mới chọn lại theo trạng thái. | Vẫn mở được liên kết lịch sử. Khi đăng nhập mới, lớp đã kết thúc không che lớp đang học. |
| Công việc đầu trang | Hiển thị theo vai trò trong lớp đang chọn. Các trang quản lý có phạm vi toàn hệ thống ghi rõ “Tất cả lớp”. | Mỗi số đếm có phạm vi rõ. Chuyển lớp sẽ thay cả danh sách việc và thống kê. |
| Dữ liệu trình diễn | Dùng họ tên hư cấu và mô tả tự nhiên khi nạp bộ mẫu mới. Với dữ liệu mẫu đang dùng, cần duyệt riêng danh sách bản ghi trước khi cập nhật. | Tài khoản đăng nhập cũ tiếp tục dùng được. Chỉ sửa bộ nạp mẫu thì tên trên cơ sở dữ liệu đã nạp vẫn như cũ. |

### Học từ các hệ thống đào tạo

| Thực hành tham khảo | Ứng dụng vào đồ án | Mục |
|---|---|---|
| [Canvas – Danh sách việc của giảng viên](https://community.instructure.com/en/instructure/kb/articles/662821-how-do-i-use-the-to-do-list-and-sidebar-in-the-dashboard-as-an-instructor) phân biệt công việc theo vai trò và có đường vào tác vụ. | Đặt việc cần duyệt, phân công hoặc chấm ở đầu trang. Bấm vào việc mở danh sách hoặc hồ sơ tương ứng theo quyền. | 5, 14, 15, 17 |
| [Moodle – Dòng thời gian](https://docs.moodle.org/405/en/Timeline_block) tổng hợp hạn và giới hạn hoạt động theo quyền truy cập. | Sắp lịch nhóm theo hạn hiệu lực, tách việc sắp tới, quá hạn còn được nộp và việc đã xong. Lớp kết thúc ưu tiên lịch sử. | 1, 3, 4, 14 |
| [Google Classroom – Theo dõi bài làm](https://support.google.com/edu/classroom/answer/9157286?hl=en) đặt trạng thái, hạn và chi tiết bài cạnh nhau. | Mỗi mốc cho biết tình trạng bài, cửa sổ nhận bài và đường xem phiên bản, phản hồi. Đồng bộ cách đọc trạng thái giữa các trang. | 4, 6, 16, 18 |

Áp dụng các cách tổ chức thông tin này trong phạm vi quyền và dữ liệu của đồ án. Không tạo thêm trạng thái nghiệp vụ, hạn nộp hay quy tắc chấm điểm.

## 2. Bố cục chung và ví dụ để duyệt

Giữ gam đỏ **#BC2626**, xanh đậm **#051A53**, nền **#F3F4F7**, thẻ trắng và tên “Đồ án môn học”. Không dùng logo PTIT. Thanh bên giữ vị trí điều hướng, thanh trên hiển thị lớp và tài khoản. Mỗi vùng ưu tiên một thao tác chính. Dùng chữ đi kèm màu để phân biệt trạng thái. Hiệu ứng chuyển màu, mở chi tiết và phản hồi nhấn ngắn, hỗ trợ giảm chuyển động, giữ điểm tập trung bàn phím.

**Từ trên xuống dưới trên Bảng điều khiển**

1. Tên môn, lớp, học kỳ và trạng thái lớp. Bộ chọn lớp nằm trên thanh trên. Tài khoản góc phải mở Thông tin cá nhân, Đổi mật khẩu và Đăng xuất.
2. Việc cần xử lý hoặc lịch gần nhất. Nếu lớp đã kết thúc, thay vùng này bằng kết quả và lối vào lịch sử.
3. Các số liệu phục vụ quyết định của vai trò hiện hành. Tách công việc của lớp và công việc hướng dẫn của chính giảng viên kiêm nhiệm.
4. Chi tiết, báo cáo và bộ lọc đặt cạnh dữ liệu chúng điều khiển. Các bảng dài cuộn trong vùng bảng. Nút và nội dung quan trọng vẫn dùng được khi thu nhỏ cửa sổ.

| Vai trò | Nội dung đầu tiên | Đích khi bấm |
|---|---|---|
| Giáo vụ | Bảng điểm chờ kiểm tra, thiếu nguồn lực, ngoại lệ cần đối chiếu trong quyền quản lý | Hàng chờ công bố đúng lớp, trang điều phối hoặc chi tiết lớp |
| Giảng viên phụ trách | Hồ sơ chờ duyệt, nhóm chưa phân công, hạn xét duyệt | Hàng chờ xét duyệt, bảng phân công, lịch lớp |
| Giảng viên hướng dẫn | Nhóm đang hướng dẫn, bài đã nộp, bảng điểm chờ chấm theo phân công | Hồ sơ nhóm, bài nộp hoặc màn hình chấm được phép mở |
| Sinh viên | Nhóm, đề tài và giảng viên khi đã xác định, bước đăng ký tiếp theo, mốc sắp đến, kết quả đã công bố | Nhóm, hồ sơ, bài nộp hoặc điểm của chính mình |

**Ví dụ dựa trên phiên thử ngày 01/01/2027, giờ Việt Nam**. Những con số chỉ dùng minh họa bố cục.

- Giáo vụ chọn L05 sẽ thấy “2 bảng điểm chờ kiểm tra” kèm nút **Mở hàng chờ**. Với L06 đã kết thúc, ưu tiên “5 hồ sơ đã công bố” và **Xem kết quả**. Một bài thiếu trong lịch sử L06 không trở thành việc mới.
- Giảng viên phụ trách L03 thấy “3 hồ sơ chờ xét duyệt” và nút **Xét duyệt hồ sơ**. Các mốc chưa có bài nằm sau phần này.
- Sinh viên thuộc Nhóm 1, L05 thấy **Báo cáo cuối kỳ · Chưa nộp · Hạn 03/01/2027 10:00**. Bên dưới là “Nhận bài trễ đến 05/01/2027 10:00”. Báo cáo tiến độ đã nộp đúng hạn nằm trong phần đã nộp. Chỉ người đủ điều kiện mới thấy thao tác nộp.

## 3. Sáu vấn đề ưu tiên cao

### 1. Chọn đúng lớp khi vào hệ thống · Quản lý đào tạo

- Thay cách lấy phần tử đầu danh sách trong `DashboardService` bằng quy tắc lựa chọn thống nhất. Xét các lớp được phép xem. Nếu liên kết chỉ rõ lớp ngoài quyền, trả lỗi theo quy định. Không tự chuyển sang lớp khác để che lỗi.
- Khi thiếu lớp trên đường dẫn, dùng lớp hợp lệ gần nhất trong phiên của đúng tài khoản. Nếu không có, lần lượt xét Đang hoạt động, Chuẩn bị, Đã kết thúc. Trong cùng trạng thái, giữ thứ tự hiện có để kết quả ổn định. Không có lớp thì giải thích tình trạng và chỉ hiện chức năng còn dùng được.
- Chỉ ghi nhớ sau khi mở lớp thành công. Xóa lựa chọn khi đăng xuất, đổi người dùng hoặc mất quyền. Liên kết trong từng thẻ trình duyệt mang lớp cụ thể để hai thẻ có thể xem hai lớp khác nhau.
- **Đạt khi** đăng nhập thường đến Bảng điều khiển, mật khẩu tạm đến bước bắt buộc rồi về Bảng điều khiển. Giáo vụ có L05 đang hoạt động và L06 đã kết thúc vào một lớp đang hoạt động. Người chỉ có lớp cũ vẫn truy cập được lịch sử. Thử thêm người chỉ có lớp chuẩn bị và người chưa có lớp.

### 2. Duy trì lớp khi chuyển trang · Cả ba module

- Lập bảng đối chiếu mọi đường vào từ thanh bên, nút trong trang, đường dẫn phân cấp, phân trang, Hủy, Quay lại và chuyển hướng sau khi lưu. Dùng chung cách tạo liên kết trong `PageShell`, `AcademicAdminNavigation` và các trang dựng menu riêng.
- Trang theo lớp mang lớp đang xem. Trang theo hồ sơ xác định lớp từ hồ sơ đã được máy chủ kiểm tra. Trang toàn hệ thống có phạm vi riêng, cho phép quay lại lớp trước đó. Khi đổi lớp, xóa mốc, nhóm, hồ sơ và trang danh sách cũ. Khi về từ chi tiết, khôi phục bộ lọc hợp lệ của danh sách.
- **Đạt khi** từ L05, vào Kết quả qua cả menu lẫn nút trong trang đều mở L05. Từ hàng chờ đã lọc, mở bảng điểm rồi quay lại vẫn đúng lớp và trang. Sinh viên chọn L01 chưa có điểm sẽ không bị đưa sang điểm L06. Thử liên kết cũ, hai thẻ và quyền vừa bị thu hồi.

### 3. Nút đăng ký đúng trạng thái · Đăng ký

- Hiện tại trang nhóm xét vai trò trưởng nhóm để hiện nút. Dùng điều kiện của hồ sơ và thời hạn từ chức năng đăng ký, bao gồm hạn gửi lại riêng. Khóa thành viên và khóa chỉnh hồ sơ là hai điều kiện khác nhau.
- Nháp còn được thao tác hiện **Đăng ký đề tài** hoặc **Tiếp tục chỉnh sửa**. Hồ sơ cần sửa còn hạn hiện **Sửa và gửi lại** cùng lý do. Đã gửi hiện **Xem hồ sơ đã gửi**. Khi kết thúc, hiện **Xem hồ sơ** hoặc **Lịch sử đăng ký** theo quyền. Không có hồ sơ và đã hết hạn thì giải thích ngắn.
- Chế độ xem trình bày đề tài đã gửi, mục tiêu, phạm vi, quyết định và thời điểm liên quan. Tránh hiển thị danh mục chọn đề tài đã bị vô hiệu hóa. Giữ kiểm tra quyền, sĩ số và hạn tại máy chủ khi gửi.
- **Đạt khi** L06 hoàn thành và nhóm đang làm đồ án ở L05 không được mời đăng ký lại. Trưởng nhóm còn hạn sửa vẫn có thể gửi lại dù danh sách thành viên đã khóa. Thành viên thường chỉ thấy nội dung thuộc quyền.

### 4. Phân biệt trạng thái bài với thời hạn · Đánh giá và Quản lý đào tạo

Dùng [SubmissionQuery](../src/main/java/vn/edu/ptit/courseproject/assessment/contracts/query/SubmissionQuery.java) và [SubmissionSummary](../src/main/java/vn/edu/ptit/courseproject/assessment/contracts/dto/SubmissionSummary.java) cho đúng hồ sơ. Ghép theo mốc, dùng phiên bản mới nhất và phân loại ghi nhận lúc nộp. Lịch áp dụng gồm gia hạn của lớp và nhóm. Lấy giờ máy chủ, hiển thị giờ Việt Nam.

| Tình huống | Nhãn trên Bảng điều khiển | Thao tác theo quyền |
|---|---|---|
| Chưa mở, chưa có bài | Chưa mở · thời điểm mở | Xem lịch |
| Đang nhận đúng hạn, chưa có bài | Chưa nộp · hạn nộp | Nộp bài hoặc xem lịch |
| Đã quá hạn nhưng còn nhận, chưa có bài | Quá hạn · còn nhận đến… | Nộp trễ nếu hợp lệ |
| Có bài | Đã nộp đúng hạn hoặc Đã nộp trễ · phiên bản | Xem bài, xem phản hồi, nộp lại khi được phép |
| Đóng nhận hoặc đã khóa chấm | Giữ tình trạng thực tế của bài, thêm nhãn đã đóng hoặc đã khóa | Xem lịch sử, không mời nộp |
| Không lấy được thông tin | Chưa tải được tình trạng nộp | Mở trang bài nộp hoặc thử lại |

- Bản tổng hợp hiện có chưa chứa số phản hồi. Trước mắt dùng đường dẫn vào bài nộp, hiển thị số thật tại trang có dữ liệu. Muốn hiển thị số ngay đầu trang cần thống nhất nguồn đọc theo quyền giữa hai module. Không suy diễn “chưa đọc” từ số phản hồi.
- **Đạt khi** hai trang thống nhất từng mốc tại trước, đúng và sau giờ mở, hạn, giờ đóng. Kiểm tra gia hạn riêng, nộp nhiều lần, khóa chấm và đổi giảng viên. Gia hạn sau khi nộp không làm đổi nhãn của phiên bản cũ.

### 5. Đưa công việc lên đầu · Quản lý đào tạo phối hợp hai module

- Dùng bảng vai trò ở mục 2. Mỗi dòng gồm tên việc, số lượng hoặc hạn và lối vào phù hợp. Ưu tiên việc quá hạn còn có thể xử lý, tiếp theo là hạn gần và việc đang chờ. Ẩn dòng có số lượng bằng 0 trong danh sách việc. Khi mọi nguồn đều trả về rỗng, hiện “Hiện chưa có việc cần xử lý”.
- Dùng số tổng đã lọc theo quyền, tránh đếm số dòng ở một trang. Phân biệt thiếu dữ liệu, chưa có việc và không có quyền. Mở hàng chờ theo lớp khi có hỗ trợ. Nếu chỉ có đường vào tổng quan, ghi rõ phạm vi. Không suy đoán “cần phản hồi” chỉ từ việc có bài.
- **Đạt khi** từng số đếm khớp danh sách đích với cùng phạm vi và thời điểm. Giảng viên kiêm nhiệm không thấy trùng việc. Lớp đã kết thúc chỉ hiển thị việc tra cứu được phép.

### 6. Bộ lọc nhất quán · Quản lý đào tạo

- Thay hai biểu mẫu lọc độc lập bằng một biểu mẫu truy vấn gồm lớp, trạng thái hồ sơ và mốc nộp khi áp dụng. Có **Áp dụng** và **Đặt lại**. Đặt lại giữ lớp. Chuyển bộ lọc đưa danh sách về trang đầu.
- Ghi rõ khối nào chịu tác động. Mốc chỉ lọc phần bài nộp. Trạng thái hồ sơ chỉ áp dụng cho dữ liệu hỗ trợ điều kiện này. Giữ riêng thống kê cả lớp và số việc tổng. Kiểm tra đủ trạng thái được hỗ trợ, không dùng trạng thái hồ sơ để lọc nhầm bảng điểm.
- **Đạt khi** chọn mốc rồi chọn trạng thái hoặc làm ngược lại cho cùng kết quả. Tải lại, quay lại, đổi lớp và chọn tổ hợp không có dữ liệu đều hiển thị đúng. Mốc thuộc lớp khác bị kiểm tra ở máy chủ.

## 4. Nội dung hiển thị và dữ liệu mẫu

Các số thứ tự có ý nghĩa như lần gửi, lần chốt, phiên bản bài nộp, mã sinh viên và mã lớp vẫn cần để tra cứu. Mã kỹ thuật chỉ dùng nội bộ. Kiểm tra cả tiêu đề trình duyệt, nhãn đọc bằng trình đọc màn hình, chú thích, hộp xác nhận, thông báo lỗi và trạng thái trống.

| Mục | Vị trí và cách xử lý | Điều kiện nghiệm thu |
|---|---|---|
| **7. Mã tiêu chí** | Quản lý đào tạo · Bỏ cột mã tiếng Anh trên trang bộ tiêu chí. Dùng cùng tên Tiến độ, Sản phẩm, Báo cáo trên trang cấu hình, chấm, công bố và xem điểm. | Đủ ba tiêu chí, trọng số và trạng thái khóa. Kiểm tra biểu mẫu sửa vẫn gửi đúng khóa, thứ tự và tổng điểm giữ nguyên. |
| **8. Cách làm tròn** | Đánh giá · Thay thuật ngữ kỹ thuật bằng “Cộng điểm theo trọng số rồi làm tròn đến 2 chữ số thập phân”. Trong phần giải thích cần thiết, ghi “Nếu chữ số thứ ba từ 5 trở lên, tăng chữ số thứ hai một đơn vị”. | Đối chiếu điểm trước và sau sửa giao diện ở biên làm tròn. Không thay phép tính, độ chính xác hay số lưu. |
| **9. Tiêu đề hồ sơ** | Quản lý đào tạo · Trang lịch sử dùng “Hồ sơ đăng ký · Nhóm 1 · Lớp L05”, bên dưới là đề tài của lần gửi tương ứng. Lấy thông tin từ hồ sơ được phép xem, tránh ghép tên nhóm hiện tại vào lần gửi lịch sử khác. | Hai lớp cùng có Nhóm 1 vẫn phân biệt được. Khi thiếu tên, dùng tiêu đề chung và thông tin lớp đã xác minh. Không lộ khóa hồ sơ. |
| **10. Người được mời** | Đăng ký · Hiển thị họ tên và mã sinh viên trong danh sách mời, chuyển trưởng nhóm, lời mời và xác nhận liên quan. Giá trị gửi về vẫn là định danh máy chủ đang dùng. | Hai người trùng họ tên có thể chọn chính xác. Chỉ thấy người đủ điều kiện trong lớp. Không lộ khóa cơ sở dữ liệu. |
| **11. Bài làm căn cứ chấm** | Đánh giá · Trong chi tiết kiểm tra và công bố, ghi nhóm, loại báo cáo, tên tệp, phiên bản và giờ nộp của bản đã khóa. Dùng dữ liệu của lần chốt đang xem. Nếu thiếu bằng chứng, nêu rõ điều kiện chưa đạt. | Thử hai phiên bản có cùng tên tệp, bảng từng bị trả lại và chốt lại. Bản hiển thị khớp bản dùng chấm. Giữ toàn bộ kiểm tra bắt buộc và cảnh báo. |
| **12. Ngôn ngữ quản lý môn** | Quản lý đào tạo · Bỏ cụm “xóa cứng”. Giữ tên nút “Ngừng sử dụng”. Hộp xác nhận nêu đúng môn và tác động đã được đặc tả. Rà các câu tương tự ở lớp, học kỳ và tài khoản. | Người dùng nhận ra đối tượng, hậu quả và cách hủy trước khi xác nhận. Loại câu lặp tiêu đề, giữ hướng dẫn cần thiết. |
| **13. Tài khoản và mô tả demo** | Dữ liệu thử · Rà bộ tạo tên, câu mô tả bài, thư điện tử mẫu và các kiểm thử phụ thuộc. Tạo họ tên Việt Nam hư cấu ổn định, dùng mô tả như “Báo cáo tiến độ lần 1”. Tên đăng nhập, mã sinh viên, liên kết, quyền và quy tắc mật khẩu giữ nguyên. | `admin01` đăng nhập được với tên hiển thị tự nhiên trên dữ liệu mẫu mới. Góc phải, hồ sơ, danh sách và lịch sử thể hiện đúng người. Kiểm tra cả giảng viên, sinh viên, tài khoản khóa và tài khoản mật khẩu tạm. |

**Riêng mục 13** — Nguồn đã kiểm tra gồm [SeedImporter.java](../src/dev/java/vn/edu/ptit/courseproject/support/seed/SeedImporter.java) và [01_accounts.sql](../src/dev/resources/db/seed/01_accounts.sql). Giữ địa chỉ mẫu thuộc miền dành cho thử nghiệm. Không ghép tên vào giao diện để che giá trị thật và không thay nội dung do người dùng nhập. Thử bộ mẫu mới trên cơ sở dữ liệu tách biệt, đối chiếu số lượng và quan hệ theo [hướng dẫn dữ liệu mẫu](../docs/database/SEED_DATA.md). Nếu muốn đổi tên trên máy hiện tại, trình danh sách giá trị cũ và mới, loại các bản ghi đã được chỉnh thủ công, có bản sao lưu và cách hoàn tác trước khi thực hiện. Không nạp lại toàn bộ dữ liệu vào môi trường đang dùng.

## 5. Bố cục, thao tác và điều hướng

### 14. Bảng điều khiển gọn theo vai trò · Quản lý đào tạo

- Dùng bố cục mục 2. Mục 5 quyết định nội dung việc cần làm, mục này quyết định cách trình bày. Giữ trạng thái lớp luôn thấy được. Hiển thị tối đa ba số liệu chính một hàng khi đủ chỗ. Không tô đỏ sĩ số bình thường. Dùng đỏ cho hành động chính và cảnh báo có chữ giải thích.
- Đưa biểu đồ, phân bố trạng thái, điểm trung bình và thông tin chi tiết vào các vùng có tiêu đề rõ. Sắp mốc theo thời gian, có thứ tự ổn định khi trùng hạn. Giữ các số 0 có ý nghĩa trong bảng chi tiết. Tránh hiện cả một khối trống chỉ để chứa bộ lọc.
- **Đạt khi** ở 1366 × 768, tên lớp, trạng thái và việc ưu tiên hoặc kết quả lịch sử nằm trong khung nhìn đầu. Khi mở chi tiết, các số liệu còn truy cập được bằng bàn phím. Kiểm tra trường hợp 0, 1 và nhiều lớp.

### 15. Bảng phân công hướng dẫn · Đăng ký

- Phần trên hiển thị tải hiện tại và định mức từng giảng viên. Phía dưới dùng bảng **Nhóm · Đề tài · Giảng viên hướng dẫn · Trạng thái · Thao tác**. Nếu dữ liệu hàng chưa có tên đề tài, bổ sung từ truy vấn nội bộ đúng quyền của module Đăng ký. Tránh thực hiện truy vấn riêng cho từng dòng.
- Mở biểu mẫu tại đúng hàng khi chọn Phân công hoặc Thay giảng viên. Giữ lý do, trường xác nhận, cảnh báo, kiểm tra phiên bản và điều kiện thay đặc biệt. Sau lỗi, mở lại dòng vừa thao tác và đặt con trỏ vào trường sai. Không có người đủ điều kiện thì hiện lý do và lối vào chức năng điều phối nếu được phép.
- **Đạt khi** xem được giảng viên của từng nhóm mà không mở từng dòng. Kiểm tra chưa phân công, đã phân công, đủ tải, đang chấm, đã chốt, lớp đóng và hai người thao tác đồng thời. Không làm mất lịch sử hoặc vượt định mức.

### 16. Trang bài nộp và phản hồi · Đánh giá

- Giữ một tiêu đề nhận diện nhóm và lớp. Bỏ đường dẫn phân cấp chỉ lặp tên trang, bỏ nhãn loại mốc nếu trùng tên mốc. Mỗi mốc vẫn có tên riêng khi lớp có nhiều đợt tiến độ. Ghi “Giờ Việt Nam” một lần ở đầu vùng lịch.
- Từng mốc hiển thị trạng thái, hạn hiệu lực, tệp gần nhất, thời điểm, người nộp và thao tác được phép. Đặt lịch sử phiên bản trong phần mở rộng. Nếu chưa có phản hồi thì ghi “Chưa có phản hồi”, vẫn cung cấp hành động viết phản hồi cho giảng viên đủ quyền. Không ẩn đường xem chi tiết phiên bản.
- **Đạt khi** thử mốc không có bài, nhiều phiên bản, phản hồi bằng 0 và có phản hồi, tên tệp dài, quá hạn và đã khóa. Đối chiếu với mục 4. Người dùng phân biệt được lịch hiện tại và lịch tại thời điểm nộp.

### 17. Điều hướng xuyên suốt · Phần dùng chung và ba module

| Vùng | Tên thống nhất | Quy tắc |
|---|---|---|
| Tổng quan | Bảng điều khiển | Luôn có đường quay về đúng lớp khi có ngữ cảnh. |
| Theo lớp | Thông tin lớp, Bộ tiêu chí, Tra cứu đề tài, Quản lý đề tài, Xét duyệt, Phân công, Lịch nộp | Tra cứu và quản lý có mục đích khác nhau. Chỉ hiện chức năng được phép. Thống nhất “Lịch nộp” cho lối vào và “Mốc nộp” cho từng đợt. |
| Theo nhóm | Nhóm của tôi, Hồ sơ đăng ký, Bài nộp và phản hồi, Chấm điểm | Tác vụ cần hồ sơ cụ thể dùng liên kết có đúng hồ sơ. Nếu có nhiều nhóm hướng dẫn, chọn nhóm trước khi vào chi tiết. |
| Kết quả | Kết quả cá nhân, Kết quả đã công bố, Kiểm tra và công bố điểm | Tách tra cứu với công bố. Xuất CSV là nút trong trang khi có quyền. |
| Tài khoản | Thông tin cá nhân, Đổi mật khẩu, Đăng xuất | Giữ menu góc phải. Đăng xuất dùng biểu mẫu có bảo vệ hiện hành. |

- Lập ma trận menu cho Giáo vụ, giảng viên phụ trách, hướng dẫn, kiêm nhiệm, trưởng nhóm và thành viên. Giữ thứ tự và tên của các mục chung khi đi qua ba module. Khi đổi lớp, tính lại quyền. Lớp lịch sử chỉ hiện liên kết tra cứu hợp lệ.
- **Đạt khi** từ Bảng điều khiển qua Đăng ký, Bài nộp, Kết quả và quay lại, người dùng xác định được trang đang đứng và lớp. Mỗi trang có tối đa một mục hiện hành trong cùng cấp. Thử mở menu bằng bàn phím, đóng bằng Escape, quay lại vị trí cũ và truy cập trực tiếp đường dẫn ngoài quyền.

### 18. Kết quả cá nhân tại chỗ · Quản lý đào tạo

- Một bộ chọn lớp duy nhất trên thanh trên của trang kết quả. Thay lớp cập nhật chính trang này và bỏ hồ sơ cũ. Với một lớp, hiện tên cố định. Bỏ nút “Chọn lớp và nhóm của tôi” và lời nhắc quay về Bảng điều khiển để chọn lại.
- Dùng thông tin người học được phép biết để giải thích trạng thái trống theo bảng sau. Chỉ lấy điểm từ lần đã công bố cho chính sinh viên. Không tiết lộ điểm nháp, tình trạng xử lý nội bộ hoặc điểm của người khác.

| Điều kiện đã xác minh | Nội dung và lối đi |
|---|---|
| Chưa có lớp | “Bạn chưa có lớp học phần để xem kết quả.” |
| Chưa có nhóm hoặc đang lập hồ sơ | Nêu đúng bước hiện tại, mở Nhóm của tôi hoặc Hồ sơ đăng ký nếu được phép. |
| Đang thực hiện | “Đồ án đang thực hiện.” Kèm đường xem lịch nộp khi có quyền. |
| Chưa có kết quả công bố | “Lớp này chưa có kết quả được công bố cho bạn.” Chỉ nêu trạng thái chi tiết nếu được phép. |
| Hồ sơ không hoàn thành | Hiện trạng thái hồ sơ đã xác nhận, tránh gán điểm 0 hoặc hứa sắp công bố. |
| Đã công bố | Tên môn, lớp, điểm tổng kết, từng tiêu chí, trọng số và thời điểm công bố. |

**Đạt khi** sinh viên xem L06 có điểm rồi đổi sang L01 chưa có điểm vẫn ở L01, không còn điểm hoặc tệp của L06. Liên kết trực tiếp tới hồ sơ hợp lệ chọn đúng lớp. Hồ sơ khác người hoặc sai lớp bị kiểm tra tại máy chủ.

## 6. Thứ tự triển khai sau duyệt

| Đợt | Mục | Công việc và điều kiện chuyển đợt |
|---|---|---|
| A · Ghi nhận hiện trạng | 1–18 | Đối chiếu các đường dẫn đã khảo sát với danh sách trang trong kế hoạch 1.3. Lưu ảnh trước sửa cho bốn vai trò và những ca biên. Ghi rõ dữ liệu, thời điểm thử, quyền, đường vào và kết quả mong đợi. |
| B · Lớp và điều hướng | 1, 2, 6, 17 | Thống nhất quy tắc chọn lớp, menu và tham số lọc. Thử đăng nhập, đổi lớp, mở chi tiết, quay lại, liên kết cũ, lớp ngoài quyền và hai thẻ. |
| C · Luồng sinh viên | 3, 4, 16, 18 | Dùng chung cách xác định nhãn giữa trang nhóm, lịch, bài nộp và kết quả. Đối chiếu dữ liệu ở cả ba module theo từng trạng thái. |
| D · Công việc giảng viên và Giáo vụ | 5, 14, 15 | Đối chiếu số liệu với hàng chờ và bảng phân công. Kiểm tra lớp đang hoạt động, thiếu nguồn lực, lớp kết thúc và giảng viên kiêm nhiệm. |
| E · Ngôn ngữ và dữ liệu mẫu | 7–13 | Rà văn bản và tên hiển thị trong các vai trò. Thử riêng bộ nạp trên dữ liệu mới. Báo riêng tình trạng các bản ghi đã tồn tại. |
| F · Nghiệm thu liên module | 1–18 | Chạy lại các hành trình dưới đây, đối chiếu ảnh trước và sau, ghi kết quả mỗi mục, lỗi còn lại và phạm vi chưa thử. |

**Phạm vi phối hợp.** Phần chung quản lý khung và liên kết. Academic sở hữu lớp, bảng điều khiển, tra cứu và kết quả. Registration sở hữu nhóm, đăng ký và phân công. Assessment sở hữu lịch, bài nộp, phản hồi và công bố. Sử dụng truy vấn công khai đã có. Nếu thiếu dữ liệu về tên đề tài, người hướng dẫn hay số phản hồi, kiểm tra nguồn trong phạm vi quyền trước khi thiết kế thêm hợp đồng. Bất kỳ thay đổi hợp đồng, quyền, cấu trúc dữ liệu, stub hoặc migration nào đều cần trình riêng trước khi thực hiện. Không dùng mã hiển thị để thay đổi định danh của biểu mẫu.

## 7. Kiểm thử và bằng chứng bàn giao

| Hành trình cần kiểm tra | Mục đối chiếu | Căn cứ |
|---|---|---|
| Đăng nhập thường, mật khẩu tạm, hết phiên, tài khoản khóa, đăng xuất và đăng nhập người khác | 1, 2, 17 | UC-001–004, FR01, AT01, AT17 |
| Giáo vụ từ L05 vào hàng chờ, kiểm tra lần chốt, quay về đúng bộ lọc, sau đó tra lịch sử L06 | 1, 2, 5–9, 11, 14, 17 | UC-038, 055, 056, 068, BR17, AT12, AT21 |
| Giảng viên phụ trách L03 xét duyệt và sang phân công, giảng viên kiêm nhiệm đổi lớp và xem nhóm được hướng dẫn | 2, 5, 6, 14, 15, 17 | UC-026, 027, 043, 045, BR09–10, BR24, AT06, AT13, AT21 |
| Trưởng nhóm và thành viên từ lời mời đến gửi lần đầu, cần sửa, gửi lại, khóa nhóm và tra cứu lịch sử | 3, 9, 10, 17 | UC-013, 015, 023, BR03–08, AT02–05, AT19–20 |
| Nhóm có lịch riêng, bài đúng hạn và trễ, nhiều phiên bản, phản hồi, đóng nhận và chấm | 4, 7, 8, 11, 16 | FR08–11, BR11–17, AT07, AT09–12 |
| Sinh viên có nhiều lớp, chưa có điểm, có điểm, không hoàn thành, mở đường dẫn khác người | 1, 2, 4, 9, 18 | UC-042, 047, BR17, AT11–13, AT21 |
| Quản lý môn, hồ sơ tài khoản, danh sách lớp và nạp dữ liệu thử mới | 7, 10, 12, 13 | FR01–03, AT01, AT02, AT17, AT18 |

- **Kiểm tra tự động theo đợt** — Ưu tiên các nhóm hiện có như `AuthenticationIntegrationTest`, `ThreeModuleContextTest`, `LookupReportDashboardIntegrationTest`, `GroupFlowTest`, `MilestoneSchedulePolicyTest`, `SubmissionWebMvcTest`, `FeedbackWebMvcTest`, `GradingWebMvcTest`, `PublicationWebMvcTest` và `SeedDataTest` theo phạm vi thay đổi. Bổ sung ca hồi quy cho lỗi chưa được bao phủ. Build CSS và chạy kiểm tra giao diện theo hướng dẫn dự án. Thử thao tác ghi trên dữ liệu tách biệt.
- **Kiểm tra trực quan** — Cửa sổ máy tính rộng 1024, 1280, 1366, 1440 và 1920 px. Thử phóng to 125% và 150%, tên dài, dữ liệu rỗng, tải lỗi, nhiều dòng, văn bản tiếng Việt, tab bàn phím, tiêu điểm và giảm chuyển động. Kiểm tra thao tác cuối bảng, menu mở gần mép cửa sổ, nhãn bị cắt và nội dung nằm dưới phần thu gọn.
- **Nghiệm thu** — Với từng mục ghi vai trò, lớp, bước tái hiện, kết quả thực tế, ảnh hoặc test chứng minh và tồn đọng. So lại các trang chỉ đọc với trang có quyền ghi. Xác minh luồng sai quyền và dữ liệu cũ. Ghi riêng kết quả bộ mẫu mới và dữ liệu máy hiện tại. Chỉ kết luận đạt khi có bằng chứng. Cập nhật nhật ký module sau triển khai.

## 8. Tài liệu đối chiếu

- [Quyền theo tác nhân](../docs/business/01-ACTORS_AND_PERMISSIONS.md), [quy tắc nghiệp vụ](../docs/business/02-BUSINESS_RULES.md), [chức năng và biểu mẫu](../docs/business/03-FUNCTIONAL_REQUIREMENTS.md), [vòng đời trạng thái](../docs/business/05-STATE_MACHINES.md).
- Đặc tả [Quản lý đào tạo](../docs/business/modules/academic.md), [Đăng ký](../docs/business/modules/registration.md), [Đánh giá](../docs/business/modules/assessment.md) và [ma trận nghiệm thu](../docs/testing/ACCEPTANCE_MATRIX.md).
- [Ranh giới module](../docs/architecture/MODULE_BOUNDARIES.md), [thành phần giao diện](../docs/guides/UI_COMPONENTS.md), [chuẩn giao diện](../design-system/MASTER.md), [hướng dẫn kiểm thử](../docs/testing/TESTING_GUIDE.md).
