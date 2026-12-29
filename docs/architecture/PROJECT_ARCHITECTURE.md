# Kiến trúc hệ thống quản lý đồ án môn học

**Đề tài 33 · Phương án 1.1 đã duyệt · 28/12/2026**

Tài liệu này mô tả thiết kế để ba thành viên cùng phát triển một ứng dụng. Xem [bản đồ kiến trúc và cây thư mục](ARCHITECTURE_MAP.md) để đặt mã nguồn, [ranh giới module](MODULE_BOUNDARIES.md) để phối hợp và [hồ sơ công nghệ](../../TECHNOLOGY_PROFILE.md) để tra phiên bản.

## 1. Phạm vi quyết định

Phương án 1.1 kế thừa phân công [5.0](../../REQUIREMENTS.md). Hai quyết định bổ sung là tách tài liệu nghiệp vụ và kỹ thuật theo nhiệm vụ, đồng thời hỗ trợ cả chế độ phát triển cục bộ và Full Docker. Việc duyệt kiến trúc thuộc bước 2. Kế hoạch triển khai sẽ được trình duyệt riêng theo quy trình của dự án.

Nguồn nghiệp vụ trong workspace là [RULE_ver12.md](../../../RULE_ver12.md), SHA-256 `4FE92B3809664CBB75FF8016F07F4428E0B4C450AECF3F4BDC0A7816933D8AA2`. Mục 3 quy định nghiệp vụ, mục 8–18 cung cấp thiết kế và căn cứ nghiệm thu. Các tài liệu trong repository cần đủ cho thành viên chỉ có bản sao dự án khi bàn giao.

## 2. Một ứng dụng, ba module

Một Maven project đóng gói một JAR Spring Boot. Ba module `assessment`, `registration` và `academic` chạy cùng tiến trình, sử dụng cùng PostgreSQL trên mỗi môi trường. Java interface và DTO công khai là điểm tích hợp nội bộ. Mỗi người phát triển giao diện, xử lý, lưu trữ và kiểm thử của module mình.

| Tầng trong từng nhóm chức năng | Trách nhiệm |
| --- | --- |
| `presentation` | Controller nhận Form DTO, kiểm tra dữ liệu đầu vào, chuyển kết quả thành View Model và chọn mẫu Thymeleaf. |
| `application` | Service điều phối ca sử dụng, xác minh quyền theo đối tượng, quản lý giao dịch và gọi hợp đồng cần thiết. |
| `domain` | Thực thể, điều kiện nghiệp vụ, chuyển trạng thái và quy tắc tính toán. |
| `infrastructure` | Repository JPA, truy vấn PostgreSQL và bộ điều hợp kho tệp. |

Tổ chức theo module, tiếp đến nhóm chức năng, cuối cùng là tầng. Với CRUD đơn giản, dùng trực tiếp Spring Data Repository trong phạm vi chức năng. Khi cần tách chính sách hoặc có nhiều cách lưu trữ, đặt interface ở phía sử dụng và triển khai trong infrastructure. Chỉ tạo lớp và package có trách nhiệm thực tế.

## 3. Giao diện và quyền truy cập

Spring MVC trả HTML qua Thymeleaf. Huy phụ trách layout chính, layout xác thực, điều hướng và fragment dùng chung. Vinh và Nhi ghép nội dung trang vào layout, dùng lại biểu mẫu, phân trang, thông báo và hộp thoại. Bảng quyền sở hữu UI01–UI11 trong [phân công](../../REQUIREMENTS.md#quyền-sở-hữu-trang-giao-diện) quyết định nơi đặt trang, kể cả khi trang lấy dữ liệu từ nhiều module.

Tailwind CLI quét template và JavaScript, biên dịch CSS vào tài nguyên tĩnh của kết quả build. Cả chế độ watch và build đóng gói dùng chung đầu vào. Git quản lý mã CSS nguồn và tệp khóa npm. Trạng thái phải đọc được bằng chữ, nhãn và thao tác bàn phím tuân theo NFR05.

Spring Security quản lý phiên và CSRF. Academic thực hiện nghiệp vụ tài khoản theo mục 3.2–3.3 và NFR01, gồm BCrypt, đổi mật khẩu tạm và hết phiên sau 30 phút không hoạt động. Menu phản ánh quyền hiện tại. Service xác minh lại người dùng, phạm vi lớp, hồ sơ và phân công khi đọc, ghi, tải tệp hoặc xuất dữ liệu. Biểu mẫu chỉ nhận trường được phép sửa. Log vận hành loại bỏ mật khẩu, token và dữ liệu nhạy cảm.

## 4. Dữ liệu và nhất quán

- Flyway quản lý một chuỗi migration có phiên bản duy nhất cho 33 bảng. Huy điều phối thứ tự phụ thuộc và khóa ngoại. Mỗi người viết thay đổi thuộc bảng mình quản lý. Thay đổi tiếp theo dùng migration mới sau khi phiên bản cũ đã áp dụng và chia sẻ. Hibernate dùng `ddl-auto=validate`.
- Mỗi thành viên có database cục bộ riêng, cùng lược đồ và bộ dữ liệu phát triển. Dữ liệu mẫu theo vai trò và trạng thái được nạp theo thứ tự phụ thuộc, có thể nạp lại mà không tạo bản ghi trùng. Chỉ bật seed khi chọn môi trường phát triển hoặc demo.
- Service chủ trì mở giao dịch. Các thao tác CSDL phải cùng thành công theo Rule dùng chung giao dịch, kể cả ghi lịch sử. Khóa theo thứ tự thống nhất giữa các thao tác giao nhau. Sau khi khóa, đọc lại quyền, hạn, trạng thái, phiên bản hoặc lần chốt trước khi ghi. Xem [các luồng phối hợp](MODULE_BOUNDARIES.md#3-giao-dịch-liên-module).
- Assessment lưu PDF hoặc ZIP tối đa 20 MiB ngoài thư mục web công khai, với khóa do máy chủ sinh. CSDL lưu siêu dữ liệu và liên kết phiên bản. Chỉ báo thành công khi cả hai nơi đã lưu. Thiết kế chi tiết phải xử lý tệp tạm, dọn tệp khi giao dịch thất bại và phục hồi sau gián đoạn. Kiểm tra sao lưu và phục hồi đồng bộ cả hai kho theo AT16.

## 5. Hai chế độ chạy Docker

Dùng chung `docker-compose.yml` với hai service `postgres` và `app`. Bảng sau mô tả cách chạy sau khi có bộ khung.

| Thành phần | Development | Full Docker |
| --- | --- | --- |
| Khởi động | `docker compose up -d postgres` | `docker compose up --build -d` |
| Spring Boot | IDE hoặc Maven Wrapper với profile `dev` | Service `app` với profile `docker` |
| Tailwind | `npm ci`, sau đó `npm run watch:css` | Build CSS trong giai đoạn tạo image trước khi đóng gói JAR |
| PostgreSQL | Ứng dụng kết nối cổng công bố trên máy cá nhân | Ứng dụng kết nối service `postgres` qua mạng Compose |
| Tệp nộp | Thư mục riêng trên máy, cấu hình theo môi trường | Volume `submission_storage` gắn vào ứng dụng |
| Dữ liệu PostgreSQL | Volume `postgres_data` | Volume `postgres_data` |
| Mục đích | Lập trình và debug từng module | Tích hợp, nghiệm thu từ môi trường sạch, demo và bàn giao |

Compose kiểm tra PostgreSQL sẵn sàng trước khi khởi động ứng dụng. Spring Boot chạy Flyway trước khi sử dụng lược đồ. Chế độ demo cần bật seed rõ ràng. Trình duyệt truy cập ứng dụng tại `http://localhost:8080` theo cấu hình mặc định dự kiến. Hai chế độ có thể dùng chung dữ liệu trên cùng máy, nên chỉ chạy một bản ứng dụng trên cổng mặc định tại một thời điểm. Khi chuyển chế độ cần bảo đảm ứng dụng truy cập đúng bộ tệp tương ứng với database.

Cấu hình mẫu ghi tên biến và giá trị minh họa. Mỗi máy tự cung cấp thông tin kết nối, đường dẫn kho tệp và bí mật. Bản đóng gói bàn giao loại trừ mã giả lập phát triển.

## 6. Phân tách Rule và điều hướng tài liệu

[AGENTS.md](../../AGENTS.md) tại gốc repository hướng dẫn đọc [quy tắc nền tảng](../rules/00-CORE_PRINCIPLES.md), phân công, kiến trúc và [tài liệu nghiệp vụ theo nhiệm vụ](../business/00-OVERVIEW.md). Mỗi quy định có một nơi lưu nội dung chính. Các tài liệu khác dẫn chiếu theo mã BR, FR, NFR, UC, BM, UI và AT. Mỗi phần trích ghi phiên bản nguồn và số mục để đối chiếu khi Rule thay đổi.

| Mục của RULE_ver12 | Nơi quản lý trong dự án |
| --- | --- |
| 1–2, 4–7 | Trích nguyên tắc đồng bộ, thuật ngữ và quy ước phiên bản liên quan. Văn phong, mẫu Word, bố cục và hướng dẫn trình bày sơ đồ thuộc workspace báo cáo. |
| 3.1–3.18 | `docs/business/` quản lý phạm vi, tác nhân, quyền, điều kiện, luồng, ngoại lệ và quy tắc đồng thời. Các luồng nhiều module dùng chung một đặc tả. |
| 8–11 | Hồ sơ công nghệ, kiến trúc, tổng quan, danh mục BR, FR, biểu mẫu và NFR. Giữ trạng thái đề xuất của chỉ tiêu chưa chốt. |
| 12–13 | `business/modules/` phân bổ 70 UC theo chủ trì. `05-STATE_MACHINES.md` quản lý trạng thái và chuyển trạng thái. |
| 14–16 | `docs/database/`, `design-system/`, hướng dẫn UI và hợp đồng giao dịch. Liên kết điều kiện xử lý với mục 3. |
| 17–18 | Ma trận truy vết và nghiệm thu, 130 ca chi tiết theo người chủ trì. |
| 19–20 | Trích yêu cầu chạy, bàn giao, sao lưu, bằng chứng và quyết định còn hiệu lực. Giữ lịch sử biên tập báo cáo tại workspace gốc. |

`docs/rules/domains/` mô tả nguyên tắc kỹ thuật theo lĩnh vực. `profiles/` hướng dẫn áp dụng vào công nghệ đã chốt. Khi một nhiệm vụ chạm nhiều module, đọc thêm hợp đồng hai phía, điều kiện giao dịch, quyền và ca kiểm thử tương ứng. Khi đồng bộ Rule, đối chiếu mã, ngoại lệ và ma trận truy vết trước khi thay bản trích. Nếu có mâu thuẫn, kiểm tra nguồn và quyết định đã duyệt trước khi sửa nghiệp vụ.

## 7. Mốc kiểm chứng khi triển khai

1. Dựng PostgreSQL rỗng, chạy migration, seed và đăng nhập theo vai trò mẫu trong cả hai chế độ theo AT01.
2. Kiểm tra giao diện mẫu, CSS đóng gói, phân quyền ở máy chủ và giới hạn tải tệp.
3. Chạy kiểm thử từng module với dữ liệu mẫu, sau đó kiểm tra hợp đồng và giao dịch liên module trên PostgreSQL thật qua Testcontainers. Bao gồm cạnh tranh ghi, gửi lặp và lỗi giữa chừng.
4. Phục hồi PostgreSQL cùng kho tệp sang môi trường sạch, đối chiếu lịch sử, tệp nộp và kết quả đã công bố theo AT16.

Bước 3 đã đặc tả [lược đồ](../database/schema.dbml), [migration](../database/MIGRATION_GUIDE.md) và [các hợp đồng, thứ tự khóa và phạm vi giao dịch](../contracts/CROSS_MODULE_TRANSACTIONS.md). Bước 4 đã chốt [Base UI 1.0](../../design-system/MASTER.md), [thành phần dùng chung](../guides/UI_COMPONENTS.md) và [cách áp dụng cho UI01–UI11](../guides/FRONTEND_GUIDE.md). Các mốc trên là tiêu chí kiểm chứng cho bản thực thi.
