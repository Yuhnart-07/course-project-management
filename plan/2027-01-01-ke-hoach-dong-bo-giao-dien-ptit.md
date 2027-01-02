# Kế hoạch đồng bộ giao diện quản lý đồ án môn học theo phong cách PTIT

**Bản 1.3 · Lập ngày 01/01/2027 · Đã duyệt ngày 02/01/2027**

Người dùng đã duyệt phương án đồng bộ giao diện cả ba module và sáu màn hình mẫu tại mục 3. [Bản gốc trình duyệt](2027-01-01-ban-goc-da-duyet-1.3.md) được giữ nguyên để đối chiếu. Bản cập nhật này ghi nhận quyết định, lưu ảnh mẫu và phân biệt phần đã duyệt với phần còn phải triển khai.

**Nguyên tắc đã duyệt**

- Dùng đỏ và xanh đậm theo phong cách PTIT. Không dùng logo, tên trường hoặc số đề tài của nhóm phát triển trên giao diện.
- Người mới phải biết mình đang xem gì, cần làm gì tiếp theo và thao tác sẽ ảnh hưởng đến ai. Viết đầy đủ nhãn, hướng dẫn, cảnh báo và thông báo lỗi bằng tiếng Việt. Chỉ giữ mã phục vụ tra cứu khi cần và ghi rõ ý nghĩa.
- Áp dụng cùng cách điều hướng, trình bày biểu mẫu, trạng thái và hiệu ứng cho cả ba module. Giữ đúng quyền và nghiệp vụ của từng vai trò.

**Phạm vi cập nhật ngày 02/01/2027** — Theo quyết định của người dùng sau khi duyệt mẫu, chỉ triển khai và nghiệm thu trên trình duyệt máy tính. Kiểm tra cả cửa sổ thu nhỏ và chế độ phóng to. Các ảnh điện thoại được giữ để lưu lịch sử, không dùng làm tiêu chí bàn giao. Điều chỉnh này áp dụng cho cả ba module và các mục kiểm tra bên dưới.

**Tiến độ** — Đã cập nhật khung chung và ba module. Đối chiếu kết quả thực tế, phạm vi kiểm thử và tồn đọng trong nhật ký từng module. Chưa nghiệm thu phát hành.

### Lịch sử phương án

Phạm vi gồm M1 Assessment, M2 Registration, M3 Academic và giao diện dùng chung. Mốc khảo sát là nhánh `Huy`, phiên bản `84e7f70`.

**Thay đổi so với bản 1.0 trong trao đổi** — Chuyển màu chủ đạo từ xanh dương sang đỏ PTIT, dùng xanh đậm cho tiêu đề và điều hướng, bổ sung mẫu nhận diện cho sáu màn hình đại diện cùng tiêu chí kiểm tra màu và chuyển động. Giữ kế hoạch xử lý lỗi, bố cục, phân quyền, kiểm thử và phối hợp của cả ba module.

**Cập nhật bản 1.2** — Áp dụng gam màu và phong cách PTIT. Dùng tên “Đồ án môn học” trong giao diện và bỏ logo, chữ PTIT và tên Học viện khỏi các khu vực nhận diện.

**Cập nhật bản 1.3** — Thiết kế cho người lần đầu sử dụng. Mã trong các bảng của kế hoạch chỉ phục vụ đối chiếu tài liệu và kiểm thử.

**Kết quả cần đạt** — Người dùng nhận ra phong cách PTIT ngay khi đăng nhập, luôn biết mình đang ở lớp nào, thấy việc cần làm và kiểm tra được đúng đối tượng trước khi xác nhận. Giao diện phải nhất quán trên 40 trang nghiệp vụ, 14 phần giao diện riêng của M1, 36 thành phần dùng chung, 2 khung trang và 5 trang lỗi.

**Phối hợp triển khai** — [Base UI 1.0](../design-system/MASTER.md) vẫn có hiệu lực cho đến khi cập nhật chuẩn thiết kế. Trần Huy điều phối thay đổi vùng chung theo mục 7.1. Các thay đổi hợp đồng phát sinh cần được thống nhất riêng theo mục 4.

## 1. Nhận diện PTIT

### 1.1. Căn cứ và cách áp dụng

[Bộ nhận diện thương hiệu của Học viện](https://ptit.edu.vn/gioi-thieu/tong-quan-hoc-vien/y-nghia-logo-hoc-vien/) xác định đỏ là màu chủ đạo của logo, ngôi sao màu vàng. Ba vòng tròn gợi liên kết giữa đào tạo, nghiên cứu và sản xuất kinh doanh. Trang này cũng dẫn đến bộ tệp logo của Học viện.

Bảng dưới phân biệt màu đọc từ CSS của trang nhận diện và [giao diện website PTIT](https://ptit.edu.vn/wp-content/themes/gimont-child/style.css?ver=1.0.0) với màu bổ sung riêng cho sản phẩm. Đây là phương án ứng dụng phong cách PTIT vào đồ án môn học. Các mã HEX quan sát được trên website không thay thế quy chuẩn in ấn hoặc quy chuẩn màu logo của Học viện.

| Vai trò | Màu | Căn cứ | Cách dùng |
|---|---|---|---|
| Màu chính | `#BC2626` | Biến `--primary` trên website PTIT | Nút chính, gạch dưới tab, điểm nhấn nhận diện |
| Tiêu đề | `#051A53` | Biến `--heading` | Tiêu đề trang, tên lớp, số liệu lớn, menu cấp chính |
| Chữ | `#373D4E` | Biến `--text` | Nội dung, biểu mẫu và bảng |
| Nhấn sáng | `#D82221` | Mục menu đang chọn và trạng thái trỏ chuột trên website | Vạch chọn, chi tiết nhận diện trên nền trắng |
| Nền và bề mặt | `#F3F4F7`, `#FFFFFF` | CSS website | Nền ứng dụng, thẻ, bảng, thanh trên |
| Nền được chọn | `#FDE6E6` | CSS website | Nền mục điều hướng hiện hành, vùng chọn nhẹ |
| Đường chia | `#E8EAF0`, `#D2D5DF` | CSS website | Chia vùng trang trí, không dùng làm dấu hiệu duy nhất để nhận biết ô nhập |
| Nút khi trỏ và nhấn | `#9E1E1E`, `#801A1A` | Đề xuất | Chuyển tối dần, giữ chữ trắng |
| Chữ phụ và viền nhập | `#475569`, `#64748B` | Đề xuất | Mô tả, ngày giờ, viền điều khiển trên nền sáng |

**Cách phối màu đã chọn để dựng mẫu**

- Dùng nền xám sáng, thẻ trắng, thanh đầu trắng và đường nhấn đỏ mảnh. Thanh bên nền trắng, chữ xanh đậm. Mục đang xem có vạch đỏ, nền đỏ nhạt, nhãn đậm và dấu hiệu cho trình đọc màn hình. Đây là thay đổi có chủ đích so với thanh bên navy hiện hành.
- Đặt tên **Đồ án môn học** ở đầu thanh bên. Trang đăng nhập hiển thị tên “Quản lý đồ án môn học” trên nền xanh đậm với họa tiết cung tròn mờ ở vùng trống.
- Giữ Inter hỗ trợ tiếng Việt và Font Awesome hiện có. Tiêu đề trang 24px/700, thẻ 16px/600, nội dung 14px, bảng 13.5px. Thẻ bo 12px, trường và nút bo 8px, cao tối thiểu 40px. Duy trì thang khoảng cách 4, 8, 12, 16, 20, 24, 32px.
- Phân biệt màu thương hiệu với trạng thái. Dùng xám cho nháp, xanh dương cho thông tin, tím cho đang xử lý, cam cho cảnh báo và xanh lá cho hoàn thành. Lỗi hoặc từ chối có biểu tượng, chữ mô tả và nền cảnh báo riêng. Giữ đúng tên trạng thái theo [máy trạng thái](../docs/business/05-STATE_MACHINES.md).
- Mỗi nhóm thao tác chỉ có một nút chính đỏ đặc. Hành động như khóa tài khoản, xóa mốc, giải tán nhóm dùng biểu tượng, nhãn cụ thể và kiểu viền riêng, nằm tách khỏi Lưu. Giữ đúng các bước xác nhận đã quy định. Không đặt hai nút đỏ đặc cạnh nhau.
- Số liệu và biểu đồ dùng xanh đậm làm nền tảng, có nhãn và số trực tiếp. Dùng đỏ có chọn lọc để thu hút chú ý. Không tô đỏ hàng loạt điểm thấp hoặc tự suy ra xếp loại.

### 1.2. Kiểm tra độ tương phản

Mục tiêu kỹ thuật đề xuất theo [WCAG 2.2 về chữ](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html) và [điều khiển](https://www.w3.org/WAI/WCAG22/Understanding/non-text-contrast.html) là tối thiểu 4,5:1 cho chữ thường, 3:1 cho chữ lớn và dấu hiệu thị giác cần thiết của điều khiển. Kiểm tra cả trạng thái trỏ, chọn, nhấn, lỗi và focus.

| Cặp màu kiểm tra trên nền đặc | Tỷ lệ tính được | Quyết định |
|---|---:|---|
| Trắng trên đỏ `#BC2626` | 6,10:1 | Dùng cho nút chính |
| Xanh `#051A53` trên trắng | 16,42:1 | Dùng cho tiêu đề và menu |
| Chữ `#373D4E` trên trắng | 10,82:1 | Dùng cho nội dung dài |
| Đỏ `#BC2626` trên `#FDE6E6` | 5,12:1 | Dùng cho mục được chọn |
| Viền `#D2D5DF` trên trắng | 1,47:1 | Chỉ dùng trang trí |
| Viền `#64748B` trên trắng | 4,76:1 | Dùng khi cần nhận biết trường nhập |

Các tỷ lệ trên là tính toán trước khi dựng mẫu. Nghiệm thu lại màu thực tế sau khi áp dụng CSS, độ trong suốt và lớp phủ. Dùng vòng focus xanh đậm trên nền sáng, có khoảng tách trắng khi cạnh nút đỏ.

## 2. Kinh nghiệm từ các hệ thống đào tạo

| Nguồn tham khảo | Áp dụng có chọn lọc |
|---|---|
| [PTIT · Hướng dẫn sinh viên, mục 2.3](https://ptit.edu.vn/giaovu/wp-content/uploads/2024/04/HDSD_SV_V1.pdf#page=10) | Thể hiện rõ trạng thái sau khi gửi, kết quả xét duyệt và thao tác phù hợp từng thời điểm. Dùng trạng thái của chính dự án. |
| [HUST · eHUST quản lý đồ án](https://fami.hust.edu.vn/wp-content/uploads/FaMI-SV-DK-NguyenVong-DoAn.pdf) | Tách tra cứu đề tài, đăng ký và xem kết quả. Không bổ sung cơ chế nguyện vọng hoặc email. |
| [Warwick · Moodle](https://warwick.ac.uk/services/digitallearning/support/student-guides/moodle/dashboard/) | Trình bày mốc theo thời gian, ưu tiên hạn liên quan trực tiếp đến người đang xem. |
| [Vanderbilt · Brightspace Quick Eval](https://www.vanderbilt.edu/brightspace/what-is-the-quick-eval-tool/) | Tập trung công việc chờ xử lý, mở chi tiết theo từng hồ sơ. |
| [Penn · Canvas SpeedGrader](https://infocanvas.upenn.edu/instructors/using-speedgrader/) | Giữ phiên bản bài nộp, tiêu chí và điểm gần nhau. Duy trì quy trình lưu nháp, chốt có chủ đích. |
| [John Jay College · Brightspace](https://www.jjay.cuny.edu/sites/default/files/2024-12/JJC_Access_and_Grade_Assignments_FAC.pdf) | Phân biệt bản nháp và kết quả đã công bố, có đường quay lại danh sách. Phòng Giáo vụ giữ quyền công bố theo Rule. |

## 3. Sáu màn hình mẫu đã duyệt

Các ảnh dưới đây dùng dữ liệu minh họa và bảng màu ở mục 1. Mỗi ảnh ghi lại trạng thái mặc định của mẫu. Khi triển khai, đối chiếu cả các tình huống ở bảng tiếp theo trên ứng dụng thật.

| Màn hình | Máy tính | Điện thoại |
|---|---|---|
| Đăng nhập | [1440 px](mau-giao-dien-1.3/login-1440.png) | [390 px](mau-giao-dien-1.3/login-390.png) |
| Tổng quan Phòng Giáo vụ | [1440 px](mau-giao-dien-1.3/admin-1440.png) | [390 px](mau-giao-dien-1.3/admin-390.png) |
| Tổng quan sinh viên | [1440 px](mau-giao-dien-1.3/student-1440.png) | [390 px](mau-giao-dien-1.3/student-390.png) |
| Quản lý lớp học phần | [1440 px](mau-giao-dien-1.3/classes-1440.png) | [390 px](mau-giao-dien-1.3/classes-390.png) |
| Xét duyệt đăng ký | [1440 px](mau-giao-dien-1.3/review-1440.png) | [390 px](mau-giao-dien-1.3/review-390.png) |
| Chấm điểm đồ án | [1440 px](mau-giao-dien-1.3/grading-1440.png) | [390 px](mau-giao-dien-1.3/grading-390.png) |

**Đối chiếu khi triển khai** — Chụp cùng màn hình trước và sau thay đổi ở 1440 px và 1280 px, kèm trạng thái điều hướng bằng bàn phím, lỗi và menu mở. Với quản lý lớp học phần và chấm điểm, kiểm tra thêm ở 1280 px với mức thu phóng 100% và 125%.

| Mẫu | Bố cục và điểm nhấn PTIT | Tình huống phải xem được |
|---|---|---|
| Đăng nhập · UI01 | Tên hệ thống trên nền xanh đậm, thẻ trắng tối đa 448px, nút đỏ toàn chiều ngang, họa tiết nhẹ ở nền | Đăng nhập thường, lỗi chung, hết phiên, đổi mật khẩu tạm |
| Tổng quan Phòng Giáo vụ · UI02 | Thanh chọn lớp, 3 thẻ số liệu, cảnh báo, hai cột tiến độ và trạng thái hồ sơ, thông tin lớp thu gọn | Lớp đang hoạt động, đã kết thúc, không có lớp, không có kết quả lọc |
| Tổng quan sinh viên · UI02 | Tên đề tài hoặc tình trạng nhóm, bước hiện tại, hạn gần nhất được phép xem và thao tác chính | Chưa có nhóm, yêu cầu sửa, đang thực hiện, đã công bố, không hoàn thành |
| Lớp học phần · UI03 | Một thanh lọc, bảng rộng, một thao tác thường dùng cùng menu phụ ở mỗi dòng | Lớp có đủ 6 thao tác, lớp chỉ đọc, tên dài, menu dòng cuối |
| Xét duyệt · UI06 | Tab Hàng chờ và Lịch sử, bảng tóm tắt, nội dung bản gửi cạnh quyết định | Đề tài hết chỗ, hạn riêng, trả sửa, không còn hồ sơ |
| Chấm điểm · UI09 | Bản khóa ở trên, ma trận ở vùng chính, thẻ trọng số và trạng thái bên cạnh | Thiếu ô, rà soát sau đổi GVHD, chốt lại, chỉ đọc |

**Tiêu chí đối chiếu** — Người dùng lần đầu xác định được lớp và hồ sơ đang xem, tìm thấy việc cần làm, phân biệt được thao tác chính với hành động có hậu quả, đọc được cảnh báo và hoàn tất điều hướng bằng bàn phím. Kiểm tra màu và bố cục theo mẫu đã duyệt. Nếu lỗi xuất phát từ thành phần dùng chung, phối hợp sửa tại đó trước khi nhân rộng.

## 4. Thứ tự ưu tiên và lỗi cần chặn tái diễn

| Ưu tiên | Bằng chứng từ bản khảo sát | Thay đổi dự kiến và cách kiểm chứng |
|---|---|---|
| P0 | Lớp học phần chồng nút ở 80% và 100%, Tài khoản bị che ở 100%. Môn học và Lịch nộp cùng dùng `td.row`. | Giữ ô bảng theo bố cục bảng, đặt nhóm nút trong phần tử con tự tăng chiều cao. Đo vùng bấm của các dòng kề nhau và kiểm tra đúng đối tượng tại cả 4 trang. |
| P0 | L05 nhóm 7, dự án 18. Kiểm tra toàn vẹn ghi #4 trong khi ma trận và quyết định ghi #2. | M1 dùng số thứ tự chốt cho tất cả nhãn. Giữ ID khi gửi yêu cầu, đối chiếu phiên bản và kiểm tra dữ liệu cũ. |
| P0 | L04 nhóm 1, hồ sơ 6. Xét duyệt hiển thị lần 2, đối chiếu hiển thị #5. | M2 tách `revision_no` khỏi `revision.id` trong dữ liệu trình bày. Kiểm chứng hàng chờ, lịch sử và đối chiếu cùng ghi lần 2. |
| P0 | L06 hồ sơ 20. Công bố hiển thị lần 1, kết quả cá nhân ghi #6. | M1 và M3 đối chiếu `sequenceNo` với `finalizationId`. Chỉ hiển thị số thứ tự khi có nguồn đúng. Không suy ra từ ID. |
| P0 | Cùng tài khoản Phòng Giáo vụ thấy 8, 7, 4 mục ở Dashboard, Phân bổ và Công bố. | Kiểm tra từng liên kết theo quyền và lớp, giữ vị trí tương đối của mục chung. Không ép mọi trang có cùng số mục khi ngữ cảnh thay đổi. |
| P1 | Dashboard xếp 19 cặp nhãn và giá trị thành một danh sách. Có 2 bộ chọn lớp ở Dashboard, Tra cứu đề tài và Kết quả cá nhân. | Phân nhóm theo nhiệm vụ, một bộ chọn lớp cho mỗi ngữ cảnh. Đổi lớp phải làm mới số đếm, bộ lọc và quyền. |
| P1 | Chi tiết mốc dùng `grid-3` nhưng CSS phục vụ thực tế không có lớp này. | Tái sử dụng `.stats` của khung chung, kiểm tra ba thẻ cùng hàng khi đủ chỗ và xuống dòng khi thu nhỏ cửa sổ. |

**Điểm cần thống nhất riêng** — [PersonalResult](../src/main/java/vn/edu/ptit/courseproject/assessment/contracts/dto/PersonalResult.java) và [PublishedRow](../src/main/java/vn/edu/ptit/courseproject/assessment/contracts/dto/PublishedRow.java) chỉ cung cấp ID lần chốt. Ưu tiên nguồn công khai có sẵn nếu đủ dữ liệu. Nếu thiếu, trình Huy và các bên sử dụng phương án bổ sung số thứ tự vào hợp đồng. Tạm dừng phần phụ thuộc trước khi đổi chữ ký. Không truy vấn trực tiếp bảng của module khác, không sửa khóa ghi và không tự đổi nội dung CSV.

## 5. Khung dùng chung và trải nghiệm tương tác

### 5.1. Điều hướng

- Huy phụ trách khung trang, màu, menu và thành phần chung. Nhi, Vinh và Huy đối chiếu từng nơi khởi tạo `PageShell`. Dùng cùng tên, biểu tượng, thứ tự và điểm đến cho chức năng lặp lại theo [nguyên tắc điều hướng nhất quán](https://www.w3.org/WAI/WCAG22/Understanding/consistent-navigation.html).
- Thanh bên 240px và thanh trên 56px trên desktop. Thanh trên hiển thị lớp bằng tên môn và số lớp dễ nhận biết, ví dụ “Kỹ thuật phần mềm · Lớp 5”. Trang không có ngữ cảnh lớp bỏ bộ chọn. Chức năng có phạm vi toàn hệ thống, chẳng hạn danh sách công bố, vẫn có lựa chọn tất cả lớp theo quyền.
- Bộ chọn lớp trên thanh trên là điểm đổi lớp duy nhất ở trang theo lớp. Các bộ lọc trạng thái, mốc và nhóm vẫn đặt cạnh danh sách. Khi đổi lớp, bỏ tham số và trường ẩn của đối tượng cũ. Giữ đúng phạm vi khi phân trang, quay lại danh sách hoặc mở đường dẫn trực tiếp.
- Menu tài khoản chứa thông tin cá nhân, đổi mật khẩu và đăng xuất. Dùng biểu mẫu POST kèm CSRF cho đăng xuất, không đưa thao tác này vào danh sách liên kết GET.
- Menu của giảng viên kiêm nhiệm kết hợp đúng phạm vi, gộp mục trùng và phân biệt lớp phụ trách với nhóm hướng dẫn. Trưởng nhóm thấy thao tác bổ sung tại nhóm. Kiểm tra quyền ở máy chủ, kể cả khi gọi trực tiếp URL.

| Vai trò | Nhóm menu sau Tổng quan |
|---|---|
| Phòng Giáo vụ | Quản lý đào tạo · Điều phối · Kết quả |
| Giảng viên phụ trách | Lớp học phần · Đánh giá · Xử lý cuối đợt |
| Giảng viên hướng dẫn | Hướng dẫn · Đánh giá |
| Sinh viên | Đăng ký đồ án · Thực hiện đồ án · Kết quả |

Giữ danh mục chi tiết theo [MASTER §4](../design-system/MASTER.md). Một mục có thể dẫn đến tab có sẵn, không yêu cầu mở thêm trang hay cấp quyền mới.

### 5.2. Bảng, biểu mẫu và thông báo

- **Bảng** — Căn trái tên, căn phải số đo, giữ tên cột khi cần cuộn. Danh sách dài có tìm kiếm, bộ lọc và phân trang khi được hỗ trợ. Menu phụ mang tên đối tượng, hoạt động bằng bàn phím, không bị cắt ở dòng cuối. Nội dung dài có cách xem đầy đủ trên màn hình cảm ứng.
- **Biểu mẫu** — Giới hạn biểu mẫu ngắn khoảng 640–760px. Ghép trường có liên quan thành hai cột khi đủ rộng, một cột khi cửa sổ hẹp. Nhãn phía trên, đánh dấu bắt buộc, liên kết tóm tắt lỗi tới trường sai. Giữ dữ liệu được phép khi lỗi, loại mật khẩu và yêu cầu chọn lại tệp khi cần.
- **Phản hồi** — Thông báo thành công sau xác nhận của máy chủ. Lỗi nghiệp vụ ở lại trên trang kèm hướng xử lý. Phân biệt chưa có dữ liệu, lọc không khớp, dữ liệu cũ và mất quyền. Khi mất quyền phải loại cả thông tin ẩn của đối tượng.
- **Trang lỗi** — Đồng bộ 400, 403, 404, 409, 500 với nền sáng, tiêu đề xanh đậm, biểu tượng và lời hướng dẫn tiếng Việt. Chỉ dẫn về điểm đến hợp lệ theo phiên. Không hiển thị chi tiết nội bộ, không tự gửi lại yêu cầu ghi.
- **Nội dung** — Viết cho người chưa đọc tài liệu dự án. Trang nào cũng cần cho biết người dùng đang xem gì, việc gì cần làm và kết quả khi bấm nút. Không đưa số đề tài của nhóm phát triển, mã quy tắc, mã ca sử dụng, ký hiệu màn hình, tên biến hay khóa nội bộ lên giao diện. Áp dụng cả cho thông báo lỗi, hộp thoại, trạng thái trống, chú thích và nhãn đọc bằng trình đọc màn hình.
- Viết đầy đủ “Giảng viên hướng dẫn”, “Học kỳ 2”. Ưu tiên tên môn, tên người và tên bài nộp. Chỉ kèm mã nghiệp vụ khi cần tra cứu hoặc phân biệt, luôn ghi rõ loại mã. Giữ nguyên tên đề tài do người dùng nhập.
- Tách “Hạn nộp” và “Nhận bài trễ đến”, ghi ngày giờ cụ thể theo giờ Việt Nam. Lỗi chỉ rõ việc cần sửa. Trước khi xác nhận, nêu đối tượng và hệ quả của thao tác.
- **Kiểm tra với người lần đầu sử dụng** — Cho từng vai trò xem màn hình mà không đưa tài liệu hướng dẫn. Yêu cầu họ chỉ ra lớp hoặc hồ sơ đang xem, việc tiếp theo và điều sẽ xảy ra sau khi xác nhận. Nếu phải giải thích ký hiệu hoặc tra tài liệu mới trả lời được thì sửa lại nhãn và bố cục.

### 5.3. Hiệu ứng đề xuất

| Vị trí | Phản hồi | Thời lượng |
|---|---|---:|
| Nút, dòng bảng, ô nhập | Đổi nền hoặc viền, focus hiện ngay, không xê dịch chữ | 120–150ms |
| Thanh bên, tab | Đổi màu và dịch vạch chọn giữa các mục cùng trang | 150–200ms |
| Thẻ có liên kết | Tăng bóng và nâng tối đa 2px khi trỏ, thẻ tĩnh giữ nguyên | 180–200ms |
| Menu, vùng thu gọn | Hiện dần, dịch chuyển nhẹ 4px, giữ vị trí cuộn | 150–220ms |
| Hộp thoại | Mờ lớp nền, phóng từ 98% đến 100%, trả focus về nút mở khi đóng | 180–220ms |
| Thông báo | Hiện từ góc trên, có chữ và biểu tượng, không che nút đang thao tác | 200–250ms |
| Biểu đồ tiến độ | Thanh dài dần đến đúng giá trị khi mở lần đầu, số và nhãn có ngay | 400–600ms |
| Chọn tệp và lưu | Nhấn viền khi kéo tệp, hiện tên và dung lượng, báo đang xử lý và kết quả | Theo thao tác và phản hồi thật |

Ưu tiên CSS, dùng JavaScript thuần cho tương tác cần trạng thái. Tắt chuyển động không thiết yếu khi bật [giảm chuyển động](https://www.w3.org/WAI/WCAG22/Understanding/animation-from-interactions.html). Không đếm chạy điểm, hạn và số liệu. Không giả lập phần trăm tải lên. Không dùng hiệu ứng lặp trên nền hoặc làm chậm nhập điểm.

## 6. Chi tiết 40 trang theo module

### 6.1. M3 · Academic · Trần Thảo Nhi · 21 trang

| Thư mục và trang | Số | Thay đổi và kết quả cần kiểm tra |
|---|---:|---|
| `authentication` · Đăng nhập, đổi mật khẩu, hồ sơ | 3 | Áp dụng mẫu PTIT, phân biệt hết phiên và đổi mật khẩu tạm. Hồ sơ có thông tin cá nhân, đường đổi mật khẩu và đăng xuất đúng cơ chế. |
| `dashboard` · Tổng quan | 1 | Tách số liệu, cảnh báo, việc chờ và lịch. Kiểm tra theo bảng vai trò bên dưới. |
| `account` · Danh sách, tạo, sửa | 3 | Mở rộng tìm kiếm, phân biệt vai trò với trạng thái khóa. Gộp thao tác phụ. Đối chiếu đúng tài khoản trước khi khóa hoặc cấp mật khẩu. |
| `semester` · Danh sách và biểu mẫu | 2 | Ghép cặp ngày bắt đầu và kết thúc, lỗi tại trường, căn chỉnh dòng và phân trang. |
| `course` · Danh sách và biểu mẫu | 2 | Tách hành động ngừng sử dụng, bỏ cuộn dọc thừa, giữ đủ tên môn dài. |
| `course-class` · Danh sách, biểu mẫu, vòng đời | 3 | Menu thao tác theo lớp. Gom cấu hình, lịch dự kiến, mở thực tế, ngoại lệ, đối chiếu và kết thúc thành vùng riêng. Thể hiện lịch trước và sau, căn cứ chặn và lý do. |
| `lecturer` · Giảng viên lớp và điều phối | 2 | Thể hiện định mức đã dùng và còn trống bằng số kèm thanh tỷ lệ. Phân biệt bổ sung giảng viên với thay phụ trách. Giữ lịch sử và cảnh báo. |
| `lookup` · Đề tài và lịch sử hồ sơ | 2 | Một bộ chọn lớp, tìm kiếm đủ rộng, nhãn khả dụng. Dòng thời gian theo từng lần gửi, hạn, quyết định và phản hồi. |
| `rubric` · Bộ tiêu chí | 1 | Ba trọng số, tổng và trạng thái khóa. Sinh viên chưa có nhóm vẫn đọc được đúng tiêu chí theo lớp. |
| `report` · Kết quả chung và cá nhân | 2 | Nhấn điểm tổng kết bằng xanh đậm, hiển thị điểm thành phần và trọng số thực. Đối chiếu lần chốt với M1. Giữ quyền xuất CSV và quyền đọc điểm cá nhân. |

**Tổng quan theo vai trò**

| Người xem | Dữ liệu ưu tiên |
|---|---|
| Phòng Giáo vụ | Phạm vi lớp, nguồn lực, ngoại lệ, bảng chờ kiểm tra và tình trạng kết thúc lớp |
| Giảng viên phụ trách | Sinh viên chưa có nhóm, hồ sơ chờ duyệt, nhóm chờ phân công, tiến độ, hạn và cảnh báo |
| GVHD | Hồ sơ được phân công, bài nộp, phản hồi và bảng điểm được phép xử lý hoặc tra cứu |
| Sinh viên và Trưởng nhóm | Nhóm, trạng thái hồ sơ, hạn có hiệu lực, phản hồi và điểm cá nhân sau công bố |

**Mẫu L06 để đối chiếu** — Dòng đầu ghi “L06 · Phân tích hệ thống” và “Đã kết thúc”. Ba thẻ hiển thị 19 sinh viên thuộc phạm vi, 6 hồ sơ và 5 hồ sơ đã công bố. Bên dưới thể hiện 1 bài thiếu trong số liệu lịch sử, phân bố 5 hoàn thành và 1 không hoàn thành. Không biến dữ liệu của lớp đã đóng thành yêu cầu xử lý mới. Tách phần thống kê điểm và thời gian đăng ký khỏi vùng ưu tiên.

**Tiến trình sinh viên** — Dùng mốc thực tế của hồ sơ và lịch riêng của nhóm. Phân biệt chưa có nhóm, chờ duyệt, yêu cầu sửa, từ chối, chờ phân công, đang thực hiện, chấm và kết thúc theo [Rule](../docs/business/06-BUSINESS_FLOWS.md). Hiển thị nhánh ngoại lệ đúng trạng thái. Không dùng tỷ lệ tiến độ giả hoặc gán điểm 0 cho hồ sơ không hoàn thành.

### 6.2. M2 · Registration · Nguyễn Đức Vinh · 7 trang

| Thư mục và trang | Số | Thay đổi và kết quả cần kiểm tra |
|---|---:|---|
| `enrollment` · Phân bổ sinh viên | 1 | Bảng có tiêu đề, MSSV khi được cấp, tên, nhóm và trạng thái khóa. Tách thêm sinh viên, điều chỉnh danh sách và thay đại diện đặc biệt. Không làm mất lựa chọn của danh sách khi đổi cách trình bày. |
| `group` · Nhóm của tôi | 1 | Hiển thị sĩ số, thành viên, vai trò, lời mời đến và đi. Phân biệt chuyển quyền, loại thành viên, rời và giải tán. Nêu hệ quả và lý do bị khóa. |
| `topic` · Quản lý đề tài | 1 | Danh sách gọn, nhãn còn chỗ, đã duyệt, khóa hoặc ngừng sử dụng. Mở mô tả đầy đủ và biểu mẫu đúng đề tài. Khi lỗi mở lại đúng dòng. |
| `registration-request` · Đăng ký | 1 | Đổi vùng nhập theo lựa chọn đề tài có sẵn hoặc tự đề xuất. Giữ mục tiêu và phạm vi phù hợp. Tách lưu nháp, gửi, gửi lại, hiển thị lý do sửa, hạn và hệ quả khóa nhóm. |
| `review` · Xét duyệt | 1 | Hàng chờ và lịch sử riêng. Cùng lúc thấy nhóm, đề tài, lần gửi và trạng thái. Chỉ mở phần quyết định của hồ sơ đang chọn. Nêu điều kiện chặn, hạn riêng và lý do tương ứng. |
| `assignment` · Phân công | 1 | Tổng quan định mức, tách nhóm đang chờ với đã phân công. Mở biểu mẫu theo nhóm. Tách lý do thay GVHD, căn cứ về cơ hội nộp và tình trạng điều phối. |
| `closure` · Đối chiếu cuối đợt | 1 | Hai tab cho hồ sơ không hoàn thành và sinh viên chưa tham gia. Không trộn hai đối tượng. Hiển thị lần gửi đúng, điều kiện chặn và hậu quả trước xác nhận. |

Mỗi trang phải có tiêu đề trình duyệt riêng, xử lý 6 trang đang lặp “Đồ án môn học · Đồ án môn học”. Tìm kiếm, sắp xếp, phân trang và số đếm mới cần nguồn dữ liệu đầy đủ theo quyền. Không lấy số dòng của một trang làm tổng. Không chia nhỏ biểu mẫu ghi cả lớp nếu làm thay đổi phạm vi lưu.

### 6.3. M1 · Assessment · Trần Huy · 12 trang và 14 fragment

| Thư mục và trang | Số | Thay đổi và kết quả cần kiểm tra |
|---|---:|---|
| `milestone` · Danh sách và chi tiết | 2 | Menu thao tác không chồng. Ba thẻ đúng hạn, trễ, chưa nộp. Tách lịch chung, lịch nhóm, khóa chấm và ngoại lệ. |
| `milestone` · Tạo/sửa và gia hạn | 2 | Nhóm giờ mở, hạn đúng hạn và đóng nhận. Đối chiếu trước/sau, phạm vi lớp/nhóm, gia hạn đúng hạn và mở rộng nhận trễ. |
| `milestone` · Lịch của nhóm và xác minh cơ hội nộp | 2 | Dòng thời gian theo lịch hiệu lực, lịch sử gia hạn và bằng chứng. Dựng dữ liệu kiểm thử riêng cho ngoại lệ đang mở, đủ và chưa đủ căn cứ. |
| `submission` · Bài nộp | 1 | Bỏ nhãn trùng. Kéo thả bổ sung cho nút chọn tệp, có thao tác bàn phím, giữ PDF/ZIP tối đa 20 MiB. Đặt hạn hiệu lực gần nút nộp. Kiểm tra nộp lặp và xung đột phiên bản. |
| `feedback` · Hồ sơ hướng dẫn và phản hồi phiên bản | 2 | Tab hồ sơ, bài nộp, phản hồi theo quyền. Nhấn phiên bản đang xem, lịch lúc nộp và nhận xét theo thời gian. Phân biệt chưa có phản hồi với đã khóa. |
| `grading` · Chấm điểm | 1 | Giữ cột sinh viên khi cuộn. Tên truy cập của ô có sinh viên và tiêu chí. Nêu ô thiếu, ô sai, ô cần rà soát và lý do trả. Phân biệt tổng dự kiến với điểm đã chốt. |
| `publication` · Hàng chờ và kiểm tra công bố | 2 | Giữ thẻ thống kê và tab hiện có. Đưa đối tượng, lần chốt, điều kiện bắt buộc, cảnh báo và ma trận lên trước. Thu gọn thông tin tệp kỹ thuật. Quyết định trả có lý do hoặc công bố toàn bảng luôn gắn đúng lần chốt. |

Rà đủ 14 fragment theo nhóm gồm phản hồi (3), chấm điểm (3), mốc nộp (2), công bố (4) và nộp bài (2). Kiểm tra nhãn phiên bản, chỉ đọc, trạng thái trống, thông báo và hành động ở cả trang cha lẫn phần được nhúng.

## 7. Phân công và thứ tự triển khai sau khi duyệt

### 7.1. Ranh giới thay đổi

- **Huy điều phối phần chung** — Sau khi thống nhất, cập nhật [MASTER](../design-system/MASTER.md), [hướng dẫn frontend](../docs/guides/FRONTEND_GUIDE.md), [thành phần dùng chung](../docs/guides/UI_COMPONENTS.md) và mẫu trong `design-system/`. Rà `src/main/frontend/css/{tokens,base,layout,components,utilities,app}.css`. Đổi cả màu xanh ghi trực tiếp trong thanh bên, trạng thái nút và viền focus. Không thay màu xanh mang ý nghĩa thông tin bằng màu thương hiệu.
- **Khung và tương tác** — Rà `src/main/resources/templates/{layouts,fragments,error}/`, `src/main/resources/static/js/shared/` và `shared/web/PageShell.java`. Đánh giá khả năng tái sử dụng trước khi mở rộng thành phần. Dùng Thymeleaf, Tailwind 4.3.5, JavaScript thuần và CSS/SVG cho biểu đồ đơn giản. Không thêm thư viện hoặc dịch vụ bên ngoài trong phạm vi này.
- **Từng chủ module** — Sửa trang và fragment của mình tại `src/main/resources/templates/<module>/`, JS tại `src/main/resources/static/js/<module>/`, CSS riêng nếu cần tại `src/main/frontend/css/modules/<module>.css`. Mỗi chủ module xử lý dữ liệu trình bày và điều hướng trong phần mình sở hữu, kiểm thử theo package tương ứng dưới `src/test/java/vn/edu/ptit/courseproject/`.
- **Phối hợp** — Đối chiếu `AcademicAdminNavigation`, `StaffPages`, các controller nhóm, đăng ký và nơi tạo `PageShell` trong M1. Phần chung định dạng menu từ các liên kết hợp lệ. Chủ module xác định dữ liệu theo quyền bằng hợp đồng công khai. Không truy cập lớp nội bộ của bên khác.
- **Ngoài phạm vi tự quyết** — Không thay quy trình, quyền, trạng thái, API, cơ chế đăng nhập, công thức điểm, schema, migration, stub hoặc chữ ký hợp đồng. Phát sinh cần thiết phải tách riêng, nêu ảnh hưởng và thống nhất theo [quy trình phối hợp](../docs/guides/GIT_WORKFLOW.md). Với số liệu, bộ lọc hoặc cảnh báo chưa có căn cứ, dừng riêng phần đó. Không tạo dữ liệu giả trên trang thật.

### 7.2. Các đợt và đầu ra

Ước lượng ban đầu **16–24 ngày công** cho cả kế hoạch, bao gồm phần dựng mẫu, chưa tính thay đổi hợp đồng phát sinh. P0 ưu tiên tính đúng và an toàn thao tác, P1 ưu tiên bố cục và tính dễ dùng, P2 hoàn thiện chuyển động. Độ tương phản và khả năng dùng bàn phím được kiểm tra ngay từ đợt đầu.

| Đợt | Phụ trách | Công việc và điều kiện chuyển đợt | Ngày công |
|---|---|---|---:|
| 1 · P0 | Huy và cả nhóm | Đã duyệt 6 mẫu và lưu ảnh ở mục 3. Còn chụp hiện trạng ứng dụng trước khi sửa để đối chiếu theo vai trò và kích thước màn hình. | 1 |
| 2 · P0 | Chủ trang liên quan | Tái hiện lỗi mục 4, bổ sung kiểm thử hồi quy, khắc phục chồng nút và nhầm số thứ tự. Tách phụ thuộc dữ liệu cần duyệt. | 1–2 |
| 3 · P0 | Huy, Vinh, Nhi | Áp dụng bộ màu đã duyệt, cập nhật khung, bảng, biểu mẫu, menu, trạng thái, 5 trang lỗi và mẫu dùng chung. Kiểm tra chuyển qua ba module bằng cùng vai trò. | 2–3 |
| 4 · P1 | Nhi, phối hợp M1/M2 | Hoàn thiện Dashboard theo vai trò. Đổi lớp, lọc và kiểm tra đồng nhất số liệu, cảnh báo và liên kết. | 2–3 |
| 5 · P1 | Nhi | Hoàn thiện 20 trang M3 còn lại, kiểm tra danh mục, cấu hình, tra cứu và kết quả. | 2–3 |
| 6 · P1 | Vinh | Hoàn thiện 7 trang M2. Kiểm tra luồng nhóm, đăng ký, xét duyệt, phân công, đối chiếu. | 3–4 |
| 7 · P1 | Huy | Hoàn thiện 12 trang M1 và 14 fragment. Kiểm tra mốc, nộp, phản hồi, chấm và công bố. | 2–3 |
| 8 · P2 | Cả nhóm | Hoàn thiện hiệu ứng và bố cục theo kích thước. Kiểm tra giảm chuyển động, focus và nhập liệu liên tục. | 1–2 |
| 9 · P0 | Cả nhóm | Kiểm tra tích hợp, đối chiếu AT, ảnh trước/sau, danh sách tồn đọng và quyết định nghiệm thu. | 2–3 |

Các đợt 5–7 có thể triển khai song song theo người sở hữu sau khi ổn định phần chung. Mỗi đợt cần tái hiện lỗi hoặc ghi nhận trạng thái gốc, kiểm tra phần thay đổi, đối chiếu ngược với Rule và ghi nối nhật ký đúng module. Không tự commit, push hoặc merge.

## 8. Kiểm thử và nghiệm thu

### 8.1. Kiểm tra tự động theo phần thay đổi

| Phạm vi | Kiểm tra dự kiến | Điều kiện đạt |
|---|---|---|
| Khung chung | `npm run build:css`, `LayoutRenderingTest`, `UiResourceTest`, `UiFormTest`, `LoginTemplateTest`, `SemesterExampleTest`, rồi `npm run test:ui` theo [hướng dẫn](../docs/guides/GETTING_STARTED.md) | CSS đóng gói đúng, đủ thành phần, không tràn, không sai tiêu đề, trạng thái hoặc focus. Kiểm tra thêm trang thật ngoài bộ mẫu. |
| M1 | `MilestoneWebMvcTest`, `SubmissionWebMvcTest`, `SubmissionNavigationIntegrationTest`, `FeedbackWebMvcTest`, `GradingWebMvcTest`, `PublicationWebMvcTest` | Đúng lịch và phiên bản, nhãn lần chốt, điều kiện khóa, quyền tải, chấm và công bố. |
| M2 | `GroupFlowTest`, `ResubmissionWindowTest`, `M1M2WebMvcIntegrationTest`, bổ sung kiểm thử trình bày cho đủ 7 trang | Đúng người, lần gửi, lý do, hạn, đối tượng và danh sách đã chọn khi lỗi. |
| M3 | `AuthenticationIntegrationTest`, `AccountManagementIntegrationTest`, `CatalogAndClassIntegrationTest`, `ClassLifecycleIntegrationTest`, `LecturerAllocationIntegrationTest`, `RubricIntegrationTest`, `LookupReportDashboardIntegrationTest`, `ResultReportServiceTest` | Đúng quyền, lớp, số liệu, tiêu chí, kết quả và giới hạn CSV. |
| Xuyên module | `ThreeModuleProjectFlowTest`, `ThreeModuleBrowserScenario` và các kiểm tra mới về vùng bấm, mã hiển thị, menu, màu và bộ lọc | Chuyển module không mất ngữ cảnh hợp lệ, không giữ dữ liệu lớp cũ hoặc hiển thị hành động ngoài quyền. |
| Nếu đã duyệt thay đổi hợp đồng | `ContractSurfaceTest`, `ProviderSelectionTest`, `SharedTypesTest` và các ca kỳ vọng bên sử dụng liên quan | Bên cung cấp và bên sử dụng cùng hiểu dữ liệu mới. Không che xung đột bằng stub hoặc `@Primary`. |

Chạy nhóm nhỏ nhất đủ xác minh mỗi thay đổi. Đối chiếu [hướng dẫn kiểm thử](../docs/testing/TESTING_GUIDE.md), [ma trận AT](../docs/testing/ACCEPTANCE_MATRIX.md) và các ca [M1](../docs/testing/assessment.md), [M2](../docs/testing/registration.md), [M3](../docs/testing/academic.md). Lượt kiểm thử toàn bộ chỉ thực hiện tại mốc được duyệt. Kiểm tra Docker Linux/WSL 2 trước Testcontainers, dùng cấu hình thời gian Việt Nam của dự án và dựng lại CSS sau Maven clean.

### 8.2. Ma trận kiểm tra trực quan

- **Phạm vi** — Lập danh mục ảnh cho 40 trang và 5 trang lỗi. Dùng 1280×800 làm mốc trên máy tính. Kiểm tra thêm 1023/1024, 1279, 1366, 1440 và 1920px ở khung chung, bảng, biểu mẫu, ma trận và trang có rủi ro. Thử thu phóng Chrome 80%, 90%, 100%, 125%, 150% với các bảng nhiều thao tác.
- **Dữ liệu** — Không có dữ liệu, lọc không khớp, trang đầu/cuối, nhiều dòng, tên đề tài 200 ký tự, mô tả 5.000 ký tự, tên và email dài. Phân biệt số 0 với dữ liệu không được trả về.
- **Vùng bấm** — So sánh hình chữ nhật của các nút trong hai hàng liên tiếp, kiểm tra nút nằm trong đúng dòng, không bị phần tử khác che. Thử mở menu đầu/cuối bảng, xác nhận tên đối tượng bằng dữ liệu thử. Chỉ kiểm tra tràn ngang toàn trang sẽ bỏ sót lỗi chồng nút.
- **Bàn phím** — Tab, Shift+Tab, Enter, Space, Escape. Mở, đóng, trả focus, không mắc kẹt trong menu hay mất vị trí. Cuộn ngang chỉ trong vùng bảng có thể nhận focus. Chế độ giảm chuyển động vẫn giữ đủ nội dung.
- **Quyền và ngoại lệ** — Đổi lớp, mất quyền, hết phiên, lớp đã đóng, đổi Trưởng nhóm hoặc GVHD, bản ghi cũ, thao tác lặp và lỗi xác thực đầu vào. Giữ kiểm tra quyền trước lỗi chuyển kiểu, CSRF và escape. Không lộ thông tin qua HTML, trường ẩn, hộp thoại và JS.
- **Bằng chứng** — Lần khảo sát trước đã kiểm tra HTML của 39/40 trang và xem trực tiếp 15 trang trên Chrome. Trang xác minh cơ hội nộp chưa có tình huống demo phù hợp. Tạo tình huống trong dữ liệu kiểm thử riêng khi triển khai, không thay đổi dữ liệu đang sử dụng. Kết quả cũ không thay cho bằng chứng của bản mới.

### 8.3. Hành trình nghiệm thu

| Vai trò | Hành trình và nhánh cần kiểm tra |
|---|---|
| Phòng Giáo vụ | Tài khoản → Danh mục → Lớp → Phân bổ → Điều phối → Kiểm tra, trả hoặc công bố → Đối chiếu kết thúc lớp |
| Giảng viên phụ trách | Cấu hình → Tiêu chí → Đề tài → Xét duyệt → Phân công → Mốc nộp → Đối chiếu, kể cả ngoại lệ |
| GVHD | Hồ sơ → Phiên bản → Phản hồi → Bài khóa → Lưu nháp → Chốt → Nhận trả và chốt lại |
| Sinh viên và Trưởng nhóm | Xem tiêu chí khi chưa có nhóm → Nhóm, lời mời → Đăng ký, gửi lại → Bài nộp, phản hồi → Điểm cá nhân |
| Giảng viên kiêm nhiệm | Chuyển phạm vi phụ trách/hướng dẫn, kiểm tra nhóm trùng, quan hệ đã kết thúc và quyền đọc lịch sử |

### 8.4. Điều kiện bàn giao

Quyết định duyệt thiết kế và ảnh tham chiếu đã lưu ở mục 3. Danh sách dưới đây dành cho nhóm đối chiếu khi bàn giao ứng dụng.

- [ ] Sáu mẫu theo phong cách PTIT đã duyệt, có ảnh trên máy tính, bảng màu được lưu cùng phiên bản.
- [ ] Đủ 40 trang, 14 fragment riêng, 36 thành phần chung, 2 layout và 5 trang lỗi được đối chiếu.
- [ ] Không còn nút chồng dòng, thao tác nhầm đối tượng hay ID được trình bày như số thứ tự.
- [ ] Menu, lớp, bộ lọc, dữ liệu và trạng thái đồng nhất theo quyền.
- [ ] Các cặp màu, focus, bàn phím, giảm chuyển động, cửa sổ thu nhỏ và độ phóng đại được kiểm chứng.
- [ ] Có bằng chứng cho cả trạng thái bình thường, rỗng, lỗi và chỉ đọc. Ghi riêng ca chưa chạy hoặc bị chặn.
- [ ] Có kết quả kiểm thử theo module và xuyên module, đối chiếu mã UI, FR, BR, AT tương ứng, lưu nhật ký đúng chủ sở hữu.

## 9. Căn cứ kiểm soát phạm vi

Dùng [phân công 5.0](../REQUIREMENTS.md), [kiến trúc 1.1](../docs/architecture/PROJECT_ARCHITECTURE.md), [ranh giới module](../docs/architecture/MODULE_BOUNDARIES.md), [sơ đồ thư mục](../docs/architecture/ARCHITECTURE_MAP.md), [hồ sơ công nghệ](../TECHNOLOGY_PROFILE.md), [quyền theo tác nhân](../docs/business/01-ACTORS_AND_PERMISSIONS.md), [biểu mẫu và yêu cầu chức năng](../docs/business/03-FUNCTIONAL_REQUIREMENTS.md), [NFR05](../docs/business/04-NON_FUNCTIONAL_REQUIREMENTS.md), [quy tắc frontend](../docs/rules/domains/frontend-architecture.md) và [hướng dẫn UI01–UI11](../docs/guides/FRONTEND_GUIDE.md). Đối chiếu RULE_ver12 mục 3, 15 và 18 khi triển khai.

Bản này được lưu tại `plan/` theo yêu cầu của chủ dự án. Các ô nghiệm thu ở trên chỉ theo dõi kế hoạch cải thiện giao diện, độc lập với checkbox yêu cầu do người dùng quản lý.
