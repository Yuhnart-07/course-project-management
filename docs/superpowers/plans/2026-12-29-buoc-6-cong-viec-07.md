# Bước 6 · Công việc 07 · Base UI 1.0 và đóng gói CSS

**Bản đề xuất 1 · 29/12/2026 · Huy thực hiện · Chưa triển khai**

**Mục tiêu** — Ba module có thể ghép trang Thymeleaf từ cùng hai layout và thư viện thành phần. Sáu mẫu minh họa phải dùng đúng giao diện đã chốt. CSS, font, biểu tượng và JavaScript phải tải được ở cả chế độ phát triển và bản đóng gói.

**Thẩm quyền** — [Kế hoạch nền tảng v1.0 §3 việc 07 và §4–6](2026-12-28-nen-tang-dung-chung-v1.0.md), [điều phối 04–10 §6](2026-12-29-buoc-6-thuc-hien-04-10.md), [phân công 5.0](../../../REQUIREMENTS.md), [kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md), [cây đích](../../architecture/ARCHITECTURE_MAP.md), [công nghệ](../../../TECHNOLOGY_PROFILE.md), [chỉ mục Rule](../../rules/00-CORE_PRINCIPLES.md) và [chỉ mục nghiệp vụ](../../business/00-OVERVIEW.md). [MASTER](../../../design-system/MASTER.md) quyết định hình thức. [UI_COMPONENTS](../../guides/UI_COMPONENTS.md) quy định thành phần. [FRONTEND_GUIDE](../../guides/FRONTEND_GUIDE.md), [quyền §3.3, §3.14](../../business/01-ACTORS_AND_PERMISSIONS.md), [BM](../../business/03-FUNCTIONAL_REQUIREMENTS.md) và [vòng đời](../../business/05-STATE_MACHINES.md) quyết định nội dung được xem.

**Phạm vi** — Tiếp tục phương án B theo [biên bản 05](../../testing/2026-12-29-nen-tang-v1.0-05.md). Sau 07 là mẫu xuyên tầng 08, kiểm M2 trên máy Huy, 09 và phần chuẩn bị 10 trước khi gửi nền cho Vinh và Nhi. Giữ phân công trang, hợp đồng Java, schema, seed và bản kế hoạch đã duyệt. Không tạo API hoặc quyền mới, không làm thay UI01–UI11 thật. BM01 trong ứng dụng, CRUD BM02.2 và stub dành cho 08. Tích hợp image Docker dành cho 09. Kiểm toàn bộ nền một lượt ở M3.

## 1. Hiện trạng và năm rủi ro

| Quan sát tại dự án | Quyết định và phép kiểm |
| --- | --- |
| [package.json](../../../package.json) và [khóa npm](../../../package-lock.json) đã ghim Tailwind CSS và CLI 4.3.5. Máy có Node 24.21.0, npm 11.19.0 và đúng hai gói. Chưa có scripts, nguồn CSS, JS chung, Inter, Font Awesome hoặc logo | 07.1–02 kiểm CSS từ lớp Tailwind chỉ xuất hiện trong HTML và JS, font tiếng Việt và tải ngoại tuyến. Không để bản preview che lỗi quét nguồn thật |
| Sau việc 05, [pom.xml](../../../pom.xml) tách target/, target/dev/ và target/demo/. Chưa có generated-resources | 07.2 và 07.7 dùng đường dẫn cố định theo gốc dự án. So byte CSS nguồn sinh ra, từng JAR và phản hồi HTTP. Kiểm riêng watch khi JVM đang chạy |
| [SecurityConfig](../../../src/main/java/vn/edu/ptit/courseproject/config/SecurityConfig.java) chặn khách ngoài luồng lỗi nội bộ. [ErrorPages](../../../src/main/java/vn/edu/ptit/courseproject/shared/web/ErrorPages.java) render 5 trang bằng ngữ cảnh riêng | 07.2 chỉ cho phép tài nguyên UI01 tối thiểu khi có thật. Kiểm cả GET hợp lệ và truy cập trái phép. Không đưa dữ liệu phiên hoặc phụ thuộc layout nghiệp vụ vào trang lỗi |
| Mới có năm HTML lỗi. Chưa có layout, fragment, menu hay controller nghiệp vụ. Một người có thể kiêm nhiệm, đổi lớp, mất quyền sau khi mở form | 07.3–05 thử bằng MVC và Thymeleaf thật. Sau đổi quyền kiểm HTML thô, model, flash, log, số đếm và số lần ghi. Menu không thay thế kiểm quyền máy chủ |
| [design-system](../../../design-system/MASTER.md) chỉ có MASTER.md. Chưa có preview hay README gốc. [.dockerignore](../../../.dockerignore) loại design-system | 07.6–07 so UI06, UI07, UI09 ở trình duyệt lẫn render thật. Bảng nhiều cột, tiêu đề dài và hộp thoại phải dùng được bằng bàn phím. Bản ứng dụng không phụ thuộc thư mục preview |

Đã đối chiếu sáu nguồn QLVT ghi tại MASTER §1, gồm main.ejs, sidebar.ejs, navbar.ejs, style.css, materials/index.ejs và auth/login.ejs. Giữ khung sáng, sidebar navy, thanh trắng, bố cục thẻ và bảng. Dùng mũ tốt nghiệp, tên “Đồ án môn học” và dữ liệu Việt của đề tài 33. Không sao chép EJS, đường dẫn, logic quyền hoặc phụ thuộc chạy của QLVT.

## 2. Trình tự thực hiện

Ký hiệu F = `src/main/frontend/css/`, R = `src/main/resources/`, V = `R/templates/`, J = `src/main/java/vn/edu/ptit/courseproject/`, T = `src/test/java/vn/edu/ptit/courseproject/`. Đường dẫn, tên test và đầu vào fragment dưới đây là đề xuất kỹ thuật. Khi triển khai dùng executing-plans, viết ca kiểm trước mỗi nhóm, xác nhận lỗi đúng nguyên nhân, thực hiện thay đổi rồi chạy lại đúng phạm vi. Với kiểm tra trực quan, lưu điều kiện, kết quả và bằng chứng trước khi chuyển nhóm.

### 07.1 · Một đầu vào Tailwind và bộ tài nguyên cục bộ

- [ ] Kiểm tra hai lệnh npm còn thiếu và tạo ca quét thử bằng hai utility hoàn chỉnh, một chỉ ở template, một chỉ ở JS. Tạo `F/app.css`, `tokens.css`, `base.css`, `layout.css`, `components.css`, `utilities.css`. Chỉ thêm `modules/{academic,registration,assessment}.css` khi có kiểu riêng thực tế. Làm theo [Rule frontend](../../rules/domains/frontend-architecture.md) và [hồ sơ Thymeleaf/Tailwind](../../rules/profiles/frontend-thymeleaf-tailwind.md).
- [ ] Thêm scripts dưới đây vào package.json. Giữ nguyên phiên bản. Dùng một nguồn CSS với `@import "tailwindcss" source(none)`, nhập các lớp CSS theo thứ tự trên rồi khai báo `@source` tương đối từ F cho `../../resources/templates` và `../../resources/static/js`. Bổ sung `../../../dev/resources/templates` khi có ví dụ 08. Giữ tên lớp đầy đủ trong template/JS, ánh xạ biến thể hữu hạn, tránh nối chuỗi màu. Xem [quy tắc phát hiện lớp của Tailwind](https://tailwindcss.com/docs/detecting-classes-in-source-files). Không quét target, docs, SQL, seed hoặc thư mục dự án khác.
- [ ] Dùng token tại MASTER §2 gồm đủ palette và sáu kiểu trạng thái. Đặt Inter 400/500/600/700 hỗ trợ tiếng Việt, dự phòng Segoe UI và sans-serif. Đặt WOFF2 tại `R/static/fonts/`, Font Awesome Free Solid tại `R/static/icons/`, logo SVG tại `R/static/images/brand/logo.svg`. Dùng tài nguyên phát hành chính thức, chốt tên tệp, phiên bản và kèm giấy phép [Inter](https://rsms.me/inter/) và [Font Awesome Free](https://fontawesome.com/license/free). Kiểm URL tương đối từ /css/app.css, không tải CDN khi mở trang. Nếu dùng thêm gói npm để lấy tài nguyên thì khóa chính xác và cập nhật cả lockfile.
- [ ] So tiêu đề 24/700, thẻ 16/600, hộp thoại 18/600, nội dung 14px, dữ liệu bảng 13,5px, nhãn 12px. Nền #F4F6F8, thẻ trắng cách 16px bo 12px, ô và nút cao 40px bo 8px, khoảng cách theo thang MASTER. Dùng #0088FF làm điểm nhấn và #005CBD cho nút nền đậm chữ trắng. Kiểm tiếng Việt có dấu, focus hiển thị và trạng thái đọc được không cần phân biệt màu.

```json
{
  "build:css": "tailwindcss -i ./src/main/frontend/css/app.css -o ./target/generated-resources/static/css/app.css --minify",
  "watch:css": "tailwindcss -i ./src/main/frontend/css/app.css -o ./target/generated-resources/static/css/app.css --watch"
}
```

### 07.2 · Maven, watch và giới hạn truy cập

- [ ] Thêm `T/integration/UiResourceTest.java` và kiểm tra đóng gói ở §4. Trước khi tích hợp, chỉ ra CSS thiếu hoặc bị chặn. Đăng ký `${project.basedir}/target/generated-resources` với Maven, ví dụ qua build-helper:add-resource ở generate-resources, chỉ lấy `static/css/app.css`, tắt lọc nội dung. Không định vị bằng `${project.build.directory}` vì dev/demo có thư mục khác. Giữ các resource và test resource hiện có. Thiếu CSS khi package phải báo rõ lệnh build, không làm hỏng các test Java độc lập. Không chạy clean giữa build CSS và package.
- [ ] Khi chạy Spring profile dev, cấu hình phục vụ đúng `/css/app.css` ưu tiên tệp đang được watch, tránh cache cũ và giữ classpath cho bản đóng gói. Có thể dùng resource handler tại `J/config/WebConfig.java` giới hạn đúng tên tệp và thư mục CSS. Không công khai target/ hoặc gốc dự án. Không đặt bản CSS sinh ra trong src/main/resources. Kiểm JVM đang chạy nhận thay đổi sau khi tải lại trang, không cần khởi động lại. Việc tự tải lại trình duyệt nằm ngoài yêu cầu.
- [ ] Tại `J/config/SecurityConfig.java` chỉ khai báo GET/HEAD cho danh sách đường dẫn chính xác mà auth thực sự dùng, gồm CSS, logo và các font cần thiết. Auth ưu tiên không cần JS. Giữ bộ lọc Spring Security, CSRF và nhánh ERROR theo [việc 06](../../testing/2026-12-29-nen-tang-v1.0-06.md). Không mở toàn bộ /static/**, /js/**, /error hay /login. Thử khách tải tài nguyên hợp lệ, POST trái phép, trang nghiệp vụ, kho tạm, tệp nộp, manifest và preview. Kiểm cả người đã xác thực không thể lấy tệp riêng qua static.
- [ ] Dùng MockMvc cho quyền và HTTP thật cho nội dung. Kiểm 200, Content-Type, nội dung CSS thực và font giải mã được. Phát hiện trường hợp nhận HTML lỗi thay cho CSS. Giữ 400/403/404/409/500 và 413 đúng trạng thái. Trang lỗi độc lập vẫn đọc được nếu CSS không tải.

### 07.3 · Hai layout Thymeleaf và bốn phạm vi điều hướng

- [ ] Viết `T/integration/LayoutRenderingTest.java`, dữ liệu thử tại `T/support/ui/`, template gọi mẫu tại `src/test/resources/templates/ui-test/`. Dùng Spring MVC, Thymeleaf, bộ lọc thật và TestSessions việc 06. Chỉ import controller thử từ test. Không mở route thử trong mã chạy chính, không nạp lại seed khi chỉ cần View Model minh họa.
- [ ] Tạo `V/layouts/auth.html` và `main.html`. Đề xuất điểm ghép `page(title, content)` và `page(title, shell, content)` với content là fragment trang gọi. Shell nhận người đang dùng, tên vai trò, lớp hiện hành, các lớp được chọn, nhóm menu đã lọc, mục hiện tại, breadcrumb và thao tác tài khoản hợp lệ. Không truyền Entity, quyền tự khai hoặc HTML thô. Mỗi trang có lang=vi, một h1, một vùng main, head và scripts chỉ nạp một lần.
- [ ] Auth có thẻ tối đa 448px, thông báo và vùng trường, nút chính toàn chiều rộng. Không có sidebar, đăng ký tự do hoặc khôi phục email. Main có sidebar #111827 rộng 240px, vùng logo #0B1320 và navbar trắng 56px, mục chọn nền xanh 15%, vạch 2px và aria-current. Nội dung cuộn riêng, rộng tối đa 1400px, đệm 24px. Navbar chỉ hiện bộ chọn ở trang theo lớp. Không tạo đường dẫn đăng xuất giả khi Academic chưa tích hợp.
- [ ] So đúng tên, thứ tự và nhóm menu MASTER §4 cho Giáo vụ, giảng viên phụ trách, GVHD và sinh viên. Có Tổng quan, không có nhóm rỗng. Kiêm nhiệm gộp mục trùng nhưng phân biệt lớp phụ trách với nhóm hướng dẫn. Trưởng nhóm chỉ nhận thêm thao tác theo ngữ cảnh. Đổi lớp phải thay đồng thời menu, bộ lọc, số liệu, đối tượng và lựa chọn cũ. Tên lớp dài không đẩy mất nút tài khoản.

### 07.4 · Thư viện 36 fragment và hợp đồng hiển thị

Mỗi tên là một tệp .html trong `V/fragments/<thư mục>/`. Các biến thể trong UI_COMPONENTS dùng chung khung. Đối chiếu 6 layout + 18 ui + 12 form với ARCHITECTURE_MAP. Đề xuất mỗi tệp có fragment `render(...)` nhận các đầu vào đã quy định trong UI_COMPONENTS, truyền vùng nội dung bằng fragment của bên gọi.

| Nhóm | Tệp theo thư mục | Ca kiểm trọng tâm |
| --- | --- | --- |
| Khung trang · 10 | layout/ head, scripts, sidebar, navbar, breadcrumb, footer. ui/ page-header, section-header, card, stat-card | Chỉ liên kết nơi có quyền, ẩn vùng tùy chọn rỗng, số 0 khác thiếu dữ liệu |
| Biểu mẫu · 11 | ui/ button. form/ input, textarea, select, checkbox, radio, date-time, file-upload, field-error, error-summary, form-actions | Input thường, mật khẩu, số. Nhãn gắn ID duy nhất, bắt buộc có chỉ dẫn, lỗi dẫn tới trường, radio và checkbox có tên nhóm, loại nút rõ ràng |
| Dữ liệu · 10 | ui/ tabs, toolbar, table, pagination, badge, action-dropdown, empty-state, detail-list. form/ search, filter | Cột và dòng thuộc trang gọi, tên hành động có ngữ cảnh, ẩn menu rỗng, lọc và phân trang trong phạm vi |
| Phản hồi · 5 | ui/ modal, confirm-dialog, toast, alert, loading | Đối tượng, hệ quả, hành động và hủy rõ ràng. Lỗi còn trên trang, thông báo thành công chỉ sau xác nhận từ máy chủ |

- [ ] Dựng và render từng nhóm theo bảng. Test đối chiếu tập tệp và HTML đã ghép để phát hiện fragment chưa được gọi. Ghi ví dụ sử dụng thực trong UI_COMPONENTS khi triển khai. Cột nghiệp vụ, trường đặc thù và cách tính điểm ở module sở hữu.
- [ ] Kiểm 11 nhãn hồ sơ theo §3.13, ba nhãn bảng điểm và sáu kiểu màu MASTER §2 bằng bảng kỳ vọng độc lập. GRADING ↔ Nháp, GRADED ↔ Đã chốt, COMPLETED ↔ Đã công bố. Tám trạng thái còn lại không có bảng. Hiện “Chưa có” chỉ khi được xem. Không thay dữ liệu thiếu quyền bằng số 0. Tách nhãn quá hạn, điều phối và khả năng nộp khỏi trạng thái hồ sơ.
- [ ] Dùng [PageRequest](../../../src/main/java/vn/edu/ptit/courseproject/shared/pagination/PageRequest.java) từ 0, số trang hiển thị từ 1. [PageResult.total](../../../src/main/java/vn/edu/ptit/courseproject/shared/pagination/PageResult.java) sau lọc quyền. Thử tổng 0, một trang, nhiều trang, biên đầu/cuối và trang không còn dữ liệu. Không hiện 1–0. Phân biệt chưa có bản ghi với không khớp bộ lọc. Đổi lọc về trang đầu, phân trang giữ lọc, chỉ cho sắp xếp trường được hỗ trợ.

### 07.5 · Tương tác, bàn phím và dữ liệu sau lỗi

- [ ] Tạo đúng tám tệp tại `R/static/js/shared/`. Dùng JavaScript thuần. `main.js` khởi tạo một lần theo thành phần có mặt. `sidebar.js` xử lý thu mở theo kích thước. `dropdown.js` xử lý menu tài khoản, thao tác dòng và đóng khi ra ngoài. `modal.js` quản lý mở, đóng, Tab, Shift+Tab, Escape và trả focus. `confirm.js` phân biệt hủy với xác nhận, giữ đúng nút gửi và phiên bản, không gửi hai lần. `toast.js` quản lý vùng thông báo. `form.js` xử lý lỗi, trạng thái bận, tệp và khôi phục nút sau lỗi. `table.js` hỗ trợ vùng cuộn và tab tại chỗ. Không dùng JS để quyết định quyền, điểm, hạn hay phiên bản hợp lệ.
- [ ] Dùng liên kết cho chuyển trang. Với tab tại chỗ, kiểm tương ứng tab/panel, trạng thái chọn và điều khiển bằng phím mũi tên. Nút chỉ có biểu tượng có tên truy cập, biểu tượng trang trí không đọc lặp. Khi đóng menu trượt hoặc hộp thoại trả focus về nơi mở, Escape không gửi form. Tab không thoát khỏi hộp thoại đang mở. Khôi phục điều khiển sau hủy, lỗi hoặc quay lại trang. Không ngăn trình duyệt gửi giá trị của nút hành động được chọn.
- [ ] Với form MVC dùng DTO cho phép sửa, liên kết nhãn, lỗi trường và lỗi tổng. Xử lý BindingResult sau kiểm tra lại quyền như [WebSecurityTest](../../../src/test/java/vn/edu/ptit/courseproject/integration/WebSecurityTest.java). Giữ CSRF trên thao tác ghi, kiểm phiên bản tại service. BM09 hiển thị PDF/ZIP tối đa 20 MiB, tên và dung lượng, hướng dẫn chọn lại sau lỗi theo [Rule tệp](../../rules/domains/file-storage.md). Không điền lại mật khẩu hoặc tệp. Hiển thị tiếng Việt và thời gian Asia/Ho_Chi_Minh. Dùng văn bản đã escape cho tên, mô tả, lý do và nhận xét.
- [ ] Kiểm một yêu cầu đúng ghi đúng một lần. Thử mở form, thu hồi quyền rồi gửi lại với CSRF hợp lệ, trường sai kiểu và phiên bản cũ cùng lúc. Kỳ vọng 403 và không ghi. Xác minh chuỗi đánh dấu thử vắng khỏi phản hồi thô, trường ẩn, URL, data-*, hộp thoại, JS, flash và log. Khi còn quyền, lỗi nhập giữ đúng trường được xem. Xung đột 409 yêu cầu đọc lại đúng đối tượng, không tự gửi lại. Thiếu hoặc sai CSRF không ghi. Đối chiếu [bảo mật](../../rules/domains/security-and-auth.md) và [giao dịch](../../contracts/CROSS_MODULE_TRANSACTIONS.md).

### 07.6 · Preview dùng chung CSS và mẫu kiểm thử

- [ ] Tạo `design-system/preview.html` và `design-system/assets/` dùng dữ liệu giả, không chứa mật khẩu, token hoặc tệp bài nộp thật. Đề xuất mở bằng `npm run preview:ui` qua máy chủ Node cục bộ chỉ nghe loopback, chỉ phục vụ danh sách tệp preview, CSS đã biên dịch và tài nguyên tĩnh cần thiết. Không phục vụ gốc repository, .env, target hoặc kho tệp. Không tạo endpoint Spring dùng để xem thử. Ghi cách build, mở, dừng và xử lý thiếu CSS trong README gốc, giữ phần này cho việc 10.
- [ ] Dùng cùng app.css, logo, font, icon và JS chung với ứng dụng. Chỉ dùng JS minh họa trong assets cho chuyển mẫu và đổi tình huống. Không mô phỏng xác thực thành công, không nhận thông tin thật hoặc gửi yêu cầu ghi. Không dùng lớp Tailwind chỉ có trong preview để định kiểu ứng dụng. Tạo template thử tương ứng cho các cấu trúc chính để so sánh DOM và hình thức với preview.
- [ ] Đối chiếu các ví dụ từ [CPM01](../../database/SEED_DATA.md) bằng mã lớp và nhóm, không gắn cứng ID cơ sở dữ liệu hoặc đọc seed trong layout. Ví dụ UI06 lấy L04, UI07 và UI09 chọn các nhóm phù hợp L05, lịch sử dùng L06. Ghi rõ tình huống thay thế nếu dữ liệu minh họa khác ảnh chụp tại T.

| Mẫu | Nội dung phải nhìn thấy và thao tác cần thử |
| --- | --- |
| Authentication · UI01 | Thẻ auth, lỗi chung, hết phiên, bắt buộc đổi mật khẩu. Không có đăng ký tự do hoặc khôi phục email. Chỉ minh họa BM01 |
| Dashboard · UI02 | Bộ chọn phạm vi, thống kê, cảnh báo và việc chờ thống nhất. Thử L02 đã hoạt động nhưng chưa mở thực tế |
| List · UI06 | Mẫu chính so QLVT. “Xét duyệt đăng ký”, học kỳ và năm học, ba thẻ Chờ xét duyệt / Yêu cầu sửa / Đã duyệt. Tab Hàng chờ và Lịch sử, tìm theo nhóm/đề tài, sắp xếp, phân trang. Cột Nhóm, Đề tài, Lần gửi, Thời điểm gửi, Trạng thái, Xem hồ sơ. Dòng chờ ghi “Đã gửi đăng ký” |
| Form · UI03 | Mã, tên, ngày đầu và cuối theo BM02.2. Có lỗi tại trường và tổng hợp, Lưu và Hủy. Không tạo CRUD thật |
| Detail · UI07 | Tổng quan, Bài nộp, Phản hồi, cột thành viên, GVHD, lịch theo quyền. So L05 nhóm 1 có hạn riêng, nhóm 3 có hai bản cuối kỳ, nhóm đã khóa chấm. Thử chưa có GVHD, chưa mở, quá hạn và xung đột |
| Review · UI06 và UI09 | Từ Xem hồ sơ tới BM06.2 đúng lần gửi, hạn, định mức, quyết định và lý do. Biến thể chấm BM11.2 có bài khóa, ma trận sinh viên × 3 tiêu chí, trọng số thực tế, tổng và lý do trả lại. Tách Lưu nháp, Chốt và Chốt lại. Công bố thuộc UI10 của Giáo vụ |

### 07.7 · Kiểm tra trình duyệt, hồi quy và bằng chứng

- [ ] Kiểm từng mẫu bằng trình duyệt ở ma trận bên dưới. Ghi viewport thực, ảnh giao diện, font đang dùng, kích thước tính toán, lỗi console và yêu cầu mạng. Thử trường hợp dữ liệu dài, không có bản ghi, lọc rỗng, lỗi và thiếu quyền. Lưu bằng chứng đã lọc, ưu tiên UI06, UI07 và UI09. Kiểm cả trang Thymeleaf qua môi trường thử cô lập và preview. Mở preview thành công không thay cho tải CSS từ Spring.
- [ ] Đi bằng bàn phím từ menu đến chọn lớp, tab, ô lọc, bảng, menu dòng, hộp thoại và xác nhận. Thử quay lại bằng Shift+Tab, Escape và đổi kích thước khi menu đang mở. Xác minh chỉ bảng cuộn ngang, không cuộn ngang toàn trang. Tên truy cập mỗi ô điểm gồm tên sinh viên và tiêu chí, giữ được liên hệ khi cuộn.
- [ ] Mở dev cùng watch, sửa tạm một lớp chỉ trong template và một lớp chỉ trong JS ở bản thử. Xác nhận CSS sinh mới, phản hồi trình duyệt chứa quy tắc và thay đổi nhìn thấy. Dừng watch, build một lần với cùng thay đổi và kiểm JAR. Hoàn nguyên đúng phần thử, build lại CSS sạch trước khi đóng gói chính thức. Không sửa nội dung người dùng để làm dấu thử.
- [ ] Đối chiếu ba bản theo §4. Cập nhật FRONTEND_GUIDE, UI_COMPONENTS và README với cách ghép trang, đầu vào dữ liệu, tài nguyên và sửa lỗi. Lập `docs/testing/<ngày>-nen-tang-v1.0-07.md` ghi máy Huy, phiên bản, điều kiện, kết quả từng lớp test, lỗi ban đầu và sau sửa, địa chỉ bằng chứng, kiểm tra chưa chạy và giới hạn. Theo [quy tắc bằng chứng](../../rules/domains/testing-and-quality.md) và [TESTING_GUIDE](../../testing/TESTING_GUIDE.md).

| Dải MASTER | Kích thước thử đề xuất | Kết quả mong đợi |
| --- | --- | --- |
| ≥1280 | 1440×900 và 1280px | Sidebar cố định, thanh trên và logo thẳng hàng, thẻ thống kê cùng hàng khi đủ chỗ. Thử thêm màn rộng để đo trần 1400px |
| 1024–1279 | 1279px, 1024×768 | Còn sidebar, đệm 16px, toolbar xuống hàng |
| 768–1023 | 1023px, 768×1024 | Menu thu mở, lọc tự xuống hàng, detail chuyển một cột khi cần |
| <768 | 767px, 414×896 | Menu trượt có nút đóng, form và thẻ một cột, nút chính dưới tiêu đề |
| Thử bổ sung | 390×844 | Báo riêng theo [NFR05](../../business/04-NON_FUNCTIONAL_REQUIREMENTS.md). 390px vẫn là đề xuất, không tự chốt thành điều kiện nghiệm thu |

## 3. Ma trận quyền và ca đối chiếu

Dùng [ma trận truy vết](../../business/08-TRACEABILITY_MATRIX.md), [ma trận AT](../../testing/ACCEPTANCE_MATRIX.md), [Academic](../../business/modules/academic.md), [Registration](../../business/modules/registration.md) và [Assessment](../../business/modules/assessment.md). Mỗi dòng dưới đây cần cả mẫu được xem và bị từ chối khi có hạn chế. Kiểm nội dung dựng ra, không chỉ kiểm tên fragment hoặc trạng thái HTTP.

| Phạm vi | Ca phải phân biệt | Truy vết |
| --- | --- | --- |
| UI01–03 · Nhi, Vinh phối hợp phân bổ | Đăng nhập lỗi, phiên hết hạn, đổi mật khẩu tạm. Chọn lớp chỉ trong quyền. Thẻ, tổng, cảnh báo và danh sách cùng bộ lọc. ACTIVE chưa đồng nghĩa đã mở | FR01–03, FR12–13, AT01, AT17–18 |
| UI04–06 · Vinh và Nhi | Thành viên thường khác Trưởng nhóm. Thay đại diện, nhóm đã khóa, lời mời hết hiệu lực, đề tài riêng. Quá hạn chưa xử lý vẫn có trong hàng chờ phù hợp. Phân biệt thiếu nguồn lực và thiếu cơ hội nộp | BR01–10, BM03–07, AT02–07, AT19–20 |
| UI07–08 · Huy và Nhi | Thành viên chính thức mới được nộp theo điều kiện. GVHD phản hồi đúng phiên bản và thời gian. Sinh viên chưa có nhóm vẫn xem tiêu chí theo lớp, không sửa. Tách hạn đúng hạn, đóng nhận và lịch sử | BR11–15, UC-070, AT07–09, AT13–14, AT21 |
| UI09–10 · Huy và Nhi | Chi tiết nháp chỉ GVHD hợp lệ. Giáo vụ được xem lần chốt, không thấy nháp sau trả. Sinh viên chỉ xem kết quả cá nhân sau công bố. CSV kết quả đã công bố chỉ hai vai trò giảng viên đúng phạm vi. Thử ma trận 6/9 cặp, ô thiếu, 10,01 và cặp cần rà soát. Hiển thị tổng máy chủ 8,20 hoặc 8,10 cho 8/9/7 với hai bộ trọng số. Ca làm tròn AT23 là 8,01 | BR14–18, BM11.2–11.5, AT10–13, AT15, AT23 |
| UI11, lớp CLOSED và người kiêm nhiệm | Lớp chưa mở vẫn chọn được khi xử lý ngoại lệ theo quyền. Phân biệt chưa tham gia và Không hoàn thành. Không gán điểm 0. GVHD cuối chỉ tra cứu lịch sử đúng hồ sơ, người đã bị thay mất quyền từ phân công cũ. Giữ quyền độc lập còn hiệu lực. Tài khoản khóa không truy cập | BR18–25, §3.14–3.15, AT13, AT17–19, AT21–22 |

## 4. Lệnh và tiêu chí chuyển việc

Lệnh dự kiến chạy từ thư mục chứa pom.xml, chọn nhóm nhỏ nhất theo thay đổi. Kiểm môi trường npm trước, dùng npm ci trên bản dựng sạch khi cần cài lại từ khóa. Hai terminal dev và watch chỉ chạy trong môi trường đã xác minh, tắt DEMO_SEED và dùng CSDL thử riêng. Không dùng cpm-dev để thử thay đổi dữ liệu.

```powershell
npm run build:css
.\mvnw.cmd -B -ntp "-Dtest=LayoutRenderingTest,UiResourceTest" test
.\mvnw.cmd -B -ntp "-Dtest=WebSecurityTest,MultipartUploadTest,ContractSurfaceTest,DatabaseStartupTest" test
npm run preview:ui

# Hai terminal riêng
.\mvnw.cmd -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"
npm run watch:css
```

Sau phép thử watch, dừng tiến trình do lượt thử tạo. Dùng bản dựng sạch, chạy build:css trước package. Không bỏ kiểm tra M3 đã quy định cho việc 10.

```powershell
npm run build:css
.\mvnw.cmd -B -ntp -Pdev "-Dtest=LayoutRenderingTest,UiResourceTest,SeedModeTest,ContractSurfaceTest" package
.\mvnw.cmd -B -ntp "-Dtest=LayoutRenderingTest,UiResourceTest,SeedModeTest,ContractSurfaceTest" package
.\mvnw.cmd -B -ntp -Pdemo "-Dtest=LayoutRenderingTest,UiResourceTest,SeedModeTest,ContractSurfaceTest" package
```

- Kiểm Surefire tại đúng thư mục của từng build. Khi thay đổi nguồn hoặc tài nguyên seed, thêm SeedDataTest và nhóm chịu ảnh hưởng. So `jar tf` và SHA-256 của entry `BOOT-INF/classes/static/css/app.css` với đầu ra CLI. Mỗi JAR có đúng một app.css, hai layout, 36 fragment, tám JS chung, font, biểu tượng và logo. Không chứa preview, dữ liệu test hoặc .env. Bản mặc định không chứa seed/stub. Dev và demo giữ đúng 13 SQL, 26 tệp, manifest và dấu chế độ như 05. Demo không có stub.
- Khởi động lần lượt từng JAR trong môi trường cô lập với seed tắt, kiểm HTTP và trình duyệt tải CSS, logo, font thật. Khi chưa có login, dùng đường dẫn tài nguyên UI01 đã cho phép và template qua server thử. Giữ /login bị chặn đến khi tích hợp đúng việc. Kiểm JS riêng bằng phiên thử. Ghi rõ phép kiểm tài nguyên nào chưa thể làm bằng tài khoản thật.
- Chuyển sang 08 khi đủ bằng chứng cho năm đầu việc v1.0, hai layout và bốn nhóm thành phần dùng được, sáu mẫu khớp MASTER, kiểm quyền và lỗi không rò dữ liệu, bàn phím và kích thước đã đối chiếu, CSS hoạt động cả watch lẫn JAR. Không kết luận đạt toàn bộ AT, M2 hay M3 từ kết quả 07.
