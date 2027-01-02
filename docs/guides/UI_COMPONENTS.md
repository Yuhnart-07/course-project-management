# Thư viện thành phần Base UI 1.3

[Trang chủ](../../README.md) · [Bắt đầu](GETTING_STARTED.md) · [Thiết kế và màu sắc](../../design-system/MASTER.md) · [Trang theo quyền](FRONTEND_GUIDE.md) · [Cây thư mục](../architecture/ARCHITECTURE_MAP.md) · [Quy tắc frontend](../rules/domains/frontend-architecture.md) · [Thymeleaf và Tailwind](../rules/profiles/frontend-thymeleaf-tailwind.md)

Đây là đặc tả để triển khai. Tên dưới đây là tên thành phần giao diện. Các đầu vào mô tả dữ liệu hiển thị của View Model, không quy định chữ ký Java hay hợp đồng liên module.

## 1. Cách ghép trang

1. Tra [phân công](../../REQUIREMENTS.md), mã UI và [biểu mẫu BM](../business/03-FUNCTIONAL_REQUIREMENTS.md). Chọn layout và mẫu trang trong MASTER.
2. Spring MVC cấp dữ liệu đã giới hạn phạm vi, nhãn, lỗi, lựa chọn hợp lệ và thao tác được phép. Dùng Thymeleaf để dựng trang. Hiển thị tên, mô tả, lý do và nhận xét dưới dạng văn bản đã escape.
3. Ghép fragment từ `src/main/resources/templates/fragments/{layout,ui,form}/`. Dùng khung chung nhưng đặt cột, nội dung ô, trường nghiệp vụ và điều kiện riêng trong `templates/<module>/<feature>/`. Phần chỉ tái sử dụng trong chức năng đặt ở `fragments/` cạnh trang.
4. Dùng token chung, tránh tự định nghĩa lại màu và khoảng cách. JavaScript thuần hỗ trợ tương tác. Mỗi lần ghi phải có bảo vệ CSRF và kiểm tra lại quyền, quan hệ, trạng thái, hạn và phiên bản tương ứng ở máy chủ theo [quy tắc bảo mật](../rules/domains/security-and-auth.md) và [hợp đồng giao dịch](../contracts/CROSS_MODULE_TRANSACTIONS.md).

## 2. Danh mục thành phần

Tên trong cột đầu tương ứng tệp HTML cùng tên trừ các biến thể ghi rõ. Các vùng nội dung nhận fragment của trang gọi.

### Layout và khung nội dung

| Thành phần | Đầu vào | Cách hiển thị |
| --- | --- | --- |
| `layout/head`, `layout/scripts` | Tiêu đề, tài nguyên dùng chung và riêng | Nạp một lần trong layout, đặt ngôn ngữ trang là tiếng Việt |
| `layout/sidebar` | Nhóm mục được xem, mục hiện tại | Ẩn nhóm rỗng, đánh dấu mục hiện tại, giữ menu truy cập được bằng bàn phím |
| `layout/navbar` | Lớp, lựa chọn hợp lệ, người dùng, vai trò | Bỏ bộ chọn lớp ở trang không cần lớp, menu tài khoản ở phải |
| `layout/breadcrumb`, `layout/footer` | Cấp trang, nội dung cuối trang nếu có | Chỉ liên kết tới nơi được xem, cấp hiện tại là chữ |
| `ui/page-header`, `ui/section-header` | Tiêu đề, mô tả, vùng thao tác | Một tiêu đề chính, tiêu đề vùng theo thứ bậc. Nút chính bên phải |
| `ui/card` | Đầu, thân, chân | Chỉ thân là bắt buộc. Dùng nền trắng và viền theo MASTER |
| `ui/stat-card` | Nhãn, giá trị, biểu tượng, kiểu màu | Phân biệt số 0 với thiếu dữ liệu. Số liệu phải cùng phạm vi với trang |

### Biểu mẫu và thao tác

| Thành phần | Đầu vào | Cách hiển thị |
| --- | --- | --- |
| `ui/button` | Nhãn, loại nút, kiểu, trạng thái, biểu tượng | Primary cho thao tác chính, secondary cho hủy/quay lại, danger cho hành động gây mất dữ liệu, link cho điều hướng. Khai báo rõ nút gửi |
| `form/input` | Trường, nhãn, kiểu, giá trị, gợi ý, lỗi | Các biến thể input, password-input và number-input dùng chung khung. Không điền lại mật khẩu. Ràng buộc số theo BM |
| `form/textarea` | Trường, nhãn, nội dung, lỗi | Mô tả hoặc lý do nhiều dòng, giữ xuống dòng |
| `form/select` | Nhãn, lựa chọn, giá trị hiện tại | Chỉ đưa lựa chọn còn được xem vào HTML |
| `form/checkbox`, `form/radio` | Nhóm, lựa chọn, giá trị đã chọn | Nhãn nhóm và từng lựa chọn rõ ràng, phân biệt nhiều và một lựa chọn |
| `form/date-time` | Nhãn mốc, ngày giờ, hướng dẫn | Biến thể date-time-input. Ghi rõ loại mốc, hiển thị lịch hiệu lực cạnh lịch dự kiến khi cần |
| `form/file-upload` | Nhãn, giới hạn, tệp vừa chọn, lỗi | BM09 nhận PDF hoặc ZIP tối đa 20 MiB (20.971.520 byte). Máy chủ xác minh nội dung. Hiển thị tên và dung lượng, hướng dẫn chọn lại sau khi tải trang. BM09 theo [quy tắc tệp](../rules/domains/file-storage.md) |
| `form/field-error`, `form/error-summary` | Lỗi trường và lỗi toàn biểu mẫu | Liên kết lỗi với trường, dẫn từ tóm tắt đến ô cần sửa. Tránh lặp thông báo |
| `form/form-actions` | Nút gửi, hủy và thao tác phụ | Sau nhóm trường cuối. Khi xử lý, chặn gửi lặp trên giao diện và khôi phục khi thất bại |

Mỗi trường có nhãn gắn đúng định danh. Nêu rõ trường bắt buộc bằng chữ hoặc chú giải. Chỉ dùng placeholder làm ví dụ. Với nhiều dòng điểm, tên truy cập của ô gồm sinh viên và tiêu chí.

### Danh sách và chi tiết

| Thành phần | Đầu vào | Cách hiển thị |
| --- | --- | --- |
| `ui/tabs` | Danh sách mục, mục đang xem | Gạch đỏ dưới mục hiện tại. Dùng liên kết cho chuyển trang, hỗ trợ bàn phím khi đổi nội dung tại chỗ |
| `ui/toolbar` | Vùng tìm, lọc, sắp xếp, thao tác | Biến thể table-toolbar. Giữ thứ tự đọc khi xuống hàng |
| `form/search`, `form/filter` | Từ khóa, lựa chọn, điều kiện hiện hành | search-box có nhãn mô tả đối tượng tìm. Đổi bộ lọc về trang đầu, giữ bộ lọc khi phân trang |
| `ui/table` | Tiêu đề cột, dòng, vùng rỗng, chân bảng | Khung data-table dùng bảng HTML có tiêu đề cột. Trang sở hữu định nghĩa ô. Chỉ hiển thị sắp xếp được hỗ trợ |
| `ui/pagination` | Khoảng dòng, tổng, trang hiện tại, liên kết | Tổng bên trái, chọn trang bên phải. Vô hiệu hóa trước/sau ở biên, tránh hiển thị 1–0 |
| `ui/badge` | Loại đối tượng, nhãn, kiểu | status-badge tra bảng màu MASTER theo đúng loại đối tượng |
| `ui/action-dropdown` | Đối tượng, hành động được phép | Tên nút chứa ngữ cảnh dòng. Ẩn khi rỗng, đóng bằng Escape và trả focus |
| `ui/empty-state` | Tiêu đề, mô tả, thao tác nếu hợp lệ | Phân biệt chưa có dữ liệu với không khớp bộ lọc. Có thể xóa lọc ở trường hợp sau |
| `ui/detail-list` | Cặp nhãn và giá trị theo quyền | Dùng cho thông tin lớp, nhóm, lần gửi. Không đưa trường bị hạn chế vào DOM |

### Phản hồi và hộp thoại

| Thành phần | Đầu vào | Hành vi |
| --- | --- | --- |
| `ui/modal` | Tiêu đề, nội dung, nút đóng, chân | Chuyển focus vào hộp, giữ Tab trong hộp, Escape đóng mà không gửi, trả focus về nút mở |
| `ui/confirm-dialog` | Đối tượng, phạm vi, hệ quả, tên hành động | Hiện nút hủy rõ ràng. Ví dụ “Công bố toàn bảng điểm” kèm nhóm và lần chốt |
| `ui/toast` | Kết quả ngắn, kiểu | Thông báo thành công sau khi máy chủ xác nhận. Có vùng thông báo cho trình đọc màn hình |
| `ui/alert` | Mức độ, nội dung, hướng xử lý | Lỗi nghiệp vụ ở lại trên trang. Biến thể conflict-alert yêu cầu tải lại, access-denied chỉ báo thiếu quyền |
| `ui/loading` | Vùng bận, nhãn đang xử lý | Có chữ và trạng thái bận, kết thúc khi có kết quả hoặc lỗi |

Dùng trang lỗi `error/{400,403,404,409,500}.html` theo kết quả xử lý hiện hành. Không lộ chi tiết hệ thống, dữ liệu cũ hay đối tượng ngoài quyền qua thông báo, thuộc tính ẩn hoặc mã JavaScript.

## 3. Tài nguyên và ranh giới

| Vị trí dưới `src/main/` | Trách nhiệm |
| --- | --- |
| `frontend/css/app.css` | Đầu vào Tailwind CLI. Dùng tokens.css, base.css, layout.css, components.css, utilities.css và phần riêng trong modules/ |
| `frontend/css/modules/{academic,registration,assessment}.css` | Kiểu riêng của chức năng. Cả chế độ watch và đóng gói đều quét template và JavaScript. CSS sinh ra nằm ở static/css/ trên classpath |
| `resources/static/js/shared/` | Theo kiến trúc 1.1, main.js đảm nhiệm khởi tạo ứng dụng (vai trò app.js trong phác thảo). Dùng sidebar.js, dropdown.js, modal.js, confirm.js, toast.js, form.js và table.js |
| `resources/static/js/<module>/` | Tương tác chuyên biệt như chọn lần gửi hoặc rà soát ma trận điểm |
| `resources/static/fonts/`, `icons/`, `images/brand/` | Inter, Font Awesome Free và logo.svg của hệ thống |

## 4. Mẫu tái sử dụng khi triển khai

- **Nhi · Danh mục học kỳ**. Ghép page-header, toolbar, table, empty-state và pagination. Form BM02.2 dùng input, trường thời gian theo đặc tả, field-error và form-actions. Mẫu CRUD chỉ minh họa thao tác được phép.
- **Vinh · Hàng chờ**. Dùng stat-card, tabs, toolbar, table và badge. Đặt cột lần gửi và nội dung xét duyệt trong Registration. Hiển thị lý do chặn tại hồ sơ.
- **Huy · Bảng điểm**. Dùng card, alert, input kiểu số, error-summary và confirm-dialog. Ma trận điểm cùng dấu rà soát thuộc Assessment. Phân biệt lưu nháp, chốt và công bố theo tác nhân.

## Giao diện gọi thực tế · 1.0

Mỗi tệp trong [fragments](../../src/main/resources/templates/fragments/) có một fragment render. Xem [trang ghép đủ thành phần](../../src/test/resources/templates/ui-test/gallery.html), [UI06, UI07, UI09](../../src/test/resources/templates/ui-test/examples.html) và [form ghi thử](../../src/test/resources/templates/ui-test/edit.html). Khai báo doctype tại trang gọi. Truyền tham số theo thứ tự. Dùng `~{}` cho vùng fragment không có nội dung.

```html
<!doctype html>
<html lang="vi" th:replace="~{layouts/main :: page('Hồ sơ',${shell},~{::article})}">
<article class="stack">
  <th:block th:replace="~{fragments/ui/page-header :: render('Hồ sơ',${semester},~{})}"></th:block>
  <th:block th:replace="~{fragments/ui/badge :: render(${badge})}"></th:block>
</article>
</html>
```

- Xác thực dùng `layouts/auth :: page('Đăng nhập',~{::form})`. Layout tự đặt h1. Main nhận PageShell và để trang gọi đặt một h1. Các tên pageTitle và pageContent dành riêng cho layout.
- [PageShell](../../src/main/java/vn/edu/ptit/courseproject/shared/web/PageShell.java) nhận user, role, current, groups, classes, selected, account, crumbs. Link nhận nhãn, URL và ký tự Solid. Chỉ cấp URL nội bộ đáng tin cậy. Các thao tác ghi dùng form method post và th:action, không dùng liên kết.
- [StatusBadge](../../src/main/java/vn/edu/ptit/courseproject/shared/web/StatusBadge.java) dùng project(status.name()) cho hồ sơ, sheet(status.name()) cho bảng điểm. Chỉ tạo nhãn trung tính “Chưa có” khi đã có quyền xem và thật sự chưa có bảng. Truyền null để bỏ vùng bị hạn chế. Không tự suy ra quyền xem từ trạng thái.
- [PageLinks.of](../../src/main/java/vn/edu/ptit/courseproject/shared/web/PageLinks.java) nhận PageRequest, PageResult đã lọc và hàm tạo URL từ chỉ số trang bắt đầu ở 0. Trang gọi giữ bộ lọc khi chuyển trang, đặt lại chỉ số 0 khi đổi lọc, kiểm tra sort theo danh sách cho phép. Truyền tr cho columns và rows, vùng rỗng phù hợp và pagination cho foot.
- Trường đơn dùng id cũng làm name. Ví dụ `form/input :: render('title','Tên','text',${dto.title},true,null,${fieldError})`. Dùng kiểu chữ thường theo HTML. Select, checkbox, radio nhận Map mã và nhãn, nhóm chọn nhận Collection chứa mã đã chọn. Kiểm tra bắt buộc và giới hạn ở máy chủ. Error-summary nhận Map theo id, khóa rỗng cho lỗi chung.
- Dùng data-modal trỏ tới id hộp, data-close để đóng. Nút submit có data-confirm trỏ tới confirm-dialog, name và value cho hành động. Đặt phiên bản trong form gốc. Giữ nút Hủy là type button. Dùng role tablist, tab và tabpanel liên kết bằng aria-controls, aria-labelledby cho tab tại chỗ. Dùng ui/tabs cho điều hướng GET.
- Với thông tin chưa được phép xem, loại khỏi View Model trước khi render, kể cả URL, nhãn phụ, số đếm và nội dung dialog. Các biến thể màu lấy theo MASTER. Dùng th:text cho dữ liệu động.

## Ví dụ BM01 và BM02.2

Fragment `form/input :: withAutocomplete(id,label,type,value,required,hint,error,autocomplete)` cho phép chỉ rõ autocomplete. BM01 dùng username, current-password và new-password. Biến thể render cũ giữ cùng tham số. Với type password, giá trị đầu vào bị bỏ khi dựng HTML.

Mẫu học kỳ dùng layout main, page-header, table, empty-state, input, date-time, error-summary và form-actions. Trong MVC thử, service kiểm lại quyền trước khi dựng lỗi. Giữ giá trị được phép xem và đánh dấu lỗi ngày sai kiểu theo ID trường. [Biểu mẫu học kỳ](../../src/dev/resources/templates/examples/semester/form.html)

### Kiểm tra bố cục và tương tác

- Giữ ô bảng ở dạng ô. Đặt nhóm nút trong phần tử con có lớp `row`. Khi có nhiều thao tác, dùng `details.actions` và ghi tên đối tượng cho trình đọc màn hình. Thử mở dòng đầu và cuối bằng bàn phím.
- Cung cấp nhãn văn bản bên cạnh trạng thái màu và thanh tiến độ. Chỉ áp dụng hiệu ứng khi người dùng không yêu cầu giảm chuyển động.
- Trang lỗi có thể được kết xuất ngoài ngữ cảnh web. Dùng đường dẫn tĩnh tới CSS ở gốc ứng dụng và chỉ trình bày thông báo đã được xử lý.
