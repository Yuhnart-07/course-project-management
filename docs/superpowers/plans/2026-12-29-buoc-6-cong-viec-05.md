# Bước 6 · Công việc 05 · Dữ liệu mẫu và bộ nạp seed cho ba module

**Bản đề xuất 1 ngày 29/12/2026 · Chưa triển khai.** Huy phụ trách thực hiện. Khi được duyệt, dùng quy trình executing-plans theo từng nhóm dưới đây, giữ bản duyệt và theo dõi kết quả trong biên bản riêng.

**Mục tiêu** — Dựng được cùng bộ sáu lớp ở một thời điểm T trên PostgreSQL và kho tệp riêng, để cả ba thành viên có thể chạy các kịch bản M2 mà không ghi đè dữ liệu khi khởi động lại.

**Căn cứ** — [Kế hoạch 1.0, §3 việc 05, §4–6](2026-12-28-nen-tang-dung-chung-v1.0.md), [điều phối 04–10, §1, §5, §7–8](2026-12-29-buoc-6-thuc-hien-04-10.md), [SEED_DATA](../../database/SEED_DATA.md), [phân công 5.0](../../../REQUIREMENTS.md), [kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md), [ranh giới module](../../architecture/MODULE_BOUNDARIES.md), [hồ sơ công nghệ](../../../TECHNOLOGY_PROFILE.md), [chỉ mục Rule](../../rules/00-CORE_PRINCIPLES.md) và [chỉ mục nghiệp vụ](../../business/00-OVERVIEW.md).

**Phương án B đã chọn** — Huy làm cả ba phần dữ liệu theo quyết định 1A. Giữ quyền sở hữu nghiệp vụ của từng module. Thứ tự còn lại là 05 → 07 → 08 → kiểm chứng M2 trên máy Huy → 09 → phần chuẩn bị và kiểm thử của Huy ở 10 → gửi bộ nền cho Vinh và Nhi. Sau đó mới thu minh chứng từng máy cho M1, M2 và xác nhận M3 toàn nhóm. Không gửi dự án sau 05 hoặc sau lần kiểm tra M2 nội bộ.

## 1. Hiện trạng và giới hạn

- [Việc 04](../../testing/2026-12-29-nen-tang-v1.0-04.md) đã tạo 33 bảng qua V001–V016. [Việc 06](../../testing/2026-12-29-nen-tang-v1.0-06.md) có 45 ca đạt, gồm BCrypt không cần servlet và kho PDF/ZIP. Đây là bằng chứng nền, chưa chứng minh seed. Trước khi ghi phải kiểm tra lại đích và trạng thái thực tế.
- Đã kiểm tra [pom.xml](../../../pom.xml), [cấu hình](../../../src/main/resources/application.yml) và [.env.example](../../../.env.example). Hiện chỉ có src/main và src/test. Chưa có nguồn dev, profile Maven cho seed hay bộ nạp. Dùng Java 17, Spring Boot 4.2.0, PostgreSQL 18.7, Flyway, JDBC, Spring Transaction, JUnit, Testcontainers và PDFBox 3.0.8 hiện có.
- Giữ `spring.sql.init.mode=never`, Hibernate validate, 16 migration, 18 interface, 57 phương thức và chín mã lỗi. Không thêm bảng lâu dài, API web, quyền, trạng thái hoặc seed vào migration. [Fixture ràng buộc](../../../src/test/resources/schema/constraints.sql) chỉ kiểm ràng buộc, các tệp và lịch sử trong đó không đủ làm dữ liệu demo.
- Dùng [quy tắc bảo mật](../../rules/domains/security-and-auth.md), [tệp](../../rules/domains/file-storage.md), [CSDL](../../rules/domains/database-design.md), [giao dịch](../../rules/domains/transaction-and-concurrency.md), [tích hợp](../../rules/domains/module-integration.md), [môi trường](../../rules/domains/devops-deployment.md), [kiểm thử](../../rules/domains/testing-and-quality.md) và [hợp đồng giao dịch](../../contracts/CROSS_MODULE_TRANSACTIONS.md). Đối chiếu [quyền](../../business/01-ACTORS_AND_PERMISSIONS.md), [BR01–25](../../business/02-BUSINESS_RULES.md), [luồng §3](../../business/06-BUSINESS_FLOWS.md), [trạng thái](../../business/05-STATE_MACHINES.md) và [ngoại lệ](../../business/07-BUSINESS_EXCEPTIONS.md) trước khi chọn dữ liệu. Khi schema cho phép nhiều hơn Rule, kiểm thêm bằng truy vấn độc lập.

### Năm rủi ro phải kiểm chứng

| Rủi ro | Kiểm tra bắt buộc |
| --- | --- |
| Chạy nhầm môi trường hoặc JAR chứa seed từ lần build trước | 05.1 và 05.7 kiểm build mặc định, dev, demo, prod và đổi profile liên tiếp |
| T trôi, lặp lại đổi mật khẩu, khóa hoặc lịch sử | 05.2 và 05.6 so dữ liệu hai lượt, T khác, xung đột và hai tiến trình |
| Đủ tổng số nhưng sai quan hệ, quyền hoặc lịch | 05.3–05.5 kiểm từng lớp, từng phiên bản và từng cặp trạng thái |
| Mất tệp, nhầm kho, rollback hoặc mất phản hồi sau commit | 05.4 và 05.6 kiểm UUID, byte, hash, tham chiếu và chủ sở hữu trước khi dọn |
| Trộn các nhánh QĐ01–03 làm sai kịch bản của thành viên khác | 05.7 cô lập 18 biến thể, đối chiếu lại bộ gốc |

## 2. Bộ dữ liệu đề xuất

Các tổng, trạng thái lớp và số nhóm lấy từ SEED_DATA. Cách chia sinh viên, đề tài, trạng thái từng nhóm và khoảng thời gian dưới đây là lựa chọn kỹ thuật cho dữ liệu giả lập. Mã 01–06 là mã tra cứu ổn định, không giả định ID vật lý 1–6.

| Lớp | Trạng thái | Sinh viên thuộc diện | Nhóm / hồ sơ | Đề tài | Tình huống tại T |
| --- | --- | ---: | ---: | ---: | --- |
| 01 | PREPARING | 10 | 0 | 2 | Chưa mở, chưa khóa. Có dữ liệu để Nhi hoàn thiện cấu hình |
| 02 | ACTIVE | 32 | 0 | 4 | Kích hoạt khi đủ người hướng dẫn, sau đó mất năng lực. Đến lịch bị chặn, quá hạn lần đầu, chưa mở thực tế, có một REGISTRATION_NOT_OPENED còn mở |
| 03 | ACTIVE | 14 | 5 | 7 | Còn thời gian gửi lần đầu. Hai DRAFT có 1 và 2 người, ba SUBMITTED có 3 người mỗi nhóm. Hai sinh viên ngoài nhóm gồm một người đã rời nhóm nháp |
| 04 | ACTIVE | 15 | 6 | 9 | Ba nhóm 2 và ba nhóm 3 người. Một SUBMITTED sau gửi lại, một REVISION_REQUIRED, một REJECTED, hai APPROVED, một IN_PROGRESS |
| 05 | ACTIVE | 20 | 8 | 10 | Bốn nhóm 2 và bốn nhóm 3 người. Hai IN_PROGRESS, một FINAL_SUBMITTED, hai GRADING, hai GRADED và một COMPLETED |
| 06 | CLOSED | 19 | 6 | 8 | Sáu nhóm 3 người. Năm COMPLETED, một NOT_COMPLETED do thiếu bài đủ điều kiện. Một sinh viên được xác nhận chưa tham gia |

**Đối chiếu số lượng.** 2 ADMIN + 10 LECTURER + 90 STUDENT = 102 users và 102 accounts, 90 student_profiles. Đề xuất các dải SV01–10, SV11–42, SV43–56, SV57–71, SV71–90, SV01–19 theo thứ tự lớp. Có 110 lượt học, 90 người phân biệt. SV71 ở hai môn khác nhau, lớp 06 thuộc học kỳ trước. Dùng 2 học kỳ, 3 môn, 6 lớp. Tổng 40 topics, 25 student_groups, 25 projects, đủ 11 trạng thái hồ sơ. Đếm registrations theo lần gửi bất biến, không ép bằng 25. Hai hồ sơ nháp chưa gửi, ít nhất một hồ sơ gửi lại. Mỗi đề tài tự đề xuất chỉ thuộc nhóm đề xuất.

**Lịch và tải.** Chọn `SEED_REFERENCE_TIME` ISO 8601 có offset, chuẩn hóa đến độ chính xác PostgreSQL, quy đổi ngày theo Asia/Ho_Chi_Minh. Ghi T chung của bộ vào hướng dẫn khi chuẩn bị chạy. Không dùng now() riêng trong từng tệp, không sửa đồng hồ ứng dụng. Khi T khác thời gian chạy, kiểm kịch bản bằng Clock.fixed trong test và mô tả cửa sổ demo. Đổi kỳ demo bằng cặp CSDL và kho mới.

- Sĩ số 2–3, thời lượng gửi lại 48 giờ. Kiểm tra khả năng chia nhóm với R còn lại theo §3.5. Lớp 02 cần 11–16 nhóm. Hai giảng viên đủ 20 suất khi kích hoạt, còn một người 10 suất tại lần mở bị chặn. Giữ người phụ trách hợp lệ. Không tạo nhóm, hồ sơ hoặc xác nhận chưa tham gia ở lớp này. Lớp 03–06 đủ năng lực khi mở. Tính tải hiện tại theo đúng bốn trạng thái §3.9, tối đa 10 mỗi giảng viên mỗi lớp.
- Dùng thứ tự mở < hạn lần đầu ≤ hạn gửi lại ≤ hạn xét duyệt < hạn tiến độ ≤ hạn cuối kỳ. Từng mốc mở ≤ hạn ≤ đóng, đóng tiến độ ≤ đóng cuối kỳ. Lớp 03–04 phải còn thời gian cho các ca ở bảng. Quyết định sửa/từ chối có lý do, thông báo và đủ thời lượng tính từ thông báo. Hạn riêng có căn cứ và lịch sử. Chọn ví dụ trả lại ở lớp 05 gồm một GRADING đã trả chưa chốt lại và một GRADED đã chốt lần hai. Hồ sơ COMPLETED của lớp này công bố theo lần chốt mới nhất.
- Ví dụ lớp 05 lấy T làm gốc. Đặt hạn xét duyệt T−35 ngày, hạn và đóng tiến độ T−24 và T−22, mở cuối kỳ T−18, hạn T−10, đóng T−8. Trước khi hết hạn cấp riêng cho hai nhóm đang thực hiện tới T+2, đóng T+4 trong kế hoạch lớp. Một nhóm khác đã nộp cuối kỳ chưa bắt đầu chấm. Các nhóm chấm lấy phiên bản hợp lệ mới nhất sau khi qua giờ đóng của chính nhóm. Giữ nguyên phân loại các bản cũ khi có gia hạn. Lớp 06 mọi sự kiện kết thúc trước T.

## 3. Thiết kế và thứ tự triển khai

Ký hiệu D = `src/dev/`, S = `D/java/vn/edu/ptit/courseproject/support/seed/`, R = `D/resources/db/seed/`, TJava = `src/test/java/vn/edu/ptit/courseproject/`. T riêng lẻ luôn là thời điểm tham chiếu. Mỗi nhóm viết test trước, chạy xác nhận thất bại đúng nguyên nhân, bổ sung mã rồi kiểm lại nhóm chịu tác động. Các lệnh ở §4 là dự kiến.

### 05.1 · Cô lập bộ nạp theo môi trường

- [ ] Viết `TJava/integration/SeedModeTest.java` cho ma trận dưới. Xác nhận cấu hình tắt không yêu cầu mật khẩu, thư mục, kết nối kho hay tạo dữ liệu. Khi bật nhưng cấu hình thiếu, dừng trước khi ghi seed.
- [ ] Sửa pom.xml để Maven dev nhận D/java và D/resources. Demo chỉ đưa support/seed và db/seed vào bản demo, không kèm stubs, templates/examples hay tài nguyên thử. Đề xuất dùng thư mục nguồn được lọc theo danh sách cho phép. Build mặc định chỉ thêm phần seed vào **test classpath** ở pha test, bảo đảm `verify` ở M3 thực sự chạy SeedDataTest. Tránh biên dịch trùng khi có dev/demo. Cô lập đầu ra từng build hoặc loại tệp sót bằng danh sách đóng gói và kiểm JAR. Giữ phép kiểm jdeps của [ContractSurfaceTest](../../../src/test/java/vn/edu/ptit/courseproject/contracts/ContractSurfaceTest.java) đúng thư mục bytecode thực.
- [ ] Tạo `S/DemoSeedLoader.java` dạng ApplicationRunner sau Flyway, nhận `S/SeedSettings.java` từ môi trường. Chỉ khởi tạo khi đúng chế độ, không phụ thuộc HttpSecurity hoặc máy chủ web. Kiểm đúng datasource, public và lịch sử V001–V016 đủ, thành công, không pending hoặc sai checksum trước khi nạp. Không nạp trong test thông thường khi biến môi trường máy cá nhân vô tình được đặt.

| Build và môi trường | Kết quả dự kiến |
| --- | --- |
| Mặc định, prod, profile mâu thuẫn hoặc thiếu profile thích hợp | Không nạp, prod không chứa mã hay tài nguyên seed. Từ chối yêu cầu bật sai môi trường |
| Maven dev + Spring dev | Đề xuất chỉ nạp khi chọn rõ `DEMO_SEED=true` cho lần dựng dữ liệu. Giữ mặc định false của .env.example để khởi động dev hằng ngày an toàn |
| Bản demo + Spring docker | Cần chọn bản demo lúc build và DEMO_SEED=true lúc chạy. Tắt cờ thì không ghi |
| Test | Testcontainers và @TempDir riêng, chỉ kích hoạt ở ca thử có chủ đích |

### 05.2 · Định danh bộ và nạp có kiểm soát

- [ ] Tạo `TJava/integration/SeedDataTest.java` trên [PostgresTestContainer](../../../src/test/java/vn/edu/ptit/courseproject/support/containers/PostgresTestContainer.java), cùng cách khởi động và múi giờ việc 04. Kiểm tra danh sách cố định đúng 13 SQL, thứ tự 01–13, thiếu tệp bất kỳ phải dừng trước ghi.
- [ ] Tạo `R/manifest.json` có phiên bản bộ, mã logic, danh mục SQL và tệp đính kèm. `S/SeedPlan.java` đọc tài nguyên classpath dạng stream, kể cả trong JAR. Nhận T từ biến môi trường. Tạo dấu nhận biết bộ bằng phiên bản, T và checksum danh mục. Không đưa mật khẩu vào dấu nhận biết.
- [ ] `S/SeedImporter.java` điều phối bằng TransactionTemplate và JDBC cùng một kết nối cho 13 tệp. Dùng tham số ràng buộc cho T và giá trị BCrypt. Tạo ánh xạ mã mẫu → ID bằng bảng tạm phiên ON COMMIT DROP, lấy khóa sinh tự động qua RETURNING, không giả định chuỗi ID liên tục, không đặt lại sequence. Mã ổn định như username, mã lớp, tên nhóm trong lớp và số phiên bản cho phép tra lại các quan hệ.
- [ ] Dùng khóa giao dịch PostgreSQL chung cho bộ nạp trước khi phân loại đích. Lần đầu chỉ ghi khi 33 bảng nghiệp vụ trống và kho mẫu mới đã kiểm tra. Nếu đã có bộ, so dấu nhận biết trong biên nhận riêng của kho với mốc dữ liệu neo trong CSDL, mã tự nhiên, lịch sử và metadata. Ví dụ quy định created_at của học kỳ mẫu đầu là T−365 ngày và tra lại theo code. Cùng bộ đã khớp thì kết thúc không ghi. Khác T, trùng một phần, thiếu biên nhận, thay đổi khó xác định hoặc có dữ liệu cá nhân trước lần nạp đầu thì báo rõ sai lệch và giữ nguyên. Không truncate, xóa, upsert đè, chèn bù tự động hoặc dùng ON CONFLICT DO NOTHING để che sai lệch.

### 05.3 · Học vụ, đăng ký và phân công

- [ ] Viết các truy vấn kiểm độc lập trong `src/test/resources/seed/academic.sql` và `registration.sql`. Từ SeedDataTest so tổng theo vai trò, lớp, nhóm và trạng thái ở §2, kiểm mọi truy vấn tìm vi phạm trả 0 dòng. Dùng bộ thử sai một quan hệ mà FK vẫn cho phép để chứng minh truy vấn phát hiện được.
- [ ] Tạo tám tệp dưới R theo bảng. Tên tệp và thứ tự giữ đúng SEED_DATA. Huy chuẩn bị toàn bộ dữ liệu. Cột module xác định trách nhiệm nghiệp vụ sau bàn giao.

| Tệp | Module | Bảng và phép kiểm riêng |
| --- | --- | --- |
| 01_accounts.sql | [Academic](../../business/modules/academic.md) | users, accounts, student_profiles. Tên và email giả, có tài khoản hoạt động dùng được mỗi vai trò, tài khoản tạm và bị khóa riêng. SEED_ACCOUNT_PASSWORD 10–72 byte UTF-8, dùng PasswordEncoder việc 06 cho từng tài khoản, chỉ lưu BCrypt. Thử 9/10/72/73 byte kể cả tiếng Việt, đối chiếu matches. Không ghi mật khẩu vào SQL, log, tham số dòng lệnh hay biên bản |
| 02_semesters_and_courses.sql | Academic | semesters, courses. Mã duy nhất, ngày đầu < ngày cuối, học kỳ bao lịch lớp tương ứng |
| 03_classes_and_lecturers.sql | Academic | course_classes, class_lecturers, coordinator_assignments. Một người phụ trách hiệu lực khi cần, có lịch sử thay và ca kiêm nhiệm còn quyền hướng dẫn. Lớp 01–02 chưa khóa, 03–06 có mốc mở thực tế và khóa đồng thời |
| 04_students_and_enrollments.sql | [Registration](../../business/modules/registration.md) | class_students. Đúng lớp, đúng tư cách, phân biệt chưa lập nhóm, đã rời và đã đối chiếu. Lớp 06 có đúng một người chưa tham gia đủ lý do, người và thời điểm |
| 05_rubric_criteria.sql | Academic | rubric_criteria. Mỗi lớp đủ PROGRESS, PRODUCT, REPORT. Năm lớp 20/50/30, riêng lớp 05 dùng 30/40/30, tổng 100 |
| 06_groups_and_invitations.sql | Registration | student_groups, group_members, group_invitations. Một trưởng nhóm thuộc nhóm, một tư cách hiệu lực mỗi người trong lớp. Có lịch sử rời nhóm và đủ PENDING, ACCEPTED, DECLINED, CANCELLED, EXPIRED. Lời mời chờ chỉ ở nhóm nháp còn chỗ và còn hạn |
| 07_topics_and_registrations.sql | Registration | topics, projects, registrations, review_decisions, registration_extensions, topic_approvals. Có CATALOG và PROPOSED. Kiểm chủ đề xuất, lần gửi hiện hành, bản sao bất biến, lịch sử sửa và gửi lại, khóa nhóm khi gửi đầu, căn cứ hạn và tối đa một duyệt mỗi đề tài |
| 08_supervisor_assignments.sql | Registration | supervisor_assignments. Phân công đúng lớp sau duyệt, có người đã thay, người hiện tại và GVHD cuối khi hồ sơ kết thúc. Giữ bản cũ, lý do, thời điểm bàn giao, không chồng hiệu lực, kết thúc khi hồ sơ kết thúc |

- [ ] So dữ liệu phục vụ Nhi ở 01–02 và Vinh ở 03–04 với §5 kế hoạch 1.0. Định danh rõ người ngoài lớp, giảng viên không đủ điều kiện, thời điểm trước và sau thay đổi. Không cài đặt thay AccountQuery, GroupQuery hoặc AssignmentQuery trong bộ nạp.

### 05.4 · Kho PDF/ZIP và lịch nộp

- [ ] Tạo `TJava/integration/SeedStorageTest.java` cho thiếu nguồn, sai hash, sai byte, MIME mâu thuẫn, trùng UUID, đường dẫn thoát kho, kho không hỗ trợ liên kết cứng, mất đích sau nạp và cùng khóa nhưng nội dung khác. Mỗi ca phải giữ nguyên dữ liệu đã có.
- [ ] Chuẩn bị tệp PDF và ZIP giả lập hợp lệ tại `R/files/`, giữ byte cố định. Trong manifest ghi mã hồ sơ, mốc, version_no, UUID do công cụ chuẩn bị mẫu sinh một lần cho từng phiên bản, tên gốc, MIME đã xác minh, kích thước và SHA-256 chữ thường 64 ký tự. Không tái tạo tệp theo giờ chạy. Không dùng tên thư mục submissions trong nguồn vì bị loại khi đóng gói Docker.
- [ ] Tạo `S/SeedFileStore.java` chỉ ở dev/demo. Đối chiếu quy ước [việc 06](../../guides/BACKEND_GUIDE.md#kho-cục-bộ). Kho ngoài mã nguồn và web, đúng SUBMISSION_STORAGE_ROOT, kiểm đường dẫn thực, quyền đọc/ghi, cùng hệ tệp và không đi qua liên kết ngoài kho. Dùng PDFBox và ZipFile kiểm cấu trúc, giới hạn 1–20.971.520 byte. Đối chiếu toàn bộ nguồn trước khi ghi nghiệp vụ. Tệp mới đi qua temporary/ và tạo đích submissions/ theo UUID, không thay thế đích cũ. Thử đọc bằng LocalSubmissionStorage.open trong mã kiểm thử sau nạp.
- [ ] Không đưa UUID do bên gọi chọn vào API upload. [LocalSubmissionStorage](../../../src/main/java/vn/edu/ptit/courseproject/assessment/submission/infrastructure/storage/LocalSubmissionStorage.java) sinh UUID mới, [SubmissionPublication](../../../src/main/java/vn/edu/ptit/courseproject/assessment/submission/infrastructure/storage/SubmissionPublication.java) xác minh giao dịch từng yêu cầu. Bộ nạp có danh mục cố định, chỉ dùng trong nguồn phát triển và không import lớp nội bộ Assessment. Kiểm cùng mẫu hợp lệ và mẫu lỗi ở hai phía để phát hiện lệch quy tắc.

| Tệp | Module | Bảng và phép kiểm riêng |
| --- | --- | --- |
| 09_milestones.sql | [Assessment](../../business/modules/assessment.md) | milestones, milestone_extensions. Ít nhất một PROGRESS và đúng một FINAL mỗi lớp. ON_TIME khác LATE_WINDOW, kiểm lịch trước/sau, gia hạn lớp và riêng, quyền đã cấp và hạn đóng dùng để chấm |
| 10_submissions_and_feedbacks.sql | Assessment | submissions, feedbacks, request_deduplications. Có tiến độ và cuối kỳ, PDF và ZIP, nhiều phiên bản cùng mốc, đúng hạn và trễ. Kiểm thành viên chính thức, phạm vi GVHD khi phản hồi, thời điểm, lịch lưu tại lần nộp, phân loại, khóa gửi lặp và resource_id đúng phiên bản. Không biến checksum tệp thành quy định hash nghiệp vụ chung |

- [ ] Đặt tệp sẵn sàng trước khi ghi metadata 10. JOIN từng submission với danh mục và tệp thật, kiểm khóa duy nhất, tên gốc ≤255 ký tự, loại, byte và hash. Không liên kết lần nộp với phiên bản hoặc nhóm khác. Kiểm quyền theo dữ liệu sau thay GVHD, không tuyên bố đã kiểm quyền tải HTTP thật.

### 05.5 · Điểm, ngoại lệ và lịch sử ba module

- [ ] Viết `src/test/resources/seed/assessment.sql` và `history.sql` trả các vi phạm, gọi từ SeedDataTest. Tra [V011–V016](../../../src/main/resources/db/migration/) và [từ điển dữ liệu](../../database/DATA_DICTIONARY.md) khi chọn FK và thứ tự cập nhật. Giữ mọi constraint hoạt động.

| Tệp | Module | Bảng và phép kiểm riêng |
| --- | --- | --- |
| 11_grades_and_publications.sql | Assessment | grade_sheets ban đầu DRAFT → grade_items → grade_finalizations → grade_finalization_items → grade_returns nếu trả → chốt mới nếu đã chốt lại → cập nhật tham chiếu hiện hành và công bố. So FK ghép cùng bảng, hồ sơ, bài và phân công |
| 12_business_exceptions.sql | Registration | project_closures và business_exceptions. Lưu căn cứ Không hoàn thành, người, lý do, trạng thái nguồn. Đối chiếu cả sáu loại theo §14.4 giữa bộ gốc và các biến thể. Dữ liệu có ngoại lệ mở và đã xử lý, đúng phạm vi lớp, hồ sơ hoặc sinh viên. Không trùng ngoại lệ mở kể cả khóa có NULL, không để ngoại lệ mở ở lớp đã kết thúc |
| 13_audit_logs.sql | Academic và căn cứ cả ba bên | audit_logs ghi đúng đối tượng, người có quyền tại thời điểm đó, trước/sau, lý do và bằng chứng. Đối chiếu mở hoặc chặn mở, chuyển đại diện, thay phụ trách và GVHD, gia hạn, ngoại lệ, trả, chốt lại, công bố, xác nhận chưa tham gia và kết thúc lớp. Không ghi bí mật hoặc nội dung tệp |

- [ ] Đối chiếu 33 tên bảng với catalog đã tạo. Kiểm 10 bảng điểm theo phân bổ §2 gồm 2 DRAFT, 2 FINALIZED và 6 PUBLISHED. GRADING ↔ DRAFT, GRADED ↔ FINALIZED, COMPLETED ↔ PUBLISHED. Mọi trạng thái khác chưa có bảng. NOT_COMPLETED có căn cứ sau đóng, không sinh điểm 0. Bảng đã trả còn bản chốt và lý do cũ. Bản công bố trỏ đúng lần chốt hiện hành, chỉ công bố một lần.
- [ ] Kiểm từng sinh viên khóa × ba tiêu chí với bảng chốt. Điểm trong 0–10, tối đa hai số lẻ trước ghi, tổng theo trọng số đúng lớp, chỉ làm tròn HALF_UP hai chữ số sau cộng. So điểm và trọng số lịch sử với lần chốt tương ứng. Kiểm lớp 06 có 18 người theo hồ sơ kết thúc và một người theo xác nhận riêng, không trùng hoặc bỏ sót, phân công hướng dẫn đã kết thúc, có thể xác định GVHD cuối.

### 05.6 · Nạp lại, đồng thời và phục hồi

- [ ] Trong SeedDataTest chạy mới, chạy lại cùng T và chạy hai bộ nạp đồng thời trên cùng đích. So ảnh dữ liệu theo khóa trên cả 33 bảng, hash mật khẩu, ngày giờ, phiên bản, lịch sử và danh mục tệp. Chỉ một bộ được tạo. Không có lần băm lại hoặc đổi khóa. Chèn thử bằng identity mặc định ở CSDL kiểm thử và kiểm khóa kế tiếp không va chạm, không phụ thuộc ID liên tiếp.
- [ ] Tạo thêm dữ liệu cá nhân giả lập, sửa một dòng mẫu, đổi T, đổi mật khẩu đầu vào, dùng sai cặp kho/CSDL và thiếu một tệp đã tham chiếu. Mọi trường hợp bất đồng phải giữ nguyên dữ liệu và tệp. Không tự đặt lại mật khẩu mẫu đã đổi. Báo rõ không nạp, cần đối chiếu hoặc đã có bộ hợp lệ.
- [ ] Gây lỗi có kiểm soát tại 07, sau chuyển tệp trước 10, sau 11 và tại 13. Đọc qua kết nối khác sau rollback. Không tồn tại một phần dữ liệu mới. Tách lỗi do dọn dẹp khỏi kết quả đã commit. Không dùng cơ chế gây lỗi trong mã đóng gói.
- [ ] Lưu biên nhận riêng theo lượt trong kho riêng, gồm mã bộ, T, UUID, checksum, các liên kết tạm do lượt này tạo và căn cứ giao dịch. Giữ dấu vết trước khi công bố tệp, hoàn tất biên nhận sau khi xác minh commit. Nếu mất phản hồi hoặc dừng trước callback, dùng kết nối độc lập vào đúng CSDL gốc để đối chiếu trạng thái giao dịch, dòng neo, toàn bộ tham chiếu và hash. Chỉ dọn tệp chứng minh được thuộc lượt bị hủy, không có tham chiếu và không còn người ghi. Nếu kết quả chưa rõ, giữ lại, không nạp lại mù. Kiểm đủ ba nhánh đã commit, đã hủy, chưa thể kết luận, kể cả khởi động lại với biên nhận dở dang.

### 05.7 · Biến thể độc lập, đóng gói và bằng chứng

- [ ] Tạo `TJava/integration/SeedScenarioTest.java` và dữ liệu riêng ở `src/test/resources/seed/variants/`. Mỗi ca bắt đầu từ trạng thái cô lập, dùng thời gian cố định đúng ca AT. Không nạp các biến thể vào bộ chung, không sửa thứ tự 13 tệp. Kiểm tiền điều kiện và dữ liệu đối chứng, để hành vi thật cho module sở hữu. Đối chiếu thêm [ma trận truy vết](../../business/08-TRACEABILITY_MATRIX.md) và [NFR](../../business/04-NON_FUNCTIONAL_REQUIREMENTS.md).

| Nhánh và căn cứ | Bộ tình huống phải dựng riêng |
| --- | --- |
| QĐ01 · [Academic](../../testing/academic.md) AT18.10–13, AT22.11–12 | Thiếu GVHD khi mở, đủ đúng hạn, khắc phục quá hạn và đổi lịch, lịch sai hoặc đã mở, chưa tham gia khi chưa mở, kết thúc cạnh tranh đổi lịch |
| QĐ02 · [Academic](../../testing/academic.md) AT19.8–12, AT18.14 | Thành viên thường rời, trưởng nhóm còn người, trưởng nhóm duy nhất, quyết định học vụ bắt buộc, lời mời cạnh tranh, đổi danh sách cạnh tranh gửi lần đầu hoặc đổi đại diện |
| QĐ03 · [Registration](../../testing/registration.md) AT06.10 và [Assessment](../../testing/assessment.md) AT07.14–16, AT22.13–14 | Phân công muộn còn cơ hội, chỉ mở nhận trễ, khôi phục hạn đúng hạn, trước và sau khôi phục khi thiếu bài, nhóm khác và hồ sơ đã khóa chấm không bị ảnh hưởng |

- [ ] Ghi mã tra cứu cho ba ConsumerTest theo §5 v1.0. Nhi dùng 01–02 kiểm danh sách, năng lực, mốc và ngoại lệ. Vinh dùng 03–04 kiểm chính sách, giảng viên và khả năng nộp. Huy dùng 05 kiểm hồ sơ, thành viên khóa, phân công, trọng số và biến thể sai lớp hoặc nhóm nháp. Dùng 06 làm mốc kiểm phục hồi. Việc 08 mới mở rộng các ConsumerTest và thực hiện M2.
- [ ] Kiểm tài nguyên JAR mặc định, dev và demo, kể cả build mặc định ngay sau dev. Cập nhật SEED_DATA, BACKEND_GUIDE và chú thích .env.example về cách bật/tắt, T, kho, mã mẫu, giới hạn và xử lý lỗi. Không điền bí mật hoặc đường dẫn cá nhân. Viết `docs/testing/<ngày>-nen-tang-v1.0-05.md` theo [hướng dẫn kiểm thử](../../testing/TESTING_GUIDE.md) và [ma trận AT](../../testing/ACCEPTANCE_MATRIX.md), ghi máy Huy, build, profile, mốc T, phiên bản, kết quả, số ca, sai lệch và phần chưa kiểm.

### Mẫu tiêu chí kiểm thử để đối chiếu khi triển khai

Trong `SeedDataTest.loadsAllModulesAtReferenceTime`, dùng LEFT JOIN từ lớp tới nhóm để giữ được cả lớp không có nhóm. Các biến dưới đây là kết quả truy vấn trong test.

```java
assertThat(groupsOrderedByClassCode).containsExactly(0, 0, 5, 6, 8, 6);
assertThat(distinctStudents).isEqualTo(90);
assertThat(enrollmentCount).isEqualTo(110);
assertThat(projectsWithNoGroupOrDuplicateGroup).isZero();
assertThat(inconsistentProjectAndGradeStates).isZero();
assertThat(unreconciledStudentsInClosedClass).isZero();
```

Trong `SeedDataTest.replayPreservesHistory` và `SeedStorageTest.rejectsMismatchedStore`, chụp dữ liệu trước và sau bằng truy vấn độc lập và đọc byte thật, không dùng chính kết quả trả về từ bộ nạp làm bằng chứng.

```java
assertThat(rowsAfter).isEqualTo(rowsBefore);
assertThat(fileDigestsAfter).isEqualTo(fileDigestsBefore);
```

## 4. Lệnh dự kiến và điều kiện hoàn thành

Từ thư mục chứa pom.xml, dùng bộ lọc phù hợp từng lần thay đổi. Không chạy toàn bộ tại 05. Kiểm Surefire XML để phát hiện thiếu lớp hoặc test bị bỏ qua.

```powershell
.\mvnw.cmd -B -ntp "-Dtest=SeedModeTest" test
.\mvnw.cmd -B -ntp "-Dtest=SeedDataTest,SeedStorageTest,SeedScenarioTest" test
.\mvnw.cmd -B -ntp "-Dtest=ContractSurfaceTest,DatabaseStartupTest,SchemaMigrationTest,StorageTest,StorageTransactionTest" test
.\mvnw.cmd -B -ntp -Pdev "-Dtest=SeedModeTest,SeedDataTest,ContractSurfaceTest" package
.\mvnw.cmd -B -ntp "-Dtest=SeedModeTest,ContractSurfaceTest" package
.\mvnw.cmd -B -ntp -Pdemo "-Dtest=SeedModeTest,SeedDataTest,ContractSurfaceTest" package
```

Với mỗi bản, dùng `jar tf` trên đúng JAR vừa đóng gói và so danh sách cho phép. Xác nhận mặc định không có support/seed, db/seed, stubs, fixture, ví dụ hoặc bí mật. Demo có đúng bộ nạp, manifest, 13 SQL và các mẫu cần dùng. Nếu thay đổi cách quét bean web thì chạy WebSecurityTest và MultipartUploadTest. Giữ lượt toàn bộ ở M3 theo §3 việc 10.

**Điều kiện chuyển sang 07** — Năm đầu việc của 05 trong bản 1.0 có bằng chứng trên máy Huy. Dựng từ nền Flyway sạch, nạp hai lần cùng T, đối chiếu số lượng và quan hệ, xác minh tệp, rollback, kết quả chưa rõ, 18 biến thể độc lập và tách bản phát hành. Thử chạy dev trên cặp kho và PostgreSQL riêng đã xác minh, không tự ghi vào cpm-dev đang dùng khi chưa rõ dữ liệu. Giới hạn kết luận ở dữ liệu đầu vào cho AT01, AT06–09, AT14, AT16–19, AT22 và NFR01–03, NFR06–08. Chưa nghiệm thu luồng nghiệp vụ, chưa chạy bộ hiệu năng NFR04, chưa bàn giao hoặc xác nhận M2/M3 toàn nhóm.
