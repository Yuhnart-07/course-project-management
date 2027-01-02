# Giao diện theo tác nhân và thao tác

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

[Trang chủ](../../README.md) · [Bắt đầu](GETTING_STARTED.md) · [Xử lý sự cố](TROUBLESHOOTING.md) · [Base UI 1.3](../../design-system/MASTER.md) · [Thư viện thành phần](UI_COMPONENTS.md) · [Quy tắc giao diện](../rules/domains/frontend-architecture.md)

**Căn cứ** · RULE_ver12 §15 · Phân công 5.0

Khi dựng trang, đối chiếu [quyền sở hữu UI01–UI11](../../REQUIREMENTS.md#quyền-sở-hữu-trang-giao-diện), [biểu mẫu và trường nhập](../business/03-FUNCTIONAL_REQUIREMENTS.md), [quyền trên dữ liệu](../business/01-ACTORS_AND_PERMISSIONS.md) và [kiến trúc giao diện](../rules/domains/frontend-architecture.md).

## 15. Thiết kế giao diện

Các màn hình dùng tiếng Việt, hiển thị trạng thái bằng chữ, có trạng thái danh sách rỗng, lỗi phạm vi và lỗi dữ liệu thay đổi. Khi ghi thất bại, giữ dữ liệu người dùng đã nhập phù hợp với quyền. Màn hình ghi yêu cầu đối chiếu lại trạng thái ở máy chủ, kể cả khi nút đã bị ẩn. Khi thiếu quyền xem dữ liệu thì giao diện không hiển thị nội dung của đối tượng đó.

| Mã | Quyền và thông tin hiển thị | Thao tác và trạng thái cần thiết | Truy vết |
| --- | --- | --- | --- |
| UI01 | Người dùng nhập tài khoản/mật khẩu, xem thông tin của mình sau xác thực. | Đăng nhập, đổi mật khẩu tạm hoặc đổi mật khẩu theo yêu cầu, đăng xuất. Lỗi đăng nhập chung và thông báo hết phiên. | FR01, BM01 |
| UI02 | Bảng điều khiển theo lớp, theo nhóm hoặc theo phân công. | Lọc tiến độ, cảnh báo lẻ nhóm, quá hạn, năng lực, ngoại lệ và các việc chờ xử lý. Sinh viên chỉ xem thông tin liên quan tới mình và nhóm. | FR12, BM12 |
| UI03 | Phòng Giáo vụ quản lý tài khoản, danh mục và danh sách lớp. Giảng viên phụ trách xem và cấu hình phần lớp thuộc quyền. | Cấp lại mật khẩu tạm, chỉ định/thay phụ trách, cấu hình lớp, xác nhận đưa vào hoạt động, xem kết quả kiểm tra mở đăng ký. Nêu lý do chặn đổi danh sách và phân biệt lịch dự kiến với mở thực tế. | FR02, FR03, FR13, BM02.1–BM02.6, BM03.4, BM06.1 |
| UI04 | Sinh viên xem nhóm, lời mời và tình trạng thành viên. Phòng Giáo vụ truy cập thay đại diện đặc biệt trong phạm vi quản lý. | Tạo nhóm, chấp nhận/từ chối, rời, mời/hủy, chuyển đại diện, loại hoặc giải tán khi được phép. Hiển thị khóa và lý do thao tác bị chặn. Trong UC-010, hiển thị người ở lại hoặc giải tán nếu không còn ai theo mục 3.6. | FR02, FR03, BM02.5, BM03.1–BM03.3 |
| UI05 | Danh mục theo lớp, đề tài tự đề xuất đúng nhóm, bản sao và phản hồi đăng ký. | Trưởng nhóm lưu nháp, gửi, gửi lại trong hạn. Giảng viên phụ trách quản lý đề tài. Hiển thị hết chỗ, hạn hiệu lực, lịch sử và cảnh báo lẻ nhóm. | FR04–FR05, BM04–BM05 |
| UI06 | Hàng chờ xét duyệt, lịch sử, hạn, lần gửi hiện hành và định mức. Phòng Giáo vụ xem phần điều phối nguồn lực. | Duyệt, yêu cầu sửa, từ chối, gia hạn riêng, phân công/thay, xem lý do và ngoại lệ. Dẫn tới xử lý cuối đợt khi đủ căn cứ. Hiển thị riêng tình trạng điều phối và cơ hội nộp. | FR06–FR07, FR15, BM06.2–BM06.3, BM07, BM13.1 |
| UI07 | Hồ sơ đồ án, phân công, lịch hiệu lực, phiên bản, phản hồi và khóa chấm theo quyền. | Thành viên nộp, xem/tải; GVHD xem/tải và phản hồi. Hiển thị chưa có GVHD, chưa mở, hết hạn, xung đột phiên bản và trạng thái chấm. | FR08–FR10, FR12, BM08–BM10, BM12 |
| UI08 | Giảng viên phụ trách thấy cấu hình theo lớp mình phụ trách. Sinh viên thuộc lớp xem ba tiêu chí và trọng số đã cấu hình trước khi đăng ký, kể cả khi chưa có nhóm. | Theo quyền, tạo/cập nhật mốc hợp lệ, gia hạn, mở rộng thời gian nhận trễ và cấu hình tiêu chí trước khi khóa. Sinh viên tra cứu bộ tiêu chí ở chế độ chỉ đọc, hiển thị trọng số và tình trạng khóa. Đối chiếu hạn đúng hạn và đóng nhận của nhóm sau phân công muộn. | FR08, FR11, BM08, BM11.1 |
| UI09 | GVHD có quyền xem bài khóa, bảng điểm Nháp hoặc Đã chốt và lý do trả lại. | Bắt đầu chấm, nhập điểm, rà soát khi tiếp nhận giữa giai đoạn chấm, chốt hoặc chốt lại. Thông báo thiếu cặp, điểm không hợp lệ hoặc quyền đã đổi. | FR11, BM11.2 |
| UI10 | Phòng Giáo vụ xem lần chốt hợp lệ, lịch sử trả/công bố. GVHD và Giảng viên phụ trách tra cứu kết quả đúng phạm vi. Sinh viên xem kết quả cá nhân sau công bố. | Phòng Giáo vụ kiểm tra, trả lại kèm lý do hoặc công bố toàn bảng có xác nhận. Xuất CSV cho đối tượng có quyền. | FR11–FR12, BM11.3–BM11.5, BM12 |
| UI11 | Ngoại lệ, lịch trước/sau, hồ sơ bị tác động, đối chiếu Sinh viên và lớp. | Giảng viên phụ trách xác nhận hồ sơ Không hoàn thành hoặc Sinh viên chưa tham gia. Phòng Giáo vụ điều chỉnh kế hoạch hoặc xác nhận kết thúc sau đối chiếu. Cho chọn lớp chưa mở dù chưa có hồ sơ. Chỉ rõ căn cứ chặn theo mục 3.13 và 3.15. | FR14–FR15, BM06.4, BM08, BM13.1–BM13.3 |

## Áp dụng Base UI 1.3 theo phân công 5.0

Ghép mẫu trang dưới đây với điều kiện và mã BM ở bảng trên. Tra [ma trận truy vết](../business/08-TRACEABILITY_MATRIX.md) từ FR tới UC, BR và [ca nghiệm thu](../testing/ACCEPTANCE_MATRIX.md). Khi một trang có nhiều nguồn dữ liệu, chủ trang ghép kết quả theo quyền hiện tại.

| Mã | Mẫu | Chủ trang và điểm cần kiểm tra khi dựng giao diện |
| --- | --- | --- |
| UI01 | Authentication | Nhi tích hợp mẫu của Huy. Phân biệt lỗi đăng nhập chung, hết phiên và yêu cầu đổi mật khẩu tạm. Không khôi phục trường mật khẩu sau lỗi. |
| UI02 | Dashboard | Nhi ghép số liệu nhóm, hồ sơ và phân công của Vinh với nộp bài, chấm điểm của Huy. Bộ lọc áp dụng nhất quán cho thẻ, cảnh báo và danh sách. |
| UI03 | List, Form, Detail | Nhi quản lý tài khoản và lớp. Vinh phụ trách phân bổ sinh viên. Tách lịch dự kiến, xác nhận hoạt động và kết quả kiểm tra mở thực tế. |
| UI04 | Detail, Form | Vinh đặt lời mời và thành viên theo nhóm. Nêu hệ quả trước thao tác chuyển đại diện, rời hoặc giải tán. Đối chiếu khóa từ lần gửi đầu và trường hợp thay đại diện đặc biệt. |
| UI05 | List, Form, Detail | Nhi làm tra cứu và lịch sử. Vinh làm đề tài, đề xuất và đăng ký. Khi chuyển từ tra cứu sang gửi, kiểm tra lại quyền Trưởng nhóm, chỗ, hạn và lần gửi. |
| UI06 | List, Review | Vinh làm hàng chờ, xét duyệt và phân công. Nhi làm điều phối. Đặt lần gửi cạnh quyết định. Với phân công muộn, hiển thị riêng căn cứ về cơ hội nộp và tình trạng điều phối. |
| UI07 | Detail, Form | Huy hiển thị mốc, lịch hiệu lực, lịch sử phiên bản, phản hồi và bản khóa. Thành viên chính thức được nộp theo điều kiện BM09. Xử lý gửi lặp và xung đột phiên bản riêng. |
| UI08 | List, Form, Detail | Huy làm lịch và tình trạng nộp. Nhi làm tiêu chí và trọng số. Cho sinh viên chưa có nhóm tra cứu ba tiêu chí ở chế độ chỉ đọc. Tách hạn đúng hạn với đóng nhận. |
| UI09 | Review | Huy đặt bài khóa trên bảng điểm. Chỉ rõ ô thiếu hoặc sai và các cặp cần rà soát khi đổi GVHD. Hiện lý do trả lại khi chốt lại. |
| UI10 | Review, List, Detail | Huy làm kiểm tra, trả lại và công bố. Phòng Giáo vụ xem lần chốt hợp lệ, xác nhận công bố toàn bảng của đồ án. Nhi làm tra cứu và xuất. Chỉ hai vai trò giảng viên xuất CSV kết quả đã công bố trong phạm vi. Sinh viên chỉ xem điểm của mình sau công bố. |
| UI11 | List, Review | Nhi làm kế hoạch và kết thúc lớp. Vinh làm hai xác nhận Không hoàn thành và Sinh viên chưa tham gia. Tách hai đối tượng, hiển thị căn cứ và lý do. Không quy đổi Không hoàn thành thành điểm 0. |

## Kiểm tra khi triển khai

- Đối chiếu [Academic](../business/modules/academic.md), [Registration](../business/modules/registration.md) và [Assessment](../business/modules/assessment.md) với biểu mẫu, ngoại lệ và các ca trong ma trận AT. Các kiểm tra giao diện dưới đây bổ sung cho ca nghiệp vụ.
- Kiểm tra danh sách có dữ liệu, chưa có dữ liệu, bộ lọc không khớp, trang đầu/cuối, tên dài và dữ liệu ngoài phạm vi. Kiểm tra cả số đếm và HTML trả về sau khi đổi lớp hoặc mất quyền.
- Thử một người vừa phụ trách lớp vừa hướng dẫn, thay Trưởng nhóm, thay GVHD và quyền lịch sử theo mục 3.14. Đối chiếu [quyền hiện hành](../business/01-ACTORS_AND_PERMISSIONS.md) trước khi hiển thị.
- Với bản ghi đã cũ, nêu lý do, cho tải lại và tránh tự gửi lại. Khi ghi thất bại, giữ các trường được phép. Nếu mất quyền xem, ưu tiên loại bỏ dữ liệu đã mất quyền kể cả trong hộp thoại.
- Dùng bàn phím từ menu đến trường, tab, bảng, hộp thoại và nút xác nhận. Kiểm tra thứ tự focus, viền focus, nhãn tiếng Việt, thông báo lỗi và khả năng đọc khi không phân biệt màu. Kiểm tra bố cục theo [MASTER](../../design-system/MASTER.md) và kích thước đã xác nhận trong [NFR05](../business/04-NON_FUNCTIONAL_REQUIREMENTS.md).

## Ghép trang với Base UI 1.3

Từ thư mục dự án chạy `npm ci` lần đầu rồi `npm run build:css`. CLI 4.3.5 quét template chính, JavaScript chính và template dev. Dùng tên lớp đầy đủ trong các tệp này. CSS trong target được Maven đưa vào static/css/app.css kể cả khi dùng -Pdev hoặc -Pdemo. [app.css](../../src/main/frontend/css/app.css)

Khi đã cấu hình PostgreSQL thử riêng và DEMO_SEED=false, chạy `npm run watch:css` và `.\mvnw.cmd -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"` tại hai terminal. Profile Spring dev ưu tiên đúng tệp CSS được watch, sau đó tìm trong classpath. Nếu trình duyệt không nhận thay đổi, kiểm tra profile, thư mục chạy, trạng thái CLI, kiểu text/css và tên lớp. Khách chỉ tải được CSS, logo, ba tập Inter và Font Awesome bằng GET hoặc HEAD. Đừng mở quyền cả thư mục để sửa lỗi 403.

Mỗi yêu cầu dựng một PageShell mới từ người dùng, lớp và liên kết máy chủ cho phép. Dùng đường dẫn nội bộ và tên hiển thị đã lọc. Nhóm đầu có title null cho Tổng quan. Giữ thứ tự MASTER §4, dùng cùng URL cho mục trùng và URL riêng khi phạm vi khác nhau. classes chứa các URL chọn lớp với bộ lọc mới, selected là URL tương ứng. Dùng danh sách rỗng cho trang không có bộ chọn. Đổi lớp phải tải lại cả mô hình. Không giữ trường ẩn, điều kiện cũ hay số đếm từ lớp trước. account chỉ chứa liên kết GET. Đăng xuất phải tích hợp đúng cơ chế ghi của Academic sau này.

Dữ liệu gửi lại dùng DTO giới hạn trường. Kiểm tra lại quyền trước khi trả lỗi nhập. Hiển thị giờ theo Asia/Ho_Chi_Minh. Khi xung đột, hướng dẫn tải lại đúng đối tượng, không tự gửi lại. Xem [ca thử MVC](../../src/test/java/vn/edu/ptit/courseproject/integration/UiFormTest.java).

Inter từ @fontsource-variable/inter 6.0.1 và Solid từ @fortawesome/fontawesome-free 7.3.1. Các tệp WOFF2 và giấy phép nằm trong static/fonts và static/icons. Logo của dự án nằm trong static/images/brand. Xem [cách chạy mẫu và kiểm tra](../../README.md).

## Mẫu BM01 và BM02.2

BM01 dùng model loginState với normal, failed, expired và temporary. Truyền submitPath nội bộ đã xác định ở máy chủ để ghép form POST có CSRF. Mẫu thông thường nhận username và password. Đổi mật khẩu nhận currentPassword, newPassword và confirmPassword. Dùng failed cho cả thông tin sai lẫn tài khoản khóa. Hiển thị expired khi chính sách phiên xác nhận hết hạn. Mẫu bỏ form nếu thiếu điểm nhận. Academic tích hợp kiểm tài khoản, BCrypt, mật khẩu tạm và phiên. [Mẫu đăng nhập](../../src/main/resources/templates/academic/authentication/login.html)

BM02.2 đặt hai template dưới src/dev/resources/templates/examples/semester. Mẫu nhận PageShell, danh sách hoặc Form DTO, thông báo theo ID trường và URL máy chủ cấp. Mở mẫu qua SemesterExampleTest và ảnh trình duyệt. Tên lớp, vị trí và lệnh thử ở [README](../../README.md).

### Nội dung cho người dùng

Áp dụng [phương án giao diện đã duyệt](../../plan/2027-01-01-ke-hoach-dong-bo-giao-dien-ptit.md). Dùng tên sản phẩm, không gắn logo trường hay số đề tài phát triển. Viết rõ vai trò, thời hạn và hiệu quả của từng thao tác. Mã quy tắc, mã ca sử dụng và tên biến chỉ dùng trong tài liệu kỹ thuật. Hiển thị số lần gửi hoặc lần chốt bằng số thứ tự nghiệp vụ. Giữ khóa yêu cầu trong biểu mẫu. Nếu nguồn dữ liệu chỉ có khóa nội bộ, dùng thời điểm công bố để tra cứu và giữ nguyên hợp đồng xuất dữ liệu.

Chỉ đặt một bộ chọn lớp cho mỗi ngữ cảnh. Khi đổi lớp, máy chủ tải lại dữ liệu và quyền. Dùng PageShell.officeGroups sau khi xác minh vai trò Giáo vụ. Giữ liên kết chỉ dành cho lớp ở nhóm riêng. Không suy ra quyền từ nhãn vai trò.
