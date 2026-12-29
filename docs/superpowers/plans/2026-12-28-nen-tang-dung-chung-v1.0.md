# Kế hoạch triển khai nền tảng dùng chung · Đề tài 33 · Bước 5

**Phiên bản 1.0 · 28/12/2026 · Chờ Huy duyệt thiết kế và kế hoạch triển khai**

**Mục tiêu** · Từ một bản sao sạch, mỗi thành viên dựng được ứng dụng, dùng PostgreSQL và kho tệp riêng, mở trang mẫu và chạy kiểm thử phần mình kể cả khi hai module còn lại đang phát triển.

**Kiến trúc** · Một Maven project, một JAR Spring Boot, ba module trong cùng tiến trình. Spring MVC nhận Form DTO và trả HTML Thymeleaf. Service kiểm tra quyền và quản lý giao dịch. Java interface và DTO của bên cung cấp nối các module.

**Căn cứ duyệt** · [Phân công 5.0](../../../REQUIREMENTS.md) · [Công nghệ 1.1](../../../TECHNOLOGY_PROFILE.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md) · [Ranh giới](../../architecture/MODULE_BOUNDARIES.md) · [CSDL 1.0](../../database/DATABASE.md) · [Hợp đồng 1.0](../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [Base UI 1.0](../../../design-system/MASTER.md) · [Rule theo nhiệm vụ](../../rules/00-CORE_PRINCIPLES.md)

## 1. Phạm vi quyết định

Tại thời điểm lập kế hoạch, thư mục dự án chứa tài liệu và DBML. Mã nguồn, bộ build, SQL, cấu hình chạy và kiểm thử dưới đây là đầu ra dự kiến. Huy điều phối nền tảng, chuẩn bị bộ khung ban đầu và nhận đóng góp của chủ từng module. Với mỗi việc, người đứng đầu chịu trách nhiệm đưa ra bản chạy được và bằng chứng kiểm tra.

| Mốc | Phụ thuộc | Thành viên nhận được | Điều kiện chuyển mốc |
| --- | --- | --- | --- |
| M1 · Mở việc song song | 01–03 | Wrapper, PostgreSQL, bộ kiểm thử, kiểu dùng chung và chữ ký hợp đồng | Cả ba biên dịch và chạy được một kiểm thử phía gọi trên máy riêng |
| M2 · Chạy độc lập | M1 và 04–08 | Lược đồ, seed, kho tệp, Base UI, trang mẫu và dữ liệu giả lập | Ba kịch bản độc lập ở mục 5 đạt, có bằng chứng của từng người |
| M3 · Bàn giao nền tảng | M2 và 09–10 | Development, Full Docker, JAR sạch, hướng dẫn dựng lại và phục hồi | Mỗi người dựng lại từ bản sao sạch. Huy đối chiếu hai chế độ, bản đóng gói và một lượt kiểm thử toàn bộ phần nền |
| M4 · Xác nhận tích hợp | M3 và chức năng thật của các module theo kế hoạch riêng | Kết quả AT01, AT16 và các luồng phối hợp | Chỉ ghi đạt từng ca khi kiểm chứng đủ hành vi thật ở mục 6 |

**Phạm vi xin duyệt lần này là M1–M3**. M4 ghi phụ thuộc và trách nhiệm nghiệm thu về sau. Mỗi module nghiệp vụ tiếp tục qua quy trình 17 giai đoạn và duyệt riêng ở giai đoạn 12. Dùng bản kế hoạch đã duyệt làm mốc đối chiếu, ghi tiến độ và bằng chứng riêng. Khi thay đổi lớn, lập phiên bản mới để Huy duyệt phần liên quan.

**Ba lựa chọn đề xuất cho bản 1.0**

- Bàn giao hợp đồng và kiểm thử từ M1 để Vinh và Nhi bắt đầu trước khi hoàn tất toàn bộ giao diện. Huy cấp mẫu gọi và cách thay thế phụ thuộc. Mỗi chủ module đối chiếu chữ ký và dữ liệu mình cung cấp.
- Dùng học kỳ BM02.2 làm mẫu danh sách, tạo và sửa. Huy làm trang mẫu, kiểm thử tới PostgreSQL trên dữ liệu thử riêng. Nhi sở hữu UC-007, dữ liệu học kỳ thật và xác thực UI01. Trang mẫu đăng nhập dùng biểu mẫu BM01. Nghiệm thu đăng nhập theo vai trò cần bản Academic thật.
- Dùng tên tệp khởi tạo JavaScript `main.js` theo kiến trúc. Mỗi chế độ chạy thử có cặp database và kho tệp tương ứng. Ưu tiên hai môi trường tách biệt khi so sánh Development với Full Docker.

## 2. Ràng buộc và vị trí tệp

| Hạng mục | Phiên bản hoặc quy ước cần kiểm chứng |
| --- | --- |
| Java | Eclipse Temurin 17.0.21.1+2, Java 17 UTF-8, Spring Boot parent và plugin 4.2.0, Apache Maven 3.10.3 qua Wrapper 3.4.0 |
| Phụ thuộc Maven | BOM Spring Boot 4.2.0 quản lý MVC, Thymeleaf, Security, JPA, PostgreSQL JDBC, Flyway Core cùng flyway-database-postgresql, Spring Boot Test, JUnit Jupiter, Mockito và Testcontainers. So cây dependency với hồ sơ công nghệ |
| Frontend | Node.js 24.21.0 LTS, npm 11.19.0, tailwindcss và @tailwindcss/cli cùng 4.3.5, JavaScript thuần, Inter và Font Awesome Free |
| Môi trường | PostgreSQL 18.7 ở Compose và Testcontainers. Máy Windows tham chiếu Docker Desktop 4.103.0, Engine 29.10.2, Compose 5.8.1, Git 2.55.0.windows.5 |
| Dữ liệu | Database `course_project_management`, schema `public`, UTF-8. Flyway quản lý DDL, Hibernate `ddl-auto=validate`. Lưu thời điểm bằng timestamptz, Java Instant, hiển thị Asia/Ho_Chi_Minh |
| An toàn | Thông tin kết nối, mật khẩu và đường dẫn riêng lấy từ môi trường. Tệp nộp nằm ngoài web root. Lược bỏ mật khẩu, token, nội dung nhạy cảm trong log và bằng chứng |

Đường dẫn tính từ `course-project-management/`. Bảng sau rút gọn các thư mục lặp trong kế hoạch theo [cây đích](../../architecture/ARCHITECTURE_MAP.md).

| Ký hiệu | Thư mục | Nội dung |
| --- | --- | --- |
| J | `src/main/java/vn/edu/ptit/courseproject/` | Lớp khởi động, config, shared, academic, registration, assessment |
| R | `src/main/resources/` | Cấu hình, migration, template, tài nguyên tĩnh |
| D | `src/dev/` | Tài nguyên seed, mẫu phát triển, Java giả lập dưới `java/vn/edu/ptit/courseproject/support/stubs/` |
| T | `src/test/java/vn/edu/ptit/courseproject/` | Kiểm thử theo package, support, contracts, integration. Dữ liệu thử ở `src/test/resources/` |

## 3. Tổ chức thực hiện sau khi duyệt

Huy dựng 01 → 02 → 03. Sau M1, nhóm có thể tiến hành 04, 06, 07 và 08 song song. Việc 05 cần lược đồ 04 và kho tệp 06. Phần thử lưu của 08 cần PostgreSQL từ 02. Việc 09 tích hợp các đầu ra đạt M2. Việc 10 xác nhận M3.

| Người | Phần chịu trách nhiệm | Phần cần nhận để chạy riêng |
| --- | --- | --- |
| Trần Huy | Build, môi trường, điều phối migration, shared, Base UI, kho tệp, 10 bảng Assessment, hợp đồng, seed tệp mẫu và điểm, kiểm tra tích hợp | Lớp và tiêu chí đã khóa, nhóm chính thức, hồ sơ, GVHD |
| Nguyễn Đức Vinh | Registration, 13 bảng, hợp đồng, seed và kiểm thử tương ứng | Tài khoản, lớp mở thực tế, giảng viên, lịch nộp và tình trạng chấm |
| Trần Thảo Nhi | Academic, 10 bảng, hợp đồng, seed, kiểm tra tài khoản và cơ chế nhật ký | Danh sách lớp, nhóm, định mức, ngoại lệ, bài nộp và kết quả mẫu |

Các bước đánh dấu dưới đây là việc kỹ thuật của bản kế hoạch. Khi triển khai, đối với từng hành vi có thể kiểm thử, viết ca trước, kiểm tra lỗi đúng nguyên nhân, thực hiện thay đổi tối thiểu rồi chạy lại nhóm liên quan. Ví dụ PowerShell tại gốc dự án dùng `.\mvnw.cmd "-Dtest=ContractSurfaceTest" test`. Thay tên lớp theo từng việc, dùng dấu phẩy khi chạy nhóm. Các lớp kiểm thử tự động dưới đây có hậu tố `Test` để Maven thu nhận trong pha test.

### 01 · Chuẩn hóa build và cấu hình máy — Huy

- [ ] Kiểm tra `java -version`, `node --version`, `npm --version`, `git --version`, `docker version` và `docker compose version`. Ghi phiên bản trên máy từng người. Khi khảo sát, PowerShell trên máy Huy chưa tìm thấy CLI Docker. Kiểm tra cài đặt, PATH và trạng thái Engine. Chỉ xác nhận sẵn sàng cho Compose và Testcontainers khi Docker trả thông tin server.
- [ ] Tạo `pom.xml`, `.mvn/wrapper/maven-wrapper.properties`, `mvnw`, `mvnw.cmd`, `J/CourseProjectApplication.java`. Khai báo web MVC, Thymeleaf, validation, Security, JPA, PostgreSQL, Flyway và bộ test theo BOM. Tạo `package.json`, `package-lock.json` và khóa hai gói Tailwind.
- [ ] Đặt quy ước UTF-8 và xuống dòng phù hợp Windows/Linux trong `.editorconfig`, `.gitattributes`. Tạo `.gitignore`, `.dockerignore`, `.env.example` cho thông tin kết nối, đường dẫn kho, profile, chế độ demo và thời điểm seed. Loại tệp môi trường thật, dữ liệu cá nhân, volume, dependency tải về và kết quả build khỏi nguồn bàn giao.
- [ ] Chạy `.\mvnw.cmd -v`, `.\mvnw.cmd dependency:tree`, `.\mvnw.cmd compile`, `npm ci`, `npm ls --depth=0`. Ghi bản thực tế, kiểm tra lockfile ổn định. Nếu thiếu artifact hoặc image đúng bản, ghi rõ thành phần bị chặn để xử lý trước việc phụ thuộc.

### 02 · PostgreSQL, cấu hình chạy và kiểm thử tích hợp — Huy

- [ ] Tạo `docker-compose.yml` với service `postgres`, volume `postgres_data`, kiểm tra sẵn sàng bằng pg_isready. So đường dẫn gắn volume với thư mục dữ liệu PostgreSQL 18. Ghi cách kiểm tra trong `docker/postgres/README.md`.
- [ ] Tạo `R/application.yml`, `R/application-dev.yml`, `R/application-docker.yml`, `R/application-prod.yml` và `src/test/resources/application-test.yml`. Dev dùng cổng máy chủ, Docker dùng tên service, test lấy kết nối container riêng. Ghi cách truyền biến từ cấu hình máy cho JVM và Compose.
- [ ] Dựng `T/support/containers/PostgresTestContainer.java` và `T/integration/DatabaseStartupTest.java`. Thử khởi động trên PostgreSQL rỗng, kết nối sai và khởi động lại. Xác nhận Testcontainers dùng đúng 18.7 và database thử độc lập.
- [ ] Chạy `docker compose config --quiet`, `docker compose up -d postgres`, `docker compose ps` và DatabaseStartupTest. Đối chiếu trạng thái healthy, tên database, encoding, phiên bản máy chủ và khả năng lưu qua lần khởi động lại.

### 03 · Khung Java và 18 hợp đồng — Huy điều phối, từng chủ module đối chiếu

- [ ] Tạo `J/config/TimeConfig.java` cung cấp Clock để cố định thời gian khi thử. Đặt kiểu phân trang, lỗi, validation, ngữ cảnh người dùng và phản hồi web trong `J/shared/{pagination,exception,validation,security,web,time}/` theo nhu cầu thực tế. Cấu trúc mỗi chức năng gồm presentation, application, domain, infrastructure.
- [ ] Định nghĩa interface đúng đường dẫn query hoặc command và DTO trong `J/<module>/contracts/`. Lấy tên, tham số, kết quả, trường tùy chọn, quyền, lỗi và điều kiện từ ba tài liệu dưới đây. Kiểm kê cả 57 phương thức khi biên dịch.
- [ ] Dùng Long cho ID, tập Long cho nhiều ID, Integer cho version và số thứ tự, Duration cho thời lượng, BigDecimal cho điểm và trọng số. PageResult chứa items và total sau lọc quyền. Bảo toàn expectedProjectVersion và expectedGradeSheetVersion trong tham chiếu. Chỉ dùng Optional cho tình huống vắng dữ liệu hợp lệ.
- [ ] Viết `T/contracts/ContractSurfaceTest.java` đối chiếu chữ ký, trường DTO, mã lỗi và kiểu công khai. Kiểm tra phụ thuộc giữa module đi qua contracts, tham chiếu liên module bằng ID. Kiểm tra phía gọi với kết quả rỗng, thiếu quyền và phiên bản cũ.

| Bên cung cấp | Interface cần bàn giao | Số phương thức |
| --- | --- | ---: |
| [Academic](../../contracts/ACADEMIC_CONTRACTS.md) | AccountQuery, ClassQuery, LecturerQuery, RubricQuery, AuditLogWriter | 14 |
| [Registration](../../contracts/REGISTRATION_CONTRACTS.md) | EnrollmentQuery, GroupQuery, TopicQuery, ProjectQuery, AssignmentQuery, BusinessExceptionQuery, ProjectCommand, BusinessExceptionCommand | 28 |
| [Assessment](../../contracts/ASSESSMENT_CONTRACTS.md) | MilestoneQuery, SubmissionQuery, GradingQuery, PublishedResultQuery, GradingAssignmentCommand | 15 |

**Chốt M1** · Huy bàn giao lệnh build, cách kết nối và ví dụ gọi interface. Nhi, Vinh và Huy chạy DatabaseStartupTest, ContractSurfaceTest và biên dịch thử lời gọi ở mục 5 với dữ liệu tối thiểu do test cung cấp.

### 04 · Flyway và kiểm chứng lược đồ — Huy phối hợp Nhi, Vinh

- [ ] Tạo đúng tên 16 tệp trong `R/db/migration/` theo [thứ tự migration](../../database/MIGRATION_GUIDE.md). Từng người chuẩn bị và kiểm tra phần bảng mình quản lý. Huy lắp một chuỗi duy nhất và điều phối các thay đổi tiếp theo bằng phiên bản mới.
- [ ] Nhi phụ trách V001–V004 cho tài khoản, học vụ, phân công lớp, tiêu chí, nhật ký. Vinh phụ trách V005–V009 cho phân bổ, nhóm, hồ sơ, xét duyệt, hướng dẫn, kết thúc và ngoại lệ. Huy phụ trách V010–V013 cho lịch, bài nộp, chống gửi lặp, phản hồi, bảng điểm và lần chốt.
- [ ] Huy phối hợp ba bên hoàn tất V014 cho FK ghép và FK vòng, V015 cho sáu chỉ mục duy nhất có điều kiện, V016 cho 14 chỉ mục truy vấn. Đối chiếu chú thích cuối [schema.dbml](../../database/schema.dbml) và [từ điển](../../database/DATA_DICTIONARY.md). Xác minh cả UQ đích và RESTRICT khi xóa.
- [ ] Viết `T/integration/SchemaMigrationTest.java` kiểm tra 33 bảng nghiệp vụ, 298 cột, 78 FK, kiểu, nullable, default, PK, UQ, CHECK và chỉ mục qua catalog PostgreSQL. Loại bảng lịch sử Flyway khi đếm. Kiểm tra Hibernate với các entity đã có và kiểm tra catalog cho toàn lược đồ.
- [ ] Viết `T/integration/SchemaConstraintTest.java` thử sai lớp, hồ sơ và lần chốt, ngoại lệ chưa giải quyết trùng có khóa NULL, hai lượt thành viên nối tiếp và hai giao dịch cạnh tranh cùng suất hiện hành. Thử cả sáu điều kiện V015 ở hai phía thỏa và ngoài điều kiện.
- [ ] Chạy hai lớp trên database mới và khởi động lại với cùng dữ liệu. Lần hai giữ nguyên dữ liệu và lịch sử migration thành công. Nếu lỗi, đối chiếu giao dịch, checksum và phiên bản đã chia sẻ trước khi sửa.

### 05 · Seed dùng chung và dữ liệu riêng — Huy điều phối, ba người thực hiện

- [ ] Dùng đúng 13 tệp tại `D/resources/db/seed/` theo [SEED_DATA](../../database/SEED_DATA.md). Nhi chuẩn bị 01–03, 05 và 13. Vinh chuẩn bị 04, 06–08 và 12. Huy chuẩn bị 09–11 cùng tệp mẫu. Từng người cung cấp căn cứ lịch sử cho 13. Thứ tự chạy là 01 → 13 sau Flyway.
- [ ] Đề xuất đặt bộ nạp tại `D/java/vn/edu/ptit/courseproject/support/seed/DemoSeedLoader.java`. Dùng cùng bộ nạp cho dev và bản demo, chọn riêng package seed cùng tài nguyên cần thiết khi build demo. Kích hoạt sau Flyway khi chọn dev hoặc bật demo rõ ràng. Bản chính thức loại toàn bộ nguồn phát triển. Ghi cách xác định bộ seed và mốc T trong hướng dẫn chạy.
- [ ] Chuẩn bị khóa mẫu ổn định, cùng mốc T khi nạp lại, mật khẩu mẫu lưu BCrypt. Kiểm tra tệp mẫu trước khi ghi. Nạp dữ liệu liên quan trong giao dịch, bảo toàn dữ liệu cá nhân và kiểm tra giá trị identity cho dòng tạo tiếp. Với bảng điểm, tạo bảng trước, sau đó lần chốt, chi tiết rồi cập nhật tham chiếu.
- [ ] Viết `T/integration/SeedDataTest.java` cho 2 tài khoản Giáo vụ, 10 giảng viên, 90 sinh viên, 2 học kỳ, 3 môn, 6 lớp, 25 nhóm, 25 hồ sơ và 40 đề tài. Đối chiếu số nhóm theo lớp lần lượt 0, 0, 5, 6, 8, 6. Kiểm tra lớp chưa mở thực tế, trọng số 20/50/30 và 30/40/30, phân công đã thay, hạn riêng, lần trả, chốt lại và công bố.
- [ ] Thử nạp hai lần, tệp thiếu, checksum sai, lỗi giữa chừng và chế độ tắt seed. Đối chiếu số lượng, FK, dấu thời gian, lịch sử và tham chiếu tệp. Dùng fixture riêng cho từng nhánh xung đột QĐ01–QĐ03 và cho từng test tự động.

### 06 · Bảo mật, xử lý lỗi và kho tệp — Huy, Nhi đối chiếu điểm nối xác thực

- [ ] Tạo `J/config/SecurityConfig.java`, `J/config/WebConfig.java` và thành phần lấy người dùng hiện tại trong `J/shared/security/`. Lấy danh tính từ phiên máy chủ, bảo vệ CSRF cho yêu cầu ghi, giới hạn tài nguyên công khai theo UI01. Mọi truy cập nghiệp vụ cần đủ quyền. Nhi cung cấp xác thực, tài khoản và phiên thật theo [quy tắc bảo mật](../../rules/domains/security-and-auth.md).
- [ ] Chuẩn hóa phản hồi lỗi theo [hợp đồng](../../contracts/CROSS_MODULE_TRANSACTIONS.md) và trang `R/templates/error/{400,403,404,409,500}.html`. Khi ghi lỗi, chỉ giữ giá trị còn được phép xem. Khi mất quyền, loại dữ liệu đối tượng khỏi HTML, thông báo và log. Xung đột phiên bản yêu cầu tải lại đúng đối tượng.
- [ ] Viết `T/integration/WebSecurityTest.java` với MockMvc và danh tính thử trong `T/support/security/`. Thử khách, đúng quyền, sai lớp, mất quyền sau khi mở form, giả mạo ID, thiếu CSRF và lộ thông tin trong lỗi. Bảo đảm yêu cầu bị chặn trước khi ghi. Kiểm tra phiên hết hạn 30 phút với cơ chế phiên thật khi Nhi tích hợp.
- [ ] Huy chuẩn bị cấu hình kho riêng và bộ điều hợp tại `J/assessment/submission/infrastructure/storage/LocalSubmissionStorage.java` theo [quy tắc lưu tệp](../../rules/domains/file-storage.md). Tách `temporary/` và `submissions/`, sinh khóa phía máy chủ, kiểm tra nội dung PDF/ZIP. Dành đủ dung lượng cho phần bao multipart để tệp đúng 20 MiB đi qua.
- [ ] Viết `T/assessment/submission/StorageTest.java` cho 20.971.520 byte, vượt một byte, giả định dạng, tên bất thường, kho mất quyền ghi, tệp tạm và lỗi lưu một phần. Kiểm tra giữ bản cũ, đối chiếu tham chiếu trước khi dọn tệp khi kết quả giao dịch chưa rõ. Hoàn tất kiểm tra quyền tải và cạnh tranh nộp qua UI07 thật tại M4.

### 07 · Base UI 1.0 và đóng gói CSS — Huy

- [ ] Tạo `src/main/frontend/css/{app,tokens,base,layout,components,utilities}.css` và phần riêng trong `modules/` theo nhu cầu. Cấu hình `npm run build:css` và `npm run watch:css` dùng một đầu vào, quét template và JavaScript. Đặt đầu ra build trong `target/generated-resources/static/css/app.css`, đăng ký thư mục generated-resources với Maven. Hướng dẫn watch cập nhật tài nguyên đang phục vụ khi chạy dev.
- [ ] Tạo `R/templates/layouts/{auth,main}.html` và `R/templates/fragments/{layout,ui,form}/` theo [danh mục thành phần](../../guides/UI_COMPONENTS.md). Dựng bốn nhóm khung trang, biểu mẫu, dữ liệu và phản hồi. Đặt JavaScript ở `R/static/js/shared/{main,sidebar,dropdown,modal,confirm,toast,form,table}.js`, font, icon và logo ở vị trí trong cây đích.
- [ ] Tạo `design-system/preview.html` và tài nguyên cần thiết trong `design-system/assets/` cho Authentication, Dashboard, List, Form, Detail, Review. Dùng CSS cùng nguồn, dữ liệu minh họa và ghi cách mở trong README. Lấy hàng chờ UI06 làm mẫu so với QLVT, thêm chi tiết UI07 và ma trận UI09 theo MASTER.
- [ ] Viết `T/integration/LayoutRenderingTest.java` để render hai layout và các fragment qua Thymeleaf. Kiểm tra bốn tác nhân, kiêm nhiệm, quyền Trưởng nhóm theo ngữ cảnh, trạng thái rỗng, lỗi và tên dài. Đối chiếu đủ 11 nhãn hồ sơ và 3 nhãn bảng điểm theo [vòng đời](../../business/05-STATE_MACHINES.md).
- [ ] Kiểm tra trình duyệt ở desktop, laptop, tablet, mobile. Đối chiếu sidebar navy 240px, navbar 56px, nền #F4F6F8, Inter, thẻ trắng, khoảng cách, tab và phân trang. Kiểm tra Tab, Shift+Tab, Escape, trả focus, lỗi tiếng Việt và cuộn bảng trong khung. Ghi riêng kết quả thử 390px theo trạng thái đề xuất của [NFR05](../../business/04-NON_FUNCTIONAL_REQUIREMENTS.md).

### 08 · Ví dụ xuyên tầng và phát triển độc lập — Huy chuẩn bị, Nhi và Vinh chạy thử

- [ ] Dựng mẫu đăng nhập ở `R/templates/academic/authentication/login.html` theo BM01 với nhãn, lỗi chung và hết phiên. Huy bàn giao hợp đồng hiển thị và các trạng thái cho Nhi tích hợp. Khi thiếu xác thực thật, dùng MockMvc với danh tính thử và trang preview cho phần trình bày.
- [ ] Dựng mẫu học kỳ theo [BM02.2](../../business/03-FUNCTIONAL_REQUIREMENTS.md) tại `D/resources/templates/examples/semester/{list,form}.html` và `T/academic/semester/SemesterExampleTest.java`. Đặt controller, form, service và repository mẫu trong `T/academic/semester/example/`. Nạp template mẫu vào classpath kiểm thử có chọn lọc. Nhi đối chiếu cấu trúc để tái sử dụng khi làm UC-007.
- [ ] Thử qua MockMvc → Form DTO → service → JPA → bảng semesters của Testcontainers. Kiểm tra danh sách rỗng, tạo, sửa, mã trùng, mã dài quá 30, tên quá 100, ngày đầu bằng hoặc sau ngày cuối, sai quyền và giữ học kỳ đã được tham chiếu. Đối chiếu HTML và hàng đã lưu. Tách dữ liệu bằng fixture và giao dịch kiểm thử.
- [ ] Tạo bộ giả lập theo hợp đồng đã dùng trong `D/java/vn/edu/ptit/courseproject/support/stubs/{academic,registration,assessment}/`, fake tự động tại `T/support/fakes/` và dữ liệu tại `T/support/fixtures/`. Mỗi hợp đồng được sử dụng có đúng một triển khai đang hoạt động. Chỉ kích hoạt stub khi chọn build dev và profile dev. Khi chuyển sang bên cung cấp thật, chạy lại cùng kỳ vọng.
- [ ] Viết `T/contracts/ProviderSelectionTest.java` thử ghép đúng bean, trùng bean, thiếu phụ thuộc bắt buộc và bật nhầm cấu hình. Kiểm tra dữ liệu giới hạn theo vai trò. Chạy ba ca tại mục 5, mỗi người nhận được một kết quả hợp lệ và một lỗi có thể đối chiếu.

### 09 · Đóng gói và chạy hai chế độ — Huy

- [ ] Hoàn thiện `docker/app/Dockerfile` theo các giai đoạn Node → Maven → Java runtime. Chạy npm ci và build CSS trước khi Maven thu tài nguyên. Khi dùng Maven clean, thực hiện clean trước bước tạo CSS hoặc chuyển CSS vào thư mục build sau clean. So nội dung JAR với bản Development.
- [ ] Hoàn thiện service `app` trong Compose, profile docker, phụ thuộc PostgreSQL healthy, volume `submission_storage`, cổng mặc định 8080. Demo chọn riêng bộ nạp, SQL seed và tệp mẫu, chỉ nạp khi bật rõ ràng. Kiểm tra bản prod loại seed, stub, fixture, trang ví dụ và bí mật bằng danh sách tệp JAR cùng nội dung image.
- [ ] Kiểm tra ánh xạ cấu hình bằng cách tạo hai project Compose riêng, ví dụ `COMPOSE_PROJECT_NAME=cpm-dev` và `COMPOSE_PROJECT_NAME=cpm-demo`. Để Compose đặt tên volume theo project. Dừng môi trường cũ trước khi dùng lại cổng. Kiểm tra kho `temporary/` và `submissions/` đúng bộ trước khi bật ghi.
- [ ] Thực hiện hai quy trình mục 4 từ bản sao sạch. Dừng và mở lại từng môi trường, đối chiếu dữ liệu, tệp, CSS và trang đăng nhập. Thử đổi một class Tailwind trong template thử, xác minh cả watch và bản đóng gói nhận được thay đổi. Bỏ thay đổi thử trước khi bàn giao.
- [ ] Thử PostgreSQL khởi động chậm, thông tin kết nối sai, cổng bận và kho tệp sai đường dẫn. Ghi cách chẩn đoán theo lỗi gốc, bảo toàn volume hiện có. Dùng tên project Compose riêng cho lần kiểm chứng phục hồi.

### 10 · Bàn giao và kiểm chứng M3 — Huy chủ trì, cả ba xác nhận

- [ ] Viết `README.md` và `docs/guides/GETTING_STARTED.md` với cách dựng mới, biến môi trường, tài khoản demo, trạng thái khả dụng, lệnh chạy từng nhóm test và vị trí mã. Viết `BACKEND_GUIDE.md`, `DOCKER_GUIDE.md`, `GIT_WORKFLOW.md` và `TROUBLESHOOTING.md` trong cùng thư mục. Liên kết hướng dẫn frontend đã có. Ghi cách đề nghị số migration và phối hợp sửa hợp đồng.
- [ ] Thử sao lưu khi đã dừng ghi, chụp PostgreSQL và kho tệp cùng mốc, kèm danh sách khóa tệp, kích thước, checksum và phiên bản migration. Phục hồi vào cặp kho mới, đối chiếu lịch sử, tệp và bản công bố qua dữ liệu. Bổ sung kiểm tra trực tiếp bằng tài khoản thật ở M4.
- [ ] Tại mốc M3, chạy một lượt toàn bộ kiểm thử nền bằng `.\mvnw.cmd clean`, `npm ci`, `npm run build:css`, `.\mvnw.cmd verify` theo thứ tự. Đối chiếu số test đã chạy, lỗi, ca bị bỏ qua và tài nguyên JAR. Khi lỗi, sửa theo nguyên nhân rồi chạy nhóm bị ảnh hưởng. Xin xác nhận trước lượt toàn bộ bổ sung ngoài mốc đã duyệt.
- [ ] Nhi và Vinh mỗi người dựng lại từ bản sao sạch bằng tài liệu, chạy kịch bản của mình và ghi điểm vướng. Huy xử lý lỗi chung rồi đối chiếu lại bước bị ảnh hưởng. Tổng hợp bằng chứng theo mục 6 trước khi xác nhận bàn giao.

## 4. Quy trình chạy dự kiến để nghiệm thu

Các lệnh dưới đây là đích triển khai sau khi duyệt. Đề xuất dùng Maven profile `dev` để thêm nguồn phát triển, Spring profile `dev` để chọn cấu hình chạy. Với Full Docker, đề xuất biến `DEMO_SEED` mặc định false, truyền vào bước tạo bản demo và lúc chạy. Cấu hình prod loại tài nguyên demo từ lúc đóng gói.

| Bước | Development | Full Docker |
| --- | --- | --- |
| Chuẩn bị | Thiết lập biến JVM theo .env.example, đường dẫn kho riêng, Docker hoạt động | Thiết lập biến Compose, bật DEMO_SEED khi kiểm tra demo. Dùng cặp volume riêng |
| Khởi động | `docker compose up -d postgres`, chờ healthy, `npm ci`, `npm run build:css` | `docker compose up --build -d` |
| Chạy | `.\mvnw.cmd -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"` và terminal riêng chạy `npm run watch:css` | `docker compose ps` và `docker compose logs app`, đối chiếu thứ tự PostgreSQL, Flyway, ứng dụng |
| Kiểm tra | Trình duyệt mở `http://localhost:8080`, kiểm tra trang đăng nhập, tài nguyên, preview và test mẫu theo README | Mở cùng địa chỉ sau khi dừng ứng dụng local, kiểm tra CSS, logo, font, mẫu đăng nhập và dữ liệu đúng chế độ |
| Chuyển môi trường | Dừng JVM và watch, giữ nguyên cặp database và kho tệp | `docker compose stop`, giữ volume. Khi dùng chung dữ liệu phải đối chiếu cả tệp theo cùng bản sao |

## 5. Ba kịch bản độc lập tại M2

Chạy từng lớp dưới `T/contracts/` bằng Wrapper theo mục 3. M1 kiểm tra kiểu và lời gọi tối thiểu, M2 dùng fixture đủ quan hệ và bộ seed đối chiếu. Các lớp 01–06 là ký hiệu dữ liệu theo SEED_DATA.

| Người chạy | Kịch bản và lớp kiểm thử | Kỳ vọng cần ghi lại |
| --- | --- | --- |
| Nhi | `AcademicConsumerTest` · Lớp 01 và 02, gọi getEnrollmentSummary, getCapacitySummary, getClassMilestones, getOpenExceptions | Nhận đủ thông tin kiểm tra điều kiện lớp. Phân biệt ACTIVE với thời điểm mở thực tế còn trống. Thử thiếu định mức và tài khoản ngoài lớp |
| Vinh | `RegistrationConsumerTest` · Lớp 03 và 04, gọi getClassInfo, getRegistrationPolicy, getLecturerEligibility, getSubmissionOpportunity | Nhận trạng thái, lịch và năng lực theo lớp. Phân biệt phân công muộn với cơ hội nộp hợp lệ. Thử giảng viên ngoài phạm vi và dữ liệu đã đổi |
| Huy | `AssessmentConsumerTest` · Lớp 05, gọi getProject, getLockedMembers, getCurrentAssignment, getLockedRubric | Nhận đúng phiên bản, thành viên và ba trọng số đã khóa. Thử nhóm chưa khóa, phân công hết hiệu lực và sai lớp. Phân biệt Optional rỗng với ACCESS_DENIED |
| Cả nhóm | Đối chiếu lớp 06 sau khi seed và sau khi phục hồi | Nhận đúng dữ liệu kết thúc, quyền lịch sử và bản đã công bố trong phạm vi. Dùng kiểm tra dữ liệu tại M3 và giao diện thật tại M4 |

## 6. Nghiệm thu, rủi ro và bằng chứng

### Năm điểm cần kiểm tra trước khi nhận nền tảng

| Rủi ro | Phép thử và kết quả cần có |
| --- | --- |
| Tạo bảng đủ nhưng thiếu ràng buộc từ chú thích DBML | 04 · Hai giao dịch cùng tạo ngoại lệ cấp lớp chưa xử lý có khóa NULL. Chỉ một bản ghi mở tồn tại |
| Seed lặp hoặc gắn nhầm kho | 05, 10 · Nạp lại cùng T, đổi kho, đối chiếu manifest. Dữ liệu giữ nguyên và sai lệch tệp được phát hiện trước xác nhận |
| Giao diện giữ dữ liệu sau khi mất quyền | 06, 07 · Gửi lại biểu mẫu cũ, kiểm tra phản hồi thô và log, không lộ dữ liệu hoặc ghi thay đổi |
| Bản Docker mang stub hoặc mất CSS | 08, 09 · Kiểm tra bean khi khởi động, nội dung JAR, image và CSS thực tải trên trình duyệt |
| Dữ liệu thử che lỗi giao dịch thật | 03, 08, M4 · Chạy lại ca hợp đồng với bên cung cấp thật, gây lỗi giữa giao dịch và đối chiếu rollback trên PostgreSQL |

### Điều kiện tích hợp M4

Sau khi các chức năng liên quan có bản được duyệt và chạy được, đối chiếu [ma trận nghiệm thu](../../testing/ACCEPTANCE_MATRIX.md), [truy vết](../../business/08-TRACEABILITY_MATRIX.md) và [hướng dẫn kiểm thử](../../testing/TESTING_GUIDE.md). Ghi riêng các kiểm tra thành phần đã đạt ở M3 và phần chờ chức năng thật.

- **AT01 · Cả nhóm** — Dựng từ bản sạch trong cả hai chế độ, chạy Flyway, seed, đăng nhập theo vai trò mẫu và kiểm tra quyền bằng Academic thật. Nhi kiểm tra AT17 với mật khẩu tạm, 9/10/72/73 byte UTF-8, phiên không hoạt động 30 phút và khóa tài khoản đang dùng.
- **AT16 · Cả nhóm** — Phục hồi đồng bộ sang môi trường sạch, đăng nhập, xem lịch sử, tải đúng phiên bản, xác minh checksum và kết quả đã công bố. Huy kiểm tra AT08 gồm sai quyền tải. Nhi kiểm tra AT15 gồm phạm vi công bố và dữ liệu CSV có thể bị diễn giải thành công thức.
- **11 luồng liên module** — Nhi chủ trì luồng 1–3 và 11, Vinh 4–6 và 10, Huy 7–9 theo [thứ tự giao dịch](../../contracts/CROSS_MODULE_TRANSACTIONS.md). Thử các module thật trên PostgreSQL, khóa lớp trước các phạm vi phụ thuộc, ID tăng dần trong cùng nhóm. Đọc lại quyền, trạng thái, hạn và phiên bản sau khóa. Gây lỗi ở lệnh phối hợp và AuditLogWriter, kiểm tra cùng rollback.
- **Cạnh tranh và gửi lặp** — Kiểm tra đổi danh sách khi gửi lần đầu, thay GVHD khi đang chấm, nộp đúng thời điểm đóng, cùng khóa gửi lặp với nội dung giống và khác, trả và công bố cùng lần chốt. Đối chiếu tệp, trạng thái, lịch sử và quyền sau giao dịch.
- **Nghiệm thu hệ thống** — Đối chiếu 23 nhóm AT và 130 ca chi tiết theo chủ trì Huy 43, Vinh 47, Nhi 40. Ghi từng ca theo kế hoạch module tương ứng. NFR04 và chiều rộng 390px của NFR05 giữ trạng thái đề xuất.

### Biên bản và quyết định duyệt

Ghi riêng cho từng mốc theo mẫu dưới đây, gắn mã AT khi áp dụng. Mục bị chặn cần ghi nguyên nhân, người xử lý và bước xác minh tiếp theo.

| Mốc, người, ngày | Bản build, máy, profile | Dữ liệu, lệnh hoặc thao tác | Kỳ vọng | Quan sát và đường dẫn bằng chứng | Kết luận |
| --- | --- | --- | --- | --- | --- |
| M1–M4 theo lượt chạy | Phiên bản công cụ và môi trường | Bộ dữ liệu, mốc T và ca thử | Theo tiêu chí của việc | Log đã lọc, báo cáo test, ảnh hoặc kết quả truy vấn | Đạt, lỗi hoặc bị chặn |

**Nội dung trình duyệt** · Kế hoạch nền tảng dùng chung phiên bản 1.0, phạm vi M1–M3, công việc 01–10, ba lựa chọn tại mục 1 và lượt kiểm thử toàn bộ phần nền ở M3. Ghi nhận quyết định bằng phản hồi chỉ rõ phiên bản này.
