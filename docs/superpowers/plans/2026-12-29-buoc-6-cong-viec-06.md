# Bước 6 · Kế hoạch công việc 06 · Spring Security, xử lý lỗi và kho bài nộp

**Đề xuất ngày 29/12/2026 · Huy thực hiện trên máy mình · Chưa triển khai**

**Mục tiêu** — Cung cấp danh tính từ phiên, chặn yêu cầu ghi sai quyền, trả lỗi tiếng Việt an toàn và lưu PDF/ZIP vào kho riêng. Việc 05 phải có thể đối chiếu tệp mẫu bằng khóa lưu trữ, số byte và SHA-256. Việc 07 và 08 dùng lại trang lỗi và cấu hình bảo vệ biểu mẫu.

**Căn cứ** — [Kế hoạch nền tảng 1.0, §3 việc 06 và §6](2026-12-28-nen-tang-dung-chung-v1.0.md), [quyết định 1A và 2B](2026-12-29-buoc-6-thuc-hien-04-10.md), [phân công 5.0](../../../REQUIREMENTS.md), [ranh giới module](../../architecture/MODULE_BOUNDARIES.md), [quy tắc kỹ thuật](../../rules/00-CORE_PRINCIPLES.md) và [chỉ mục Rule ver12](../../business/00-OVERVIEW.md). Tài liệu này chi tiết hóa năm đầu việc đã duyệt. Giữ nguyên hai bản kế hoạch trước và mọi checkbox yêu cầu.

**Kiến trúc** — Spring Security kiểm tra yêu cầu và phiên. Spring MVC nhận Form DTO và trả HTML Thymeleaf. Service của chủ chức năng kiểm tra quyền trên đối tượng. Assessment quản lý kho cục bộ và liên kết với giao dịch ghi bài nộp. Dùng [bộ phiên bản 1.1](../../../TECHNOLOGY_PROFILE.md) gồm Java 17, Spring Boot 4.2.0, Spring Security 7.2.0, Spring MVC 7.1.0, Tomcat 11.0.27 và PostgreSQL 18.7.

## 1. Phạm vi và điểm xuất phát

| Căn cứ và hiện trạng | Quyết định thực hiện |
| --- | --- |
| [Bảo mật](../../rules/domains/security-and-auth.md), [quyền §3.3 và §3.14](../../business/01-ACTORS_AND_PERMISSIONS.md), [Academic](../../business/modules/academic.md) | Huy dựng bộ lọc, CSRF, đọc danh tính và kiểm thử bằng phiên thử. Nhi sở hữu xác thực, tài khoản, mật khẩu, vòng đời phiên và kiểm tra tài khoản bị khóa. Không tạo tài khoản mặc định, API đăng nhập tạm hay quyền mới. |
| [Hợp đồng lỗi và giao dịch](../../contracts/CROSS_MODULE_TRANSACTIONS.md), [hướng dẫn backend](../../guides/BACKEND_GUIDE.md) | Có sẵn CurrentUser, ContractException, ErrorCode, ContractError và AllowedFields. Giữ 18 interface, 57 phương thức và chín mã lỗi. Không đưa Entity, Repository hoặc Service nội bộ vào shared. |
| [Quy tắc tệp](../../rules/domains/file-storage.md), [BR12–BR14, BR24](../../business/02-BUSINESS_RULES.md), [BM09](../../business/03-FUNCTIONAL_REQUIREMENTS.md), [Assessment](../../business/modules/assessment.md) | Kiểm tra tầng lưu trữ, phối hợp tệp với CSDL và HTTP thử. UC-033, UC-034, UC-049, UC-050, UC-051 và màn hình UI07 thật thuộc triển khai module. |
| [Kết quả việc 04](../../testing/2026-12-29-nen-tang-v1.0-04.md), [V011](../../../src/main/resources/db/migration/V011__create_submissions_and_feedbacks.sql) | Tái dùng 33 bảng đã có. V011 lưu original_filename, storage_key duy nhất, media_type, size_bytes và checksum_sha256. Không sửa V001–V016. Kiểm thử ghi dữ liệu dùng Testcontainers riêng. |
| [Cây thư mục](../../architecture/ARCHITECTURE_MAP.md), [cấu hình mẫu](../../../.env.example) | SUBMISSION_STORAGE_ROOT cục bộ đang trống. Test dùng thư mục tạm độc lập. Dev dùng đường dẫn tuyệt đối ngoài cây mã nguồn và web root. Docker nhận đường dẫn bên trong volume tại việc 09. Không ghi đường dẫn cá nhân vào Git. |

**Năm rủi ro cần chứng minh bằng kiểm thử**

1. Người dùng mất quyền sau khi mở form nhưng vẫn thấy nội dung qua HTML lỗi, trường ẩn, flash hoặc log. Kiểm tại 06.2–06.3.
2. Cấu hình web làm hỏng các ca khởi động Spring không có servlet hoặc vô tình tạo người dùng mặc định. Kiểm tại 06.1 và 06.6.
3. Tệp đúng 20 MiB bị chặn vì phần bao multipart hoặc tệp giả vượt qua do chỉ kiểm tên. Kiểm tại 06.4 và 06.6.
4. Hai lượt trùng tên, đường dẫn bất thường hoặc khóa trùng làm thay đổi phiên bản cũ. Kiểm tại 06.4.
5. Giao dịch chưa rõ kết quả nhưng ứng dụng dọn mất tệp đã được tham chiếu. Kiểm tại 06.5.

## 2. Vị trí mã và nguyên tắc kiểm thử

Dùng ký hiệu J, R, T của kế hoạch 1.0. J là `src/main/java/vn/edu/ptit/courseproject/`, R là `src/main/resources/`, T là `src/test/java/vn/edu/ptit/courseproject/`. Đường dẫn và tên lớp mới dưới đây là phương án kỹ thuật. Chỉ thêm lớp có trách nhiệm cụ thể. Các nhóm 06.1–06.3 và 06.4 có thể kiểm chứng độc lập. 06.5 cần 06.4 và CSDL của việc 04. 06.6 nối cả hai phần trước khi chốt biên bản.

Mỗi nhóm thực hiện theo thứ tự viết ca thất bại, xác nhận đúng nguyên nhân, triển khai tối thiểu rồi chạy lại nhóm chịu tác động. Tất cả controller thử, danh tính thử và cơ chế gây lỗi chỉ nằm trong T. Lệnh ở mục 5 chạy tại gốc project. Khi có lỗi môi trường, tách lỗi khỏi kết luận về hành vi.

### 06.1 · Cấu hình web và danh tính từ máy chủ

- [ ] Tạo `T/integration/WebSecurityTest.java` và hỗ trợ tại `T/support/security/`. Dùng chuỗi bộ lọc thật, kiểm tra khách, anonymous, principal không hợp lệ và hai phiên độc lập. Chứng minh đổi trường userId, vai trò hoặc tiêu đề HTTP không thay đổi danh tính máy chủ.
- [ ] Tạo `J/config/SecurityConfig.java` và `J/config/WebConfig.java` trong ngữ cảnh servlet. Giữ tự cấu hình Spring MVC và Thymeleaf. Chỉ cho truy cập công khai các tài nguyên cần cho UI01 theo đúng phương thức khi chúng có mặt. Không mở rộng toàn bộ static, kho, thư mục tạm hoặc đường dẫn lỗi cho truy cập trực tiếp. Cho phép render lỗi nội bộ mà không tạo vòng lặp.
- [ ] Tạo `J/shared/security/SecurityContextCurrentUser.java` triển khai [CurrentUser](../../../src/main/java/vn/edu/ptit/courseproject/shared/security/CurrentUser.java). Đề xuất principal phía máy chủ triển khai kiểu dùng chung tối thiểu `AuthenticatedUser.userId() → Long`. Chỉ lấy ID từ Authentication đã xác thực và đúng kiểu. Thiếu danh tính hợp lệ thì `userId()` trả Optional rỗng và `requireUserId()` báo ACCESS_DENIED. Không suy ID từ tên hiển thị hoặc username. Tránh phụ thuộc vào lớp nội bộ Academic.
- [ ] Không bật HTTP Basic hoặc trang đăng nhập mặc định để thay thế Academic. Kiểm tra riêng việc vô hiệu hóa người dùng tự sinh vì chỉ khai báo SecurityFilterChain chưa đủ theo [Spring Boot](https://docs.spring.io/spring-boot/reference/web/spring-security.html). Khi chưa có Academic, đóng truy cập nghiệp vụ, không tạo cách đăng nhập giả trên bản chạy chính. Kích hoạt cấu hình web theo ngữ cảnh servlet. Cấu hình bộ mã hóa mật khẩu dùng chung phải có thể sử dụng khi nạp seed không mở máy chủ web. Dùng trang lỗi an toàn cho khách ở giai đoạn chưa có UI01, tránh chuyển hướng tới trang chưa tồn tại.
- [ ] Cấu hình thời hạn không hoạt động 30 phút và cung cấp BCryptPasswordEncoder dùng chung cho việc 05 và Academic. Kiểm tra cấu hình và khả năng đối chiếu giá trị đã băm. Nhi kiểm tra 10–72 byte UTF-8 trước băm, mật khẩu tạm, tài khoản khóa và vô hiệu hóa phiên thật tại M4. Không dùng AccountSummary để giả định trạng thái đổi mật khẩu.
- [ ] Chạy WebSecurityTest, SharedTypesTest và các ca khởi động không có web nếu cấu hình Spring thay đổi. Không để phụ thuộc HttpSecurity, đường dẫn kho hoặc bean Academic chưa có làm hỏng DatabaseStartupTest và SchemaMigrationTest.

### 06.2 · CSRF và kiểm tra quyền theo đối tượng

- [ ] Trong WebSecurityTest, dùng controller và service thử với dữ liệu có thể đổi quyền giữa hai yêu cầu. Đối chiếu trường hợp hợp lệ bằng đúng danh tính và đúng một lần ghi. Với khách, thiếu hoặc sai CSRF, sai lớp, đổi ID đối tượng, giả người thao tác, hết quyền sau GET, kiểm tra số lần ghi bằng 0 và dữ liệu trước/sau giống nhau.
- [ ] Giữ CSRF cho yêu cầu thay đổi dữ liệu, kể cả upload. Biểu mẫu Thymeleaf gửi token theo cơ chế Spring. Với multipart qua JavaScript, ưu tiên token trong header theo [Spring Security](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html). Không đưa token vào URL hoặc log. Phân biệt vùng tạm do servlet quản lý với tệp đã đưa vào kho Assessment.
- [ ] Ở điểm kiểm tra phía service, dùng danh tính hiện tại và đọc lại tư cách trước khi ghi. Chỉ nhận các trường Form DTO cho phép. Thử người vừa phụ trách lớp vừa hướng dẫn mất một phạm vi, người ngoài nhóm, phân công đã thay và phiên bản cũ. Kiểm tra hành vi bằng dữ liệu thử cô lập. Các module thật sẽ đọc lại sau khóa theo §3.18.
- [ ] Ghi lại cách nối [AccountQuery](../../contracts/ACADEMIC_CONTRACTS.md), [GroupQuery và AssignmentQuery](../../contracts/REGISTRATION_CONTRACTS.md). Kiểm tra thành viên chính thức khi nộp, phân công đúng hồ sơ khi tải và phân công cuối khi xét quyền lịch sử. Không suy quyền từ tên vai trò, khóa tệp hoặc trạng thái menu. Việc 06 không triển khai thay các hợp đồng này.

### 06.3 · Lỗi chung và bảo vệ dữ liệu khi mất quyền

- [ ] Viết ca tham số hóa cho cả chín mã ở [ErrorCode](../../../src/main/java/vn/edu/ptit/courseproject/shared/exception/ErrorCode.java), lỗi binding, đường dẫn không tồn tại, lỗi không dự kiến và lỗi phát sinh trước Controller. Kiểm tra HTTP, HTML đã render, nội dung log, header và dữ liệu lưu. Cài giá trị đánh dấu riêng cho bí mật, nội dung đối tượng, tên tệp và đường dẫn để phát hiện rò rỉ.
- [ ] Tạo `J/shared/web/GlobalExceptionHandler.java` cho MVC. Dùng chung quy tắc trình bày với AuthenticationEntryPoint, AccessDeniedHandler và luồng lỗi nội bộ của servlet. Không trông chờ ControllerAdvice bắt được mọi lỗi bộ lọc. Bảo toàn HTTP status, không trả trang lỗi với 200. Không ghi phản hồi lần hai nếu phản hồi đã được gửi.
- [ ] Tạo `R/templates/error/{400,403,404,409,500}.html` độc lập với layout chưa có của việc 07. Dùng [ContractError.from](../../../src/main/java/vn/edu/ptit/courseproject/shared/web/ContractError.java) và thông báo cố định tiếng Việt. Không chuyển trực tiếp message ngoại lệ, SQL, token, stack trace, đường dẫn hoặc mô hình cũ vào trang lỗi.
- [ ] Với lỗi trường khi còn quyền, giữ đúng giá trị được phép hiển thị theo [UI_COMPONENTS](../../guides/UI_COMPONENTS.md). Không điền lại mật khẩu hoặc tệp. Khi mất quyền, dựng model sạch. Với VERSION_CONFLICT, yêu cầu tải lại đúng đối tượng nếu còn quyền, không tự gửi lại. Lỗi kỹ thuật phải thoát khỏi giao dịch trước khi chuyển thành HTML. Kết quả nghiệp vụ bị chặn nhưng cần lưu lịch sử vẫn dùng DTO theo hợp đồng.

**Ánh xạ đề xuất cho lỗi HTML chung** — Kế hoạch gốc quy định năm mẫu trang. Phân nhóm dưới đây phục vụ triển khai kỹ thuật, giữ nguyên ý nghĩa các mã Java.

| Trang | Mã và tình huống | Kỳ vọng |
| --- | --- | --- |
| 400 | VALIDATION_FAILED, dữ liệu nhập sai | Chỉ dẫn sửa, giữ trường an toàn nếu còn quyền |
| 403 | ACCESS_DENIED, CSRF không hợp lệ | Không lộ đối tượng và không ghi |
| 404 | RESOURCE_NOT_FOUND | Không phản chiếu ID hoặc đường dẫn nhạy cảm |
| 409 | INVALID_STATE, VERSION_CONFLICT, DEADLINE_VIOLATION, CAPACITY_EXCEEDED, DUPLICATE_REQUEST_CONFLICT | Hiện đúng thông báo từng mã, không tự áp dụng thao tác cho phiên bản khác |
| 500 | FILE_STORAGE_FAILED, lỗi hệ thống ngoài dự kiến | Trả thông báo an toàn, giữ căn cứ đối chiếu đã lọc |

Với lỗi vượt giới hạn do tầng HTTP trả 413, giữ 413 và dùng lại bố cục báo lỗi dữ liệu khi ứng dụng còn kiểm soát phản hồi. Kiểm chứng riêng lỗi servlet và lỗi dung lượng do adapter phát hiện. Không tạo mã hợp đồng thứ mười.

### 06.4 · Kho cục bộ và xác minh nội dung tệp

- [ ] Viết `T/assessment/submission/StorageTest.java` với @TempDir và tệp PDF/ZIP hợp lệ tự tạo để kiểm thử. Tạo mẫu chính xác từng ngưỡng byte mà cấu trúc vẫn hợp lệ. Kiểm tra đọc lại đúng từng byte, kích thước, SHA-256 và tên gốc. Không phụ thuộc seed của việc 05.
- [ ] Cấu hình qua `R/application.yml` và profile liên quan, cập nhật hướng dẫn biến `SUBMISSION_STORAGE_ROOT`. Đặt bean kho bên trong `J/assessment/submission/infrastructure/storage/`, tránh import nội bộ Assessment từ config chung vì [ContractSurfaceTest](../../../src/test/java/vn/edu/ptit/courseproject/contracts/ContractSurfaceTest.java) kiểm tra bằng jdeps. Dùng kho tạm riêng cho test web. Không tự rơi về thư mục làm việc khi biến trống. Với cấu hình chạy có lưu tệp, kiểm tra đường dẫn tuyệt đối, vị trí riêng, quyền tạo, ghi và đọc lại trước khi nhận ghi.
- [ ] Tạo `LocalSubmissionStorage.java` và bộ xác minh định dạng nội bộ. Tách `temporary/` và `submissions/` trong cùng kho. Dùng UUID ngẫu nhiên do máy chủ sinh cho từng tệp mới. Tên gốc chỉ làm siêu dữ liệu theo V011. Ghi SHA-256 dưới dạng 64 ký tự hex chữ thường. Xác minh đường dẫn thực, chặn thoát khỏi kho kể cả qua liên kết, không ghi đè khi đụng khóa. Không ánh xạ kho qua static resource handler. Dùng kênh đọc sau khi service kiểm tra quyền từng phiên bản.
- [ ] Đọc theo luồng có giới hạn, đếm byte thật và tính SHA-256 trong khi ghi tạm. Ngừng khi vượt 20.971.520 byte, xóa phần tạm của lượt đó. Đối chiếu nội dung, tên và kiểu khai báo. Chỉ lưu media_type đã xác minh là application/pdf hoặc application/zip. Không dựa riêng vào đuôi tệp, MIME do máy khách gửi hoặc vài byte đầu theo [hướng dẫn OWASP](https://cheatsheetseries.owasp.org/cheatsheets/File_Upload_Cheat_Sheet.html).
- [ ] **Phương án xác minh** — Với ZIP, dùng java.util.zip.ZipFile kiểm tra cấu trúc thư mục trung tâm và khả năng đọc, không bung ra đĩa hay giải nén không giới hạn. Với PDF, đề xuất bộ phân tích Apache PDFBox 3.x. [Apache công bố bản 3.0.8](https://pdfbox.apache.org/download.html) tại lúc khảo sát. Trước khi sửa pom.xml, đối chiếu BOM, cảnh báo bảo mật, bản tương thích và cây phụ thuộc. Không dùng commons-compress đang chỉ có ở phạm vi test làm phụ thuộc ngầm. Ghi giới hạn phát hiện tệp hỏng, không coi kiểm tra định dạng là quét mã độc. Nếu gặp tài liệu bảo vệ bằng mật khẩu hoặc trường hợp hợp lệ mà thư viện không đọc được, tách quyết định về việc chấp nhận khỏi lỗi kỹ thuật và đối chiếu Rule trước khi đặt điều kiện mới.
- [ ] Thử 0 byte, tệp tối đa trừ một byte, đúng tối đa, vượt một byte cho cả hai loại. Thử dữ liệu giả đuôi, MIME sai, chỉ có chữ ký, nội dung cắt ngang, tên tiếng Việt, tên trùng, thành phần đường dẫn, tên vượt cột 255 ký tự, khóa trùng, đọc tệp thiếu, lỗi luồng giữa chừng và kho mất quyền ghi. Không tự cắt mất tên gốc hoặc làm thay đổi bản cũ. Mô phỏng lỗi I/O có kiểm soát khi quyền Windows khiến phép thử chỉ đọc không đáng tin cậy.

**Điểm nối nội bộ đề xuất cho Assessment** — Các chữ ký sau chỉ phục vụ lưu trữ. Không mở thêm API web hay hợp đồng liên module.

| Thao tác dự kiến | Kết quả và trách nhiệm |
| --- | --- |
| `stage(InputStream source, String originalFilename) → StagedFile` | Lượt tạm riêng đã kiểm tra, có định danh nội bộ và metadata. Đóng luồng đúng trách nhiệm, dọn tệp tạm nếu thất bại. |
| `promote(StagedFile staged) → StoredFile` | Chuyển sang khóa duy nhất, không ghi đè. Trả storageKey, originalFilename, mediaType, sizeBytes và checksumSha256. Chỉ trả khi tệp đích sẵn sàng. |
| `open(String storageKey) → InputStream` | Chỉ đọc khóa hợp lệ từ metadata đã được kiểm quyền. Bên gọi đóng luồng. Không nhận đường dẫn từ yêu cầu HTTP. |
| `discard(StagedFile staged) → void` | Chỉ dọn lượt tạm do thao tác sở hữu, an toàn khi gọi lặp. Tệp đã chuyển sang kho chính tuân theo 06.5. |

### 06.5 · Lỗi một phần giữa PostgreSQL và kho tệp

- [ ] Tạo `T/integration/StorageTransactionTest.java` dùng PostgresTestContainer, Flyway V001–V016, thư mục tạm và giao dịch thật. Tái sử dụng phần dữ liệu phù hợp của [fixture ràng buộc](../../../src/test/resources/schema/constraints.sql) hoặc fixture tối thiểu riêng. Giữ đường khởi động với Asia/Ho_Chi_Minh. Kiểm thử chỉ dùng schema đã được Flyway tạo trong container riêng và không khởi động bộ nạp seed. Không ghi vào cpm-dev. Service điều phối thử nằm trong T. Phần dọn và kiểm tra tham chiếu thuộc Assessment.
- [ ] Kiểm chứng thứ tự §16.8 bằng bộ điều phối thử. Sau khi kiểm tra quyền, đối chiếu khóa gửi lặp trước phiên bản dự kiến. Trùng hợp lệ trả kết quả cũ, cùng khóa khác nội dung báo DUPLICATE_REQUEST_CONFLICT. Với lượt mới, ghi tạm, đọc lại điều kiện trong giao dịch, chuẩn bị tệp đích rồi ghi metadata và tham chiếu. Không xác nhận thành công trước commit. Thử lỗi tại từng điểm và đối chiếu bằng kết nối độc lập sau giao dịch.
- [ ] Phân biệt ba kết quả theo [TransactionSynchronization](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/transaction/support/TransactionSynchronization.html). Callback chỉ dọn tệp do chính lượt thử tạo. Sau rollback xác định, kiểm tra lại tham chiếu bằng giao dịch đọc độc lập trước khi dọn. Nếu không xác minh được hoặc còn lượt ghi đang xử lý, giữ lại để đối chiếu. Không quét xóa theo tuổi tệp.
- [ ] Mô phỏng mất phản hồi commit cho hai trường hợp CSDL đã ghi và chưa ghi, cùng trường hợp chưa thể truy vấn. Ghi rõ đây là mô phỏng trạng thái chưa biết trên dữ liệu PostgreSQL thật. Kiểm tra khóa yêu cầu, bản ghi submissions, khóa lưu trữ và checksum trước quyết định. Tách lỗi dọn khỏi kết quả giao dịch đã commit. Khi dọn thất bại phải còn dấu vết vận hành an toàn cho phục hồi.

| Tình huống thử | CSDL và tệp sau xử lý |
| --- | --- |
| Lỗi đọc, kiểm tra định dạng hoặc chuyển tệp | Không có phiên bản mới hợp lệ, dọn tạm của lượt lỗi, bản cũ còn nguyên |
| Tệp đã chuyển, ghi CSDL thất bại | Rollback các dòng cùng lượt, chỉ dọn nếu xác nhận không còn tham chiếu |
| Thành công hoặc trả lời bị mất sau commit | Giữ tệp và đúng một bộ metadata, có thể đối chiếu lại bằng khóa yêu cầu |
| Commit chưa rõ, CSDL chưa truy cập được | Không báo thành công, không tự nộp lại, không xóa tệp |
| Tệp đã có tham chiếu hoặc thuộc lượt khác | Không được dọn dù có lỗi ở yêu cầu hiện tại |

### 06.6 · Kiểm tra qua HTTP thật và hồi quy

- [ ] Tạo `T/integration/MultipartUploadTest.java` dùng Tomcat nhúng trên cổng ngẫu nhiên và HTTP client. Chỉ đăng ký điểm nhận thử trong cấu hình test. Dùng phiên thử và CSRF do máy chủ cấp. [MockMvc không phân tích thân multipart thực](https://docs.spring.io/spring-framework/reference/testing/mockmvc/hamcrest/requests.html), nên kiểm tra này bổ sung cho WebSecurityTest.
- [ ] Đề xuất `spring.servlet.multipart.max-file-size=20971520B` và `spring.servlet.multipart.max-request-size=22020096B` để chừa 1 MiB cho phần bao và trường BM09. Mức thứ hai là cấu hình kỹ thuật cần đo lại, không thay đổi giới hạn từng tệp. Thử với tên, mô tả và đường dẫn dài hợp lệ, multipart boundary thực, CSRF, tệp đúng giới hạn và vượt 1 byte. Kiểm tra ứng dụng không trả 500 cho lỗi dung lượng, không ghi dữ liệu khi bị từ chối. Kiểm tra cả tệp tạm của servlet sau khi yêu cầu kết thúc.
- [ ] Chạy lại các nhóm chịu tác động theo mục 5. Kiểm tra log khởi động không sinh tài khoản thử, kho không truy cập được bằng URL kể cả có phiên, trạng thái 400/403/404/409/500 có nhãn tiếng Việt và không lộ dữ liệu. Đối chiếu trang lỗi khi không có layout của việc 07 và chưa có login của việc 08.

## 3. Truy vết nghiệm thu

| Căn cứ | Bằng chứng cần có ở việc 06 | Kiểm tra tiếp khi tích hợp |
| --- | --- | --- |
| NFR01, NFR08, AT01, AT17 | Danh tính, CSRF, cấu hình phiên, BCrypt, log đã lọc | Academic thật, mật khẩu 9/10/72/73 byte, đổi mật khẩu tạm, hết phiên và khóa tài khoản đang sử dụng |
| NFR05, AT12, AT13 | Phản hồi không chứa dữ liệu sau khi mất quyền, xung đột phiên bản | Việc 07 thử bàn phím và layout. Việc 08 kiểm tra BM01, BM02.2. M4 thử biểu mẫu thật và quyền kiêm nhiệm |
| NFR02, BR13, AT08 | Tệp hợp lệ, giới hạn, khóa, định dạng, kho riêng, lưu và đọc qua kiểm thử | UI07 thật, quyền tải từng phiên bản, GVHD cuối cùng và tài khoản mất quyền |
| NFR03, AT07, AT09, AT14 | Ràng buộc lưu một phần, trạng thái sau lỗi, đối chiếu gửi lặp ở mức thành phần | Chạy đồng thời hai lượt nộp, gia hạn, đóng nhận, khóa chấm và chuyển trạng thái qua các module thật |
| NFR06–07, AT16 | Khóa, kích thước, SHA-256 và quy ước vị trí kho | Việc 05 kiểm tra seed lặp, 09 kiểm tra volume, 10 phục hồi đồng bộ. M4 tải lại đúng tệp qua tài khoản thật |

Dùng [ma trận AT](../../testing/ACCEPTANCE_MATRIX.md), [ca của Huy](../../testing/assessment.md) và [hướng dẫn kiểm thử](../../testing/TESTING_GUIDE.md). Không kết luận đạt toàn bộ nhóm AT chỉ từ kiểm thử hạ tầng.

## 4. Phụ thuộc và đầu ra trước khi chuyển sang việc 05

- [ ] Cập nhật [BACKEND_GUIDE](../../guides/BACKEND_GUIDE.md) về danh tính, CSRF, phân quyền theo đối tượng, xử lý lỗi, cách cấu hình kho và phân biệt tạm với chính thức. Bổ sung ví dụ cho cấu hình máy cá nhân mà không lưu bí mật.
- [ ] Ghi quy ước cho [SEED_DATA](../../database/SEED_DATA.md). Việc 05 dùng khóa mẫu ổn định, đối chiếu metadata V011 và checksum tệp trước khi nạp lại. Không đưa stub, seed hoặc controller thử vào gói chính thức. Kiểm tra ranh giới jdeps khi thiết kế bộ nạp, không import lớp lưu trữ nội bộ từ module khác.
- [ ] Lập `docs/testing/<ngày>-nen-tang-v1.0-06.md` sau khi chạy. Ghi máy, phiên bản, profile, nhóm test, lỗi ban đầu, bằng chứng đã lọc, số ca đạt/lỗi/bỏ qua, giới hạn mô phỏng và việc chờ M4. Ghi riêng kết quả trên máy Huy. Chưa yêu cầu Vinh hoặc Nhi chạy trước bàn giao.

## 5. Lệnh kiểm tra dự kiến

Chọn từng nhóm khi có thay đổi liên quan. Không thực hiện lặp nếu kết quả trước còn hiệu lực. Nếu thêm bộ phân tích PDF, kiểm tra cây dependency và phiên bản thực trong phạm vi việc 06.

```powershell
.\mvnw.cmd -B -ntp "-Dtest=WebSecurityTest,SharedTypesTest" test
.\mvnw.cmd -B -ntp "-Dtest=StorageTest" test
.\mvnw.cmd -B -ntp "-Dtest=StorageTransactionTest,MultipartUploadTest" test
.\mvnw.cmd -B -ntp "-Dtest=ContractSurfaceTest,DatabaseStartupTest,SchemaMigrationTest" test
```

Nếu thay đổi ảnh hưởng ràng buộc hoặc vòng đời CSDL, chạy thêm SchemaConstraintTest. Chỉ chạy toàn bộ phần nền tại M3 theo quyết định đã duyệt. Đối chiếu báo cáo Surefire, kiểm tra mỗi lớp được thu nhận, ghi rõ các ca chưa chạy.

**Điều kiện hoàn thành** — Cả năm đầu việc ở §3 việc 06 bản 1.0 có bằng chứng, HTTP thật chấp nhận tệp đúng ngưỡng, yêu cầu bị chặn không ghi dữ liệu, lỗi không lộ dữ liệu đã mất quyền, lỗi lưu không làm mất bản cũ và trạng thái commit chưa rõ không gây xóa nhầm. Không thay đổi migration hoặc giao diện hợp đồng đã chốt. Khi đạt các điều kiện này, có thể chuyển sang việc 05 trên máy Huy.
