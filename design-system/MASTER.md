# Base UI 1.0 · Quản lý đồ án môn học

**Đã chốt ở bước 4** · Giao diện sáng theo QLVT · Huy phụ trách phần dùng chung

[Thành phần và cách ghép trang](../docs/guides/UI_COMPONENTS.md) · [Áp dụng UI01–UI11](../docs/guides/FRONTEND_GUIDE.md) · [Kiến trúc 1.1](../docs/architecture/ARCHITECTURE_MAP.md) · [Công nghệ](../TECHNOLOGY_PROFILE.md)

Tài liệu này quyết định hình thức và bố cục. [Rule nghiệp vụ](../docs/business/00-OVERVIEW.md), [quyền trên dữ liệu](../docs/business/01-ACTORS_AND_PERMISSIONS.md) và [phân công 5.0](../REQUIREMENTS.md) quyết định dữ liệu, thao tác và chủ trang. Tên menu là điểm vào chức năng, có thể dẫn tới một tab trong trang. Thiết kế không bổ sung API, quyền hay trạng thái.

## 1. Đối chiếu với QLVT

Các đường dẫn sau tính từ thư mục QLVT, dùng để so sánh giao diện khi triển khai. Nhóm có thể dựng trang chỉ với thông số bên dưới.

| Nguồn tham chiếu | Đặc điểm giữ lại | Áp dụng cho đồ án |
| --- | --- | --- |
| `client/views/layouts/main.ejs` | Inter, Font Awesome Free, khung nội dung cuộn riêng | Thymeleaf dựng HTML, Tailwind CSS 4 biên dịch qua CLI, JavaScript thuần |
| `client/views/components/sidebar.ejs` | Nền navy, nhóm menu, vạch xanh ở mục hiện tại | Mũ tốt nghiệp và chữ “Đồ án môn học”, nhóm chức năng theo quyền |
| `client/views/components/navbar.ejs` | Thanh trắng bám trên, avatar và tên | Vùng trái ưu tiên lớp học phần, tìm kiếm nằm ở danh sách |
| `client/public/css/style.css` | Màu nền, màu thương hiệu, viền, thẻ, bảng | Dùng bộ màu trạng thái Base UI 1.0 ở mục 2 |
| `client/views/materials/index.ejs` | Tiêu đề, thống kê, tab, bộ lọc, bảng và phân trang | Mẫu hàng chờ UI06 ở mục 5 |
| `client/views/auth/login.ejs` | Thẻ trắng căn giữa, nhãn trên ô | Đăng nhập và đổi mật khẩu bắt buộc theo BM01 |

## 2. Quy chuẩn hiển thị

### Màu

| Token | Giá trị | Cách dùng |
| --- | --- | --- |
| `primary` | `#0088FF` | Điểm nhấn, biểu tượng, chỉ báo tab, vạch chọn |
| `primary-hover` | `#0070E0` | Phản hồi khi trỏ chuột |
| `primary-active` | `#005CBD` | Nhấn, liên kết trên nền sáng, nền nút cần tương phản với chữ trắng |
| `primary-light` | `#EBF5FF` | Dòng được chọn, nền xanh nhạt |
| `sidebar` / `sidebar-brand` | `#111827` / `#0B1320` | Điều hướng và vùng nhận diện |
| `background` / `surface` | `#F4F6F8` / `#FFFFFF` | Nền ứng dụng và thẻ, thanh trên, hộp thoại |
| `text-main` / `text-muted` | `#1E293B` / `#64748B` | Nội dung chính và phụ |
| `border` / `surface-hover` | `#E2E8F0` / `#F8FAFC` | Đường chia, dòng khi trỏ chuột |

Dùng màu nhấn cho biểu tượng và viền. Cặp chữ/nền dưới đây là hướng dẫn phối màu cho nhãn nhỏ. Luôn hiện đủ tên trạng thái bằng tiếng Việt theo [vòng đời hồ sơ và bảng điểm](../docs/business/05-STATE_MACHINES.md).

| Kiểu | Màu nhấn | Chữ / nền gợi ý | Hồ sơ đồ án | Bảng điểm |
| --- | --- | --- | --- | --- |
| neutral | #64748B | #475569 / #F1F5F9 | Nháp (`DRAFT`) | Nháp (`DRAFT`) |
| information | #2563EB | #1E40AF / #EFF6FF | Đã gửi đăng ký (`SUBMITTED`), Đã nộp cuối kỳ (`FINAL_SUBMITTED`), Đã chốt điểm (`GRADED`) | Đã chốt (`FINALIZED`) |
| warning | #D97706 | #92400E / #FFFBEB | Yêu cầu sửa (`REVISION_REQUIRED`) | — |
| danger | #DC2626 | #991B1B / #FEF2F2 | Từ chối (`REJECTED`), Không hoàn thành (`NOT_COMPLETED`) | — |
| processing | #7C3AED | #5B21B6 / #F5F3FF | Đang thực hiện (`IN_PROGRESS`), Đang chấm điểm (`GRADING`) | — |
| success | #16A34A | #166534 / #F0FDF4 | Đã duyệt (`APPROVED`), Hoàn thành (`COMPLETED`) | Đã công bố (`PUBLISHED`) |

Khi chưa có bảng điểm, hiển thị “Chưa có” ở nơi được phép xem. Không suy ra bảng điểm Nháp từ hồ sơ Nháp. Cảnh báo hạn và tình trạng điều phối hiển thị riêng với trạng thái hồ sơ.

### Chữ, biểu tượng và kích thước

Dùng Inter hỗ trợ tiếng Việt, dự phòng Segoe UI và sans-serif. Biểu tượng Font Awesome Free cùng phong cách nét đặc của QLVT. Nút chỉ có biểu tượng cần tên truy cập. Biểu tượng trang trí không lặp lại nhãn cho trình đọc màn hình.

| Thành phần | Cỡ chữ / độ đậm | Bố trí |
| --- | --- | --- |
| Tiêu đề trang | 24px / 700 | Căn trái, thao tác chính ở phải |
| Tiêu đề hộp thoại, thẻ | 18px / 600, 16px / 600 | Tách khỏi nội dung bằng khoảng trống |
| Nội dung, menu, nhãn trường | 14px / 400, 500, 500 | Nhãn ở trên trường |
| Dữ liệu, đầu cột | 13.5px / 400, 12px / 600 | Đầu cột viết hoa, nền xám nhạt |
| Nhãn trạng thái, chữ phụ | 12px / 500, 400 | Cho phép xuống dòng khi cần |

- Thang khoảng cách 4, 8, 12, 16, 20, 24, 32px. Thẻ trắng cách nhau 16px, bo 12px, viền mảnh, bóng nhẹ. Nút và ô nhập cao 40px, bo 8px.
- Bảng có đệm ngang 16px, dọc khoảng 12px ở đầu cột và 13px ở thân. Dòng một hàng chữ cao khoảng 48–52px. Tăng chiều cao khi tên đề tài dài. Căn phải số đo, căn trái văn bản, thao tác ở cuối dòng.

## 3. Hai layout

**Main** · Sidebar cố định rộng 240px. Vùng logo cao 56px thẳng hàng với navbar trắng cao 56px, có viền dưới. Nhãn nhóm menu viết hoa, chữ menu xám sáng. Mục hiện tại có nền xanh phủ 15%, vạch xanh trái 2px và dấu hiệu lựa chọn cho trình đọc màn hình. Menu dài cuộn được.

Navbar trái hiển thị lớp hiện hành trên trang theo lớp. Chỉ liệt kê lớp được phép chọn. Phải có avatar, họ tên, vai trò và menu thông tin cá nhân, đổi mật khẩu, đăng xuất. Nội dung cuộn riêng, căn giữa rộng tối đa 1400px, đệm 24px. Khi đổi lớp, lấy lại menu, quyền, bộ lọc và số liệu đúng phạm vi. Không mang lựa chọn hồ sơ của lớp cũ sang lớp mới.

**Auth** · Nền xám nhạt, thẻ trắng căn giữa rộng tối đa khoảng 448px, thu theo màn hình. Từ trên xuống gồm biểu tượng, tên hệ thống, tiêu đề thao tác, thông báo, trường BM01 và nút chính toàn chiều rộng. Không có sidebar, đăng ký tự do hay khôi phục qua email.

### Thích ứng màn hình

| Chiều rộng | Hành vi |
| --- | --- |
| Từ 1280px | Sidebar cố định, bố cục đầy đủ, thẻ thống kê cùng hàng khi đủ chỗ |
| 1024–1279px | Giữ sidebar, đệm nội dung 16px, cho phép thanh công cụ xuống hàng |
| 768–1023px | Menu thu mở, bộ lọc tự xuống hàng, chuyển chi tiết sang một cột khi thiếu chỗ |
| Dưới 768px | Menu trượt có nút đóng, thẻ và biểu mẫu một cột, thao tác chính dưới tiêu đề |

Bảng rộng cuộn ngang trong khung có thể nhận focus. Giữ liên hệ giữa tên sinh viên, tiêu chí và ô điểm. Tránh cuộn ngang toàn trang. Mốc 390px vẫn là đề xuất của [NFR05](../docs/business/04-NON_FUNCTIONAL_REQUIREMENTS.md).

## 4. Điều hướng theo tác nhân

Mỗi tác nhân có mục **Tổng quan**. Bảng dưới liệt kê thứ tự nhóm và mục còn lại. Các thao tác đặc biệt nằm ngay trong trang liên quan.

| Phạm vi | Nhóm và mục điều hướng |
| --- | --- |
| Phòng Giáo vụ | **Quản lý đào tạo** · Tài khoản, Danh mục đào tạo, Lớp học phần, Phân bổ sinh viên |
| | **Điều phối** · Nguồn lực hướng dẫn, Kế hoạch lớp, Xử lý ngoại lệ |
| | **Kết quả** · Kiểm tra và công bố điểm, Kết thúc lớp |
| Giảng viên phụ trách lớp | **Lớp học phần** · Cấu hình lớp, Đề tài, Xét duyệt đăng ký, Phân công GVHD |
| | **Đánh giá** · Lịch nộp, Tiêu chí đánh giá, Kết quả |
| | **Xử lý cuối đợt** · Hồ sơ không hoàn thành, Sinh viên chưa tham gia |
| Giảng viên hướng dẫn (GVHD) | **Hướng dẫn** · Đồ án được phân công, Bài nộp và phản hồi |
| | **Đánh giá** · Chấm điểm, Kết quả |
| Sinh viên | **Đăng ký đồ án** · Nhóm của tôi, Lời mời, Danh sách đề tài, Hồ sơ đăng ký |
| | **Thực hiện đồ án** · Đồ án của tôi, Bài nộp và phản hồi, Tiêu chí đánh giá |
| | **Kết quả** · Điểm của tôi |

Trưởng nhóm nhận thêm thao tác trong ngữ cảnh nhóm. Giảng viên kiêm nhiệm thấy các mục hợp lệ của cả hai phạm vi, gộp mục trùng và phân biệt rõ lớp phụ trách với nhóm hướng dẫn. Máy chủ kiểm tra riêng từng quan hệ trên từng đối tượng.

## 5. Sáu mẫu trang

| Mẫu | Trình tự nội dung |
| --- | --- |
| Authentication | Auth → thông báo → biểu mẫu → thao tác chính |
| Dashboard | Lớp hoặc phạm vi → số liệu → cảnh báo → việc chờ xử lý |
| List | Tiêu đề và thao tác → thống kê khi hữu ích → thẻ chứa tab, thanh lọc, bảng và phân trang |
| Form | Tiêu đề → nhóm trường trong thẻ → lỗi tại trường → lưu và hủy |
| Detail | Tên, trạng thái và ngữ cảnh → tab nội dung bên trái → thẻ thông tin liên quan bên phải |
| Review | Đối tượng và phiên bản → bằng chứng cần xem → quyết định và lý do theo BM → xác nhận khi áp dụng |

**Mẫu đối chiếu UI06** · Giảng viên phụ trách chọn lớp trên navbar. Dưới “Xét duyệt đăng ký” là học kỳ và năm học. Ba thẻ Chờ xét duyệt, Yêu cầu sửa, Đã duyệt phản ánh cùng lớp. Thẻ trắng bên dưới có tab Hàng chờ và Lịch sử, ô tìm theo nhóm hoặc đề tài và lựa chọn sắp xếp. Hàng chờ gồm Nhóm, Đề tài, Lần gửi, Thời điểm gửi, Trạng thái và Xem hồ sơ. Dòng chờ mang nhãn “Đã gửi đăng ký”. Cuối bảng có khoảng dòng, tổng và phân trang. Xem hồ sơ mở mẫu Review với lần gửi, hạn, định mức và căn cứ quyết định theo BM06.2.

**Mẫu đối chiếu UI07 và UI09** · Trang chi tiết đặt Tổng quan, Bài nộp và Phản hồi ở vùng chính, thành viên, GVHD và lịch ở cột phụ theo quyền. Trang chấm đặt thông tin bài khóa trên ma trận sinh viên × ba tiêu chí, hiển thị trọng số thực tế và tổng điểm. Tách Lưu nháp khỏi Chốt bảng điểm.

## 6. Phạm vi bàn giao

Huy chuẩn bị layout, thành phần dùng chung, CSS, JavaScript, đăng nhập mẫu và CRUD mẫu khi triển khai. Nhi tích hợp xác thực. Vinh và Nhi dùng lại nền chung cho trang phụ trách. Thống nhất với Huy trước khi đổi thành phần dùng chung. Tệp `design-system/preview.html` và tài nguyên minh họa thuộc giai đoạn triển khai theo kế hoạch được duyệt.
