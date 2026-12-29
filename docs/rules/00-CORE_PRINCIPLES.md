# Quy tắc nền tảng và chỉ mục kỹ thuật

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §1, 7.1, 8.2, 20 · Phương án 1.1

## Chọn căn cứ theo phạm vi

1. Dùng [chỉ mục nghiệp vụ](../business/00-OVERVIEW.md) để tìm quy định theo mục của Rule. Mục 3 là căn cứ cho điều kiện, hành vi, quyền và ngoại lệ. Kiểm tra các trường hợp áp dụng, miễn trừ và dữ liệu lịch sử trước khi suy ra kết quả từ một dòng UC.

2. Tra [phân công](../../REQUIREMENTS.md) để xác định chủ chức năng, quyền ghi, trang UI và người nghiệm thu. Dùng [kiến trúc](../architecture/PROJECT_ARCHITECTURE.md), [bản đồ](../architecture/ARCHITECTURE_MAP.md), [ranh giới](../architecture/MODULE_BOUNDARIES.md) và [hồ sơ công nghệ](../../TECHNOLOGY_PROFILE.md) cho quyết định triển khai.

3. Các tệp lĩnh vực bên dưới hướng dẫn áp dụng quy định gốc. Số mục và mã trong đặc tả cho phép truy về nguồn. Khi gặp khác biệt, xác minh phiên bản và quyết định đã duyệt. Nếu còn mâu thuẫn nghiệp vụ, dừng phần liên quan và xin phân xử.

## Quy tắc theo lĩnh vực

| Tài liệu | Thời điểm cần đọc |
| --- | --- |
| [Phân tầng backend](domains/backend-architecture.md) | Xử lý yêu cầu, logic nghiệp vụ hoặc lưu trữ |
| [Giao diện dùng chung và trang nghiệp vụ](domains/frontend-architecture.md) | Trang Thymeleaf, biểu mẫu, dữ liệu hiển thị |
| [Thiết kế dữ liệu và quản lý lược đồ](domains/database-design.md) | Thay lược đồ, khóa hoặc migration |
| [Xác thực và phân quyền theo đối tượng](domains/security-and-auth.md) | Tài khoản, xác thực, đọc, ghi, tải tệp và xuất dữ liệu |
| [Hợp đồng giữa ba module](domains/module-integration.md) | Sử dụng hoặc thay đổi hợp đồng và dữ liệu liên module |
| [Giao dịch và thao tác đồng thời](domains/transaction-and-concurrency.md) | Thay đổi trạng thái, thời hạn, lịch sử hoặc thao tác có cạnh tranh |
| [Kho tệp và phiên bản nộp](domains/file-storage.md) | Nộp, tải, khóa phiên bản và khôi phục kho tệp |
| [Phạm vi kiểm thử và bằng chứng](domains/testing-and-quality.md) | Đối chiếu yêu cầu, test và nghiệm thu |
| [Môi trường phát triển, demo và bàn giao](domains/devops-deployment.md) | Đóng gói, cấu hình, seed hoặc bàn giao |

## Hướng dẫn theo công nghệ

- [Java, Spring Boot và Spring MVC](profiles/backend-java-spring.md)
- [Thymeleaf, Tailwind CSS và JavaScript](profiles/frontend-thymeleaf-tailwind.md)
- [PostgreSQL, Flyway và Hibernate](profiles/database-postgresql.md)
- [Docker Compose cho phát triển và demo](profiles/devops-docker.md)

## Ràng buộc kiến trúc kế thừa từ §8.2

| Nội dung | Thiết kế và căn cứ |
| --- | --- |
| Phân tầng | Trình duyệt → lớp tiếp nhận và kiểm tra dữ liệu đầu vào → dịch vụ nghiệp vụ → lớp truy cập dữ liệu → PostgreSQL. Dịch vụ áp dụng quyền theo đối tượng, kiểm tra điều kiện và quản lý giao dịch. Mô hình nhập liệu tách khỏi thực thể lưu trữ. |
| Kho tệp | Lưu tệp ngoài thư mục công khai, định danh bằng khóa lưu trữ do máy chủ sinh. CSDL lưu siêu dữ liệu, liên kết phiên bản và căn cứ chấm. Mọi lượt tải kiểm tra phạm vi quyền. |
| Xác thực | Áp dụng mục 3.2–3.3, gồm BCrypt, đổi mật khẩu tạm và hết phiên sau thời gian không hoạt động. Chi tiết tích hợp xác thực phụ thuộc thiết kế giao diện được xác nhận. |

Các lựa chọn ở §8.2 của Rule được cập nhật bằng quyết định công nghệ 1.1. Dùng Spring Boot, Spring MVC và Thymeleaf cùng Tailwind CSS. Dùng PostgreSQL cho cả phát triển và kiểm thử tích hợp. Ghi phiên bản thực tế khi có bản build.

## Quản lý thay đổi và truy vết

- **Đồng bộ nghiệp vụ, thiết kế và sản phẩm.** Báo cáo phản ánh các quyết định đã xác nhận trong Rule. Đối chiếu thiết kế, dữ liệu và ca kiểm thử theo từng vòng đời lớp, nhóm, hồ sơ đồ án, bảng điểm và phân công. Trong quá trình cập nhật, ghi rõ chênh lệch giữa đặc tả mới và hiện trạng sản phẩm.
- **Bao phủ tính năng và giao diện.** Đối chiếu công việc với yêu cầu chức năng, màn hình thiết kế và phần thực thi tương ứng. Các dải mã hiện có dùng làm điểm đối chiếu. Ghi tình trạng từng công việc dựa trên sản phẩm thực tế và bằng chứng kiểm thử.
- **Thống nhất khi kiểm thử và thuyết trình.** Đối chiếu kịch bản nghiệm thu tại mục 18, demo và nội dung bảo vệ với yêu cầu đã xác nhận. Phân biệt phần thiết kế dự kiến, chức năng đã triển khai và kết quả đã kiểm chứng. Chỉ ghi nhận kết quả chạy, kiểm thử hoặc đo hiệu năng khi có bằng chứng thực tế.

- **Bao phủ đầy đủ và nhất quán.** Mỗi công việc ở Chương II phải truy vết được tới FR, Use Case và các phần phân tích, thiết kế, giao diện, thực thi và kiểm thử có liên quan. Giữ nhất quán tên công việc, tác nhân, điều kiện, dữ liệu và kết quả đầu ra. Một công việc có thể được thể hiện trên nhiều thành phần thiết kế. Một thành phần có thể phục vụ nhiều công việc. Phân rã Use Case theo mục 6.3.

- **Truy vết công việc và quyền thực hiện.** Đối chiếu quyết định nghiệp vụ với BR, FR, bảng chức năng, Use Case, UML, CSDL, giao diện, thiết kế xử lý và ca kiểm thử liên quan. Với NFR, đối chiếu thiết kế và bằng chứng tương ứng. Khi chuyển quyền, rà cả tác nhân tiếp nhận lẫn tác nhân từng có quyền. Giữ mã hiện có khi chức năng hoặc quy tắc giữ ý nghĩa. Số BR, FR, Use Case, màn hình và dòng công việc căn cứ vào đặc tả chi tiết. Xem mục 9 cho danh mục BR và mục 17 cho ma trận truy vết.

- Dùng tên rõ phiên bản cho Rule và báo cáo. Lưu các bản trước để đối chiếu quyết định, góp ý và nội dung thay đổi.
- Trước khi ghép bài, mỗi thành viên đối chiếu phần phụ trách với quyết định đã duyệt và các tài liệu liên quan. Xác minh mọi điều chỉnh quyền hoặc trạng thái ở cả nơi mô tả, nơi thể hiện trên sơ đồ và các ca kiểm thử áp dụng.

Khi cập nhật bản trích, kiểm tra từng mã và nhánh liên quan trong [ma trận truy vết](../business/08-TRACEABILITY_MATRIX.md), [ma trận nghiệm thu](../testing/ACCEPTANCE_MATRIX.md), các tệp UC và các ca của từng người. Giữ lịch sử quyết định và số thứ tự tình huống. Phần đặc tả, diễn giải kỹ thuật và bằng chứng thực thi cần được nhận diện rõ.
