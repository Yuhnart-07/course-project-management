# Khung Java, kho tệp và hợp đồng liên module · M3

[Bắt đầu](GETTING_STARTED.md) · [Docker](DOCKER_GUIDE.md) · [Git & Hợp đồng](GIT_WORKFLOW.md) · [Xử lý sự cố](TROUBLESHOOTING.md) · [Kiến trúc và vị trí tệp](../architecture/ARCHITECTURE_MAP.md) · [Chủ dữ liệu](../architecture/MODULE_BOUNDARIES.md) · [Quy ước giao dịch](../contracts/CROSS_MODULE_TRANSACTIONS.md) · [Kết nối PostgreSQL](../../docker/postgres/README.md)

## Nhận khung

Dùng JDK 17 đầy đủ công cụ jdeps, Docker Desktop chạy Linux containers và Maven Wrapper ở gốc dự án. Kiểm tra phiên bản theo [hồ sơ công nghệ](../../TECHNOLOGY_PROFILE.md). Trong PowerShell, chạy từ thư mục chứa pom.xml.

```powershell
.\mvnw.cmd -v
docker version
.\mvnw.cmd compile
.\mvnw.cmd "-Dtest=ContractSurfaceTest,SharedTypesTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,DatabaseStartupTest" test
```

Testcontainers cấp database riêng với cổng động. Để chạy Development, tạo .env theo [hướng dẫn PostgreSQL](../../docker/postgres/README.md), chạy `docker compose up -d --wait postgres`, sau đó chọn profile dev. Xem báo cáo kiểm thử trong `target/surefire-reports/`. Khi chỉ sửa một bên gọi, có thể thay danh sách lớp bằng tên lớp thử tương ứng.

## Vị trí và ví dụ gọi

Package gốc `vn.edu.ptit.courseproject`. Chủ chức năng thêm lớp dưới `<module>/<feature>/{presentation,application,domain,infrastructure}` khi triển khai từng tầng. Tên nhóm chức năng lấy theo cây kiến trúc. Tạo lớp đúng nơi có trách nhiệm thực tế. Đặt test cùng đường dẫn package dưới src/test/java.

| Người thực hiện | Hợp đồng cung cấp | Ví dụ sử dụng hợp đồng của hai bên còn lại |
| --- | --- | --- |
| Nhi | [Academic](../contracts/ACADEMIC_CONTRACTS.md) · 5 interface, 14 phương thức | [AcademicConsumerTest](../../src/test/java/vn/edu/ptit/courseproject/contracts/AcademicConsumerTest.java) đọc danh sách, định mức, lịch nộp, ngoại lệ |
| Vinh | [Registration](../contracts/REGISTRATION_CONTRACTS.md) · 8 interface, 28 phương thức | [RegistrationConsumerTest](../../src/test/java/vn/edu/ptit/courseproject/contracts/RegistrationConsumerTest.java) đọc cấu hình lớp, tư cách và cơ hội nộp |
| Huy | [Assessment](../contracts/ASSESSMENT_CONTRACTS.md) · 5 interface, 15 phương thức | [AssessmentConsumerTest](../../src/test/java/vn/edu/ptit/courseproject/contracts/AssessmentConsumerTest.java) đọc hồ sơ, thành viên, phân công và tiêu chí, nhận lỗi lần chốt cũ |

Khi cần đọc thông tin, service nhận interface trong `<bên cung cấp>.contracts.query` qua constructor. Lệnh ghi đi qua `contracts.command` trong giao dịch của service chủ trì. Bên cung cấp tự lấy quyền, thời gian, khóa và đọc lại bản ghi theo [11 luồng phối hợp](../contracts/CROSS_MODULE_TRANSACTIONS.md). Dùng ID và DTO công khai khi trao đổi. Giữ Entity, Repository và Service nội bộ trong module sở hữu.

## Quy ước Java của bản 1.0

- DTO là record. Dấu ? trong đặc tả tương ứng `@Nullable` trên kiểu. Trường bắt buộc kiểm tra null, bộ sưu tập được sao chép bất biến. Optional rỗng biểu thị vắng dữ liệu hợp lệ. Lỗi thiếu quyền đi qua ContractException với ACCESS_DENIED.
- `PageRequest` đếm trang từ 0 và yêu cầu kích thước dương. Service gọi validateSort với tập tên trường cho phép theo ngữ cảnh trước khi dựng truy vấn. `ReportFilter` chứa trạng thái, ID mốc và ID phân công tùy chọn của BM12. classId là tham số riêng. Bên cung cấp kiểm tra miền trạng thái, lọc quyền trước khi tính total và chia trang.
- `ProjectRef` và `SheetRef` bắt buộc truyền ID kèm version đã quan sát. Giữ cả ID lần chốt, phân công và phiên bản nộp theo từng chữ ký. Nếu nhận VERSION_CONFLICT, yêu cầu đọc lại dữ liệu và xác nhận lại căn cứ.
- `ServerTime` lấy Instant qua Clock của TimeConfig. Dùng Clock.fixed khi thử biên thời gian. Hiển thị theo Asia/Ho_Chi_Minh. `CurrentUser` là điểm nối cho adapter xác thực do công việc 06 tích hợp. requireUserId từ chối khi thiếu danh tính. Từng service kiểm tra quyền trên đối tượng.
- `ContractError.from` chuyển chín mã lỗi thành thông báo tiếng Việt an toàn cho View Model. ContractException là ngoại lệ runtime dành cho lỗi hủy giao dịch. Trường hợp chặn mở lớp phải lưu ngoại lệ và lịch sử thì trả kết quả nghiệp vụ theo hợp đồng sau khi ghi thành công.
- `AuditEvent.details` chứa văn bản JSON tùy chọn. Người thực hiện và thời điểm ghi do Academic lấy phía máy chủ. Scope chứa lớp và các ID đối tượng liên quan khi có. Evidence ghi căn cứ, thời điểm, tham chiếu và giá trị cũ, mới.
- `ProposedPlan.changes` dùng ScheduleChange cho lịch chung (projectId trống) và lịch riêng. Trong SubmissionSummary, hai bản đồ dùng milestoneId làm khóa. Giá trị classifications là isLate tại lúc nộp. Điểm và trọng số công bố dùng BigDecimal theo CriterionCode của Academic. Các chỉ tiêu trong PublishedSummary phải thuộc phạm vi mục 3.16.

## Kiểm tra thay đổi

[Danh sách chữ ký](../../src/test/resources/contracts/public-api.txt) ghi kiểu và tên tham số, trường record, dấu tùy chọn và giá trị enum. Khi điều chỉnh hợp đồng đã được duyệt, đối chiếu tài liệu, bên gọi, bên cung cấp và cập nhật danh sách cùng ca thử. ContractSurfaceTest đối chiếu lớp đã biên dịch và dùng jdeps để kiểm tra phụ thuộc. Nếu đổi tên hoặc xóa lớp, chạy lại với `clean test` và cùng bộ lọc lớp để loại bytecode cũ.

Mockito trong ba ví dụ cung cấp kết quả tối thiểu tại M1. Tại M2 dùng fixture đầy đủ theo [kịch bản của từng người](../superpowers/plans/2026-12-28-nen-tang-dung-chung-v1.0.md). Khi có triển khai thật, đối chiếu lại quyền, thời hạn, khóa, gửi lặp và rollback trên PostgreSQL.

## Điểm nối Công việc 06

### Phiên và quyền

Academic cung cấp principal máy chủ triển khai `AuthenticatedUser.userId()` khi xác thực thành công. `CurrentUser.requireUserId()` lấy ID từ Spring Security. Khách, anonymous, danh tính chưa xác thực hoặc sai kiểu bị chặn. Chưa có UI01 nên chưa mở đường dẫn công khai, đăng nhập mặc định, HTTP Basic hay tài khoản tự sinh. Khi tích hợp UI01, khai báo đúng phương thức và tài nguyên tối thiểu, nối cơ chế đăng xuất an toàn, kiểm tra tài khoản bị khóa, mật khẩu tạm và vòng đời phiên. Phiên không hoạt động hết hạn sau 30 phút. BCrypt dùng được cả khi nạp seed không mở servlet. Academic kiểm tra 10–72 byte UTF-8 trước khi băm.

Với biểu mẫu Thymeleaf dùng `th:action` và CSRF do Spring cấp. Với multipart JavaScript gửi token theo tên header từ `_csrf.headerName`, giá trị từ `_csrf.token`, giữ cookie phiên cùng nguồn. Không ghi token vào URL, log hoặc thông báo lỗi. Xem [hướng dẫn Spring Security](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).

Mỗi controller nhận DTO chỉ gồm trường cho sửa. Đặt `BindingResult` ngay sau DTO để kiểm tra quyền trước khi trả lại lỗi chuyển kiểu. Service đối chiếu AccountQuery, GroupQuery và AssignmentQuery với đúng đối tượng. Kiểm tra riêng quyền phụ trách và hướng dẫn, thành viên chính thức khi nộp, phiên bản khi tải và GVHD cuối cùng theo §3.14 khi tra cứu lịch sử. Đọc lại quyền và điều kiện sau khóa khi ghi. Xem [mẫu kiểm thử phạm vi](../../src/test/java/vn/edu/ptit/courseproject/integration/WebSecurityTest.java).

Khi còn quyền và lỗi trường, chỉ dựng lại các giá trị hợp lệ được phép hiển thị, bỏ mật khẩu và tệp. Khi mất quyền, bỏ cả model cũ, dữ liệu ẩn và flash. Cho ContractException thoát khỏi giao dịch trước khi dựng lỗi. Các kết quả nghiệp vụ bị chặn cần lưu lịch sử vẫn trả DTO theo hợp đồng. Trang lỗi dùng ngữ cảnh Thymeleaf riêng với mã HTTP và thông báo cố định. Lỗi phiên bản yêu cầu đọc lại đúng đối tượng sau kiểm tra quyền. Không tự gửi lại. Lỗi multipart vượt giới hạn giữ HTTP 413.

### Kho cục bộ

Ví dụ trong .env của profile dev, dùng đường dẫn riêng bên ngoài cây mã nguồn và thư mục web. Trên Windows dùng dấu gạch chéo xuôi.

```properties
SUBMISSION_STORAGE_ROOT=D:/cpm-private/submission_storage
```

Đặt quyền hệ điều hành để chỉ tài khoản chạy ứng dụng và người quản trị được truy cập. Cả hai thư mục con phải cùng hệ tệp hỗ trợ liên kết cứng, chẳng hạn NTFS. Bean kho khởi tạo khi có thành phần cần kho, kiểm tra đường dẫn tuyệt đối, tạo và đọc lại mẫu qua liên kết cứng. Thiếu cấu hình sẽ bị từ chối khi khởi tạo kho. Không dùng thư mục làm việc làm mặc định. Với `@Profile("docker")`, bean `verifyDockerStorage` trong `StorageConfig` ép kiểm tra `SUBMISSION_STORAGE_ROOT`, `temporary/`, `submissions/` và hard-link ngay lúc khởi động ứng dụng (Công việc 09). Tách vùng tạm servlet khỏi `temporary/` của Assessment.

- Đóng luồng đầu vào và StagedFile bằng try-with-resources. Gọi `stage(input, originalFilename, declaredType)` với MIME do tầng web nhận. Thiếu MIME hoặc application/octet-stream vẫn cần xác minh nội dung. Nhận diện thêm application/x-zip-compressed cho ZIP. MIME mâu thuẫn, sai cấu trúc, tên chứa đường dẫn, tệp rỗng hay quá 20.971.520 byte trả VALIDATION_FAILED. Tổng multipart tối đa 22.020.096 byte.
- PDF dùng [PDFBox 3.0.8](https://pdfbox.apache.org/download.html) ở chế độ phân tích chặt. ZIP kiểm tra thư mục trung tâm, khả năng mở và đọc đầu mỗi mục. Không giải nén ra đĩa, không bảo đảm mọi byte, CRC hoặc độ an toàn của nội dung. Tệp không đọc được, kể cả khi cần mật khẩu để xác minh, chưa thể lưu. Chưa xác lập quy định nghiệp vụ riêng cho tệp mã hóa.
- Kiểm tra quyền trước khi tìm khóa gửi lặp. Đối chiếu hash tính từ dữ liệu thực tế và các trường nghiệp vụ của yêu cầu trước khi trả kết quả cũ. Cùng khóa khác nội dung trả DUPLICATE_REQUEST_CONFLICT. Với lượt mới, lưu tạm, khóa, đọc lại quyền, khóa gửi lặp, phiên bản, lịch và khóa chấm theo [§16.8](../contracts/CROSS_MODULE_TRANSACTIONS.md). Không dùng checksum máy khách.
- Trong giao dịch ghi, gọi `SubmissionPublication.promote(staged, request)` với cùng actor, operation, idempotency key và request hash sẽ ghi vào request_deduplications. Ghi metadata V011, tham chiếu và lịch sử trong cùng giao dịch. Chỉ báo thành công sau commit. `LocalSubmissionStorage.promote` chỉ dành cho lưu độc lập, không có callback CSDL. Chỉ mở `open(storageKey)` với khóa lấy từ metadata sau kiểm tra quyền của phiên bản. Bên gọi đóng luồng đọc.
- Vùng temporary/ giữ bằng chứng .pending và liên kết .part tới cùng dữ liệu ở submissions/ cho tới khi đối chiếu xong. Callback dùng giao dịch đọc độc lập, đối chiếu [trạng thái giao dịch PostgreSQL](https://www.postgresql.org/docs/18/functions-info.html), bản ghi yêu cầu, tham chiếu và SHA-256. Chỉ xóa đích nếu giao dịch đã hủy, không có tham chiếu và liên kết chứng minh đúng tệp. Lỗi dọn không đảo kết quả commit.
- Sau gián đoạn, xác minh đúng cặp kho và CSDL gốc trước khi gọi lại `SubmissionPublication.recover(uuid)` cho UUID lấy từ từng tệp .pending. REFERENCED giữ tệp đích, REMOVED đã dọn lượt hủy, PENDING giữ lại để đối chiếu. Nếu CSDL mất kết nối, giao dịch còn chạy, quá cũ, dấu vết thiếu hoặc sai lệch thì không nộp lại hay quét xóa theo tuổi. Không áp dụng XID từ cụm cũ lên bản phục hồi sang cụm mới. Không có tác vụ tự động quét kho. Tệp .part chưa có dấu giao dịch cần kiểm tra riêng khi không còn lượt ghi.

## Nạp CPM01

Bộ nạp chỉ hoạt động theo yêu cầu. Dùng CSDL riêng đã xác minh và thư mục tuyệt đối trống, cùng hệ tệp hỗ trợ liên kết cứng. Kiểm tra đúng đích trước khi khởi động vì Flyway chạy trước bộ nạp. Không dùng CSDL cá nhân hiện có để thử lỗi. Xem [mã mẫu và mốc T](../database/SEED_DATA.md).

1. Tạo cấu hình cục bộ từ .env.example. Cấp POSTGRES_PASSWORD và SEED_ACCOUNT_PASSWORD riêng, mật khẩu mẫu 10–72 byte UTF-8. Điền SUBMISSION_STORAGE_ROOT và SEED_REFERENCE_TIME có múi giờ, ví dụ `2026-12-29T10:00:00+07:00`. Không đưa mật khẩu vào lệnh, mã nguồn hay log.
2. Khi dựng lần đầu đặt DEMO_SEED=true và chạy `.\mvnw.cmd -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"`. Bản demo dùng Maven -Pdemo với duy nhất Spring profile docker, truyền biến qua môi trường container. Việc 09 tích hợp Compose. Profile test, prod hoặc build mặc định không nạp mẫu.
3. Xác nhận đủ 102 tài khoản, 6 lớp, 25 hồ sơ, 26 tệp trong submissions/ và seed.receipt ở gốc kho. Sau khi kiểm tra, đặt DEMO_SEED=false và khởi động lại trước khi tiếp tục phát triển. Bộ nạp không cung cấp đăng nhập thật.
4. Cùng T và cùng dữ liệu nguyên vẹn, lần nạp thứ hai chỉ đối chiếu. Khi đã sửa dữ liệu, đổi mật khẩu, đổi T hoặc dùng khác kho, không bật lại seed để cập nhật. Dựng cặp mới nếu cần dữ liệu mới. Cất giữ seed.receipt khi sao lưu. Không sửa biên nhận để ép nạp.
5. Khi có temporary/seed.pending, giữ cả liên kết .seed và tệp đích. Chỉ đối chiếu lại với đúng môi trường gốc khi đã dừng các tác vụ ghi. Nếu không xác minh được trạng thái, giữ nguyên để kiểm tra thủ công. Không xóa theo tuổi tệp. Khi đã commit nhưng việc xác nhận tệp bị gián đoạn, kiểm dữ liệu trước khi thử lại.

Vị trí JAR sau package lần lượt là target/ cho mặc định, target/dev/ cho dev và target/demo/ cho demo. Bản mặc định chỉ dùng nguồn seed trên test classpath. Dùng duy nhất một chế độ build mỗi lần.

## Ví dụ xuyên tầng và kịch bản độc lập · Công việc 08

Chạy Wrapper từ gốc dự án theo [README](../../README.md). BM02.2 đi từ MockMvc đến Form DTO, service, JPA và bảng semesters V002 trong PostgreSQL Testcontainers. Mẫu tạo, sửa, giữ liên kết lớp học phần và ghi nhật ký cùng giao dịch. Các lớp làm mẫu nằm trong src/test và được import tường minh. Xem [SemesterExampleTest](../../src/test/java/vn/edu/ptit/courseproject/academic/semester/SemesterExampleTest.java).

| Người chạy | Ca riêng | Kết quả hợp lệ | Lỗi hoặc điều kiện chặn |
| --- | --- | --- | --- |
| Nhi | AcademicConsumerTest | Đọc danh sách, định mức, mốc và ngoại lệ L01–L02 | L02 ACTIVE chưa mở, 10 suất dưới 11 nhóm tối thiểu, người sai phạm vi nhận ACCESS_DENIED |
| Vinh | RegistrationConsumerTest | Đọc chính sách L03–L04, giảng viên hợp lệ và cơ hội nộp | Căn cứ phân công cũ trả VERSION_CONFLICT khi còn quyền. Sau đóng và chỉ nhận trễ đều còn ngoại lệ thời gian |
| Huy | AssessmentConsumerTest | Đọc hồ sơ, thành viên khóa, phân công và 30/40/30 của L05 | Nhóm chưa khóa trả INVALID_STATE. Optional rỗng dùng cho hồ sơ được đọc nhưng chưa có phân công. Bên ngoài phạm vi nhận ACCESS_DENIED |

Phần Mockito ban đầu là ca M1 riêng. Các ca mới lấy dữ liệu từ test fixture. [ConsumerSeedParityTest](../../src/test/java/vn/edu/ptit/courseproject/integration/ConsumerSeedParityTest.java) nạp CPM01 vào PostgreSQL và kho tệp tạm để đối chiếu mã, quan hệ và dữ liệu lịch sử. Đồng hồ kịch bản và mốc seed ở 2026-12-29 10:00 giờ Việt Nam.

Stub được đóng gói với Maven -Pdev và đăng ký khi Spring có duy nhất profile dev. Dấu seed-dev.mode xác nhận loại bản dựng. DEMO_SEED chỉ điều khiển bộ nạp. Cấu hình dev cung cấp chín Query cho các phương thức sử dụng trong kịch bản. Phương thức ngoài mẫu báo UnsupportedOperationException. Dữ liệu giả dùng khóa âm riêng. Test cấp danh tính giả bằng CurrentUser trong context thử. Danh tính của phiên ứng dụng dùng ID dương từ máy chủ và cần nhà cung cấp thật hoặc adapter ánh xạ đã kiểm quyền trước khi chạy nghiệp vụ.

Khi tích hợp provider thật, bỏ bean stub tương ứng trong DevStubConfiguration, giữ đường gọi qua interface và chạy lại kỳ vọng. ProviderSelectionTest kiểm thiếu bean, trùng bean kể cả có @Primary, và profile sai. Kiểm thử khóa, cạnh tranh và rollback qua các module thật theo kế hoạch tích hợp. Các lệnh ghi ở Bước 3 tiếp tục được đối chiếu chữ ký và điều kiện giao dịch đã duyệt.
