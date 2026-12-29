# Bước 6 · Công việc 08 · Ví dụ xuyên tầng và hỗ trợ phát triển độc lập

**Bản đề xuất 1 · 29/12/2026 · Huy chuẩn bị · Chưa thực thi**

**Mục tiêu** — Nhi có mẫu BM01 và ví dụ BM02.2 đi từ giao diện đến PostgreSQL. Cả ba thành viên có thể kiểm tra phần gọi hợp đồng, gồm trường hợp hợp lệ và lỗi, khi bên cung cấp chưa hoàn thành. Trên máy Huy, thu bằng chứng riêng cho 08 trước khi kiểm chứng bộ nền M2.

**Căn cứ** — [Kế hoạch nền tảng 1.0 §1–3, §5–6](2026-12-28-nen-tang-dung-chung-v1.0.md), [điều phối 04–10 §7 và quyết định 1A, 2B](2026-12-29-buoc-6-thuc-hien-04-10.md), [phân công 5.0](../../../REQUIREMENTS.md), [kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md), [ranh giới](../../architecture/MODULE_BOUNDARIES.md), [cây thư mục](../../architecture/ARCHITECTURE_MAP.md), [công nghệ](../../../TECHNOLOGY_PROFILE.md), [chỉ mục Rule](../../rules/00-CORE_PRINCIPLES.md) và [chỉ mục nghiệp vụ](../../business/00-OVERVIEW.md). Giữ nguyên kế hoạch gốc, phân công, mã và checkbox của người dùng.

**Kiến trúc** — Một ứng dụng Spring Boot 4.2.0, Java 17 UTF-8 và Maven Wrapper. MVC nhận Form DTO, Thymeleaf dùng [Base UI](../../../design-system/MASTER.md), service kiểm quyền và mở giao dịch, Spring Data JPA ghi PostgreSQL 18.7 qua Testcontainers. Node 24.21.0, npm 11.19.0 và Tailwind 4.3.5. Giữ nguyên Flyway V001–V016, 33 bảng, Hibernate validate, bộ CPM01 và [chữ ký Java](../../../src/test/resources/contracts/public-api.txt). Không thêm dependency nếu các thành phần đã ghim đáp ứng được.

**Giới hạn** — Nhi vẫn sở hữu xác thực, tài khoản, phiên và UC-007 thật. Không tạo cổng đăng nhập tạm, endpoint sản phẩm, quyền, trạng thái, hợp đồng công khai hay thao tác xóa. Không sửa cơ sở dữ liệu cá nhân, kho tệp đang dùng hoặc bật seed tự động. Không chạy Compose, tạo image, phục hồi hay gửi bộ nền trong việc 08. Áp dụng phương án B. Vinh và Nhi chưa nhận bàn giao.

## 1. Hiện trạng và điểm phải kiểm tra

| Căn cứ đã kiểm tra | Rủi ro và quyết định |
| --- | --- |
| [Biên bản 07](../../testing/2026-12-29-nen-tang-v1.0-07.md), [SecurityConfig](../../../src/main/java/vn/edu/ptit/courseproject/config/SecurityConfig.java), [layout auth](../../../src/main/resources/templates/layouts/auth.html) | Có layout và preview, khách bị chặn tại /login. Chỉ ghép template BM01 và kiểm bằng controller thử. Không bật formLogin, không coi danh tính thử là đăng nhập thành công |
| [pom.xml](../../../pom.xml) | test-seed activeByDefault chỉ thêm seed cho test. -Pdev lấy toàn bộ src/dev, -Pdemo chỉ chọn seed. Tách tài nguyên mẫu ở mức test dùng chung và kiểm riêng ba JAR, kể cả thứ tự build dev trước mặc định |
| [V002](../../../src/main/resources/db/migration/V002__create_academic_catalog.sql) và [UC-007](../../business/modules/academic.md) | Mã duy nhất 30 ký tự, tên 100, ngày đầu nhỏ hơn ngày cuối, FK RESTRICT. Học kỳ đã được tham chiếu phải còn nguyên liên kết. Không suy ra cấm mọi cập nhật hoặc bổ sung chức năng xóa |
| [Hướng dẫn backend M1](../../guides/BACKEND_GUIDE.md) | Ba ConsumerTest mới dùng Mockito. Ví dụ M1 gắn ID 5 với 20/50/30 không đại diện L05 CPM01. Giữ ca tối thiểu độc lập, M2 định vị bằng mã và quan hệ. L05 dùng 30/40/30 |
| [Seed CPM01](../../database/SEED_DATA.md) và [11 luồng](../../contracts/CROSS_MODULE_TRANSACTIONS.md) | L04 nhóm 6 đã được phân công, L05 nhóm 1 có GVHD cũ đồng thời là người phụ trách lớp hiện tại. Dùng biến thể riêng cho phân công sau đóng và mất toàn bộ quyền. Kiểm độc lập quyền còn hiệu lực |

Đường dẫn từ gốc dự án. J = `src/main/java/vn/edu/ptit/courseproject/`, R = `src/main/resources/`, D = `src/dev/`, S = `D/java/vn/edu/ptit/courseproject/support/stubs/`, T = `src/test/java/vn/edu/ptit/courseproject/`. Tên lớp nội bộ và URL thử dưới đây là đề xuất kỹ thuật. Khi được duyệt, thực hiện tuần tự bằng executing-plans. Từng nhóm viết test trước, chạy để xác nhận đúng nguyên nhân thất bại, sửa tối thiểu, chạy lại ca liên quan và lưu bằng chứng. Tách thay đổi lớn để duyệt lại.

## 2. Các đầu việc

### 08.1 · Cô lập nguồn kiểm thử và tài nguyên

- [ ] Tạo `T/integration/ExampleResourcesTest.java`. Với từng chế độ build, kiểm tài nguyên bằng classloader, đếm đúng một bản của từng template học kỳ, giữ template UI thử, public-api.txt và manifest seed. Phân biệt thiếu tệp với trùng nguồn. Ghi nhận ban đầu chưa có hai template.
- [ ] Sửa pom.xml để mọi chế độ test giữ src/test/resources và chỉ thêm `templates/examples/semester/list.html`, `form.html` từ D/resources khi chưa có trên classpath chính. Đề xuất giữ nguyên dev đã có tài nguyên, bổ sung hai include vào testResources của test-seed và demo, giữ nguyên phần seed và các thư mục đầu ra. Không thêm src/dev/java toàn bộ vào test mặc định. Mã test dùng chung phải biên dịch khi không có lớp stub.
- [ ] Bổ sung `@source "../../../dev/resources/templates";` trong [app.css](../../../src/main/frontend/css/app.css). Kiểm lớp đầy đủ chỉ xuất hiện trong template dev bằng build và watch. Gỡ dấu thử và build lại sạch. Không quét fixture, SQL hay target. Không thay đổi danh sách tài nguyên công khai.
- [ ] Sau 08.3, chạy ExampleResourcesTest và SeedModeTest trong cả ba chế độ. Đối chiếu đầu ra cuối ở §4. [Quy tắc frontend](../../rules/profiles/frontend-thymeleaf-tailwind.md) và [môi trường](../../rules/domains/devops-deployment.md).

### 08.2 · BM01 và hợp đồng hiển thị cho Nhi

[FR01, BM01](../../business/03-FUNCTIONAL_REQUIREMENTS.md) · UI01 · UC-001–004 · [§3.2–3.3](../../business/01-ACTORS_AND_PERMISSIONS.md) · [bảo mật](../../rules/domains/security-and-auth.md) · AT01, AT17.

- [ ] Viết `T/academic/authentication/LoginTemplateTest.java` dùng MockMvc, Spring Security thật và TestSessions.forUser(Long). Chỉ import controller thử trong test. Xác nhận chưa có view, GET/POST /login vẫn bị chặn với khách. Không dùng đường dẫn /login làm điểm thử bypass.
- [ ] Tạo `R/templates/academic/authentication/login.html` dùng `layouts/auth :: page(pageTitle,pageContent)`, fragment input, alert, button. View Model thử gồm trạng thái bình thường, sai thông tin, hết phiên, yêu cầu đổi mật khẩu tạm. Tên đăng nhập và mật khẩu bắt buộc. Sai thông tin và tài khoản khóa dùng cùng lỗi chung. Khi yêu cầu đổi mật khẩu, chỉ dẫn rõ cần đổi trước tác nghiệp, đối chiếu ba trường hiện tại, mới và xác nhận theo BM01. Nhi quyết định tích hợp các điểm nhận thật trong Academic.
- [ ] Kiểm một h1, nhãn, không sidebar, không đăng ký/khôi phục email, không phản chiếu mật khẩu hoặc nguyên nhân nội bộ. Đường dẫn gửi do máy chủ cung cấp, chỉ trỏ vào điểm thử trong test, không gửi khi thiếu nơi nhận. Kiểm form POST có CSRF, không lộ token trong URL, log và ảnh. Dùng preview và HTML MVC để đối chiếu ở desktop và mobile. Không lưu HTML chứa token làm bằng chứng.
- [ ] Ghi vào FRONTEND_GUIDE cách truyền trạng thái, tên trường, thông báo và trách nhiệm của Academic. Giới hạn 10–72 byte UTF-8 của mật khẩu mới, BCrypt, tài khoản khóa và phiên 30 phút là điều kiện tích hợp thật, không suy diễn từ test hiển thị.

### 08.3 · BM02.2 xuyên tầng trên dữ liệu riêng

[FR02, BM02.2](../../business/03-FUNCTIONAL_REQUIREMENTS.md) · UI03 · UC-007 · BR20 · AT13, AT18 · [phân tầng](../../rules/domains/backend-architecture.md) · [Java](../../rules/profiles/backend-java-spring.md) · [PostgreSQL](../../rules/profiles/database-postgresql.md) · [giao dịch](../../rules/domains/transaction-and-concurrency.md).

- [ ] Tạo `T/academic/semester/SemesterExampleTest.java` và `T/support/fixtures/SemesterFixture.java`. Dùng PostgresTestContainer.create(), URL riêng cho datasource và Flyway, profile test, DEMO_SEED=false, cấu hình múi giờ như DatabaseStartupTest. Chạy Flyway thật, xác minh Hibernate validate. Tạo tài khoản và quan hệ tối thiểu trong container, không dùng ID mặc định. Cô lập từng ca bằng giao dịch rollback hoặc dữ liệu riêng có đối chiếu sau commit. Không dùng giao dịch bao test để che lỗi tại commit.
- [ ] Đặt toàn bộ Java mẫu trong `T/academic/semester/example/`. `SemesterExampleConfig` chỉ import cho test này, giới hạn scan Entity và Repository, tránh component hoặc entity mẫu lọt vào các Spring test khác. Kiểm cả DatabaseStartupTest và LayoutRenderingTest sau khi thêm. Không đưa controller vào J hoặc D.
- [ ] `presentation/SemesterForm` chỉ có String code, String name, LocalDate startsOn, LocalDate endsOn. `SemesterExampleController` nhận GET danh sách, form tạo, form sửa, POST tạo và sửa dưới `/test/examples/semesters`. ID lấy từ đường dẫn. BindingResult ngay sau DTO. Không nhận actor, quyền, timestamp hay ID ghi đè từ form. Trả danh sách sau ghi bằng chuyển hướng GET, lỗi hợp lệ trả form kèm thông báo tiếng Việt và trường được phép giữ.
- [ ] Controller chuyển dữ liệu hợp lệ sang `application/SemesterInput` có cùng bốn trường để tầng ứng dụng độc lập với presentation. `application/SemesterExampleService` cung cấp list(), get(Long id), create(SemesterInput input), update(Long id, SemesterInput input) với kết quả là SemesterView hoặc danh sách view. Lấy ID từ CurrentUser.requireUserId(), xác minh tài khoản đang hoạt động, đã đổi mật khẩu tạm và userType ADMIN từ fixture máy chủ. Kiểm trước khi đọc, trả lỗi nhập và khi ghi. Dùng giao dịch service và ServerTime.now(). Với dữ liệu bị đổi, đọc lại đúng hàng trước cập nhật. Không tự thêm cột version cho semesters.
- [ ] `domain/SemesterExampleEntity` ánh xạ semesters V002, `infrastructure/SemesterExampleRepository` dùng JPA. Kiểm mã duy nhất cả tạo và sửa, cho giữ mã cùng hàng. Đối chiếu uq_semesters_code khi hai giao dịch trùng mã, flush trong giao dịch, xử lý lỗi sau rollback. Không quy mọi lỗi SQL thành trùng mã. Dùng triển khai AuditLogWriter riêng cho test mẫu ghi audit_logs V004 cùng giao dịch, actor và thời gian máy chủ, căn cứ trước/sau phù hợp, không lộ dữ liệu xác thực. Gây lỗi ghi nhật ký để xác nhận hủy cả thay đổi.
- [ ] Tạo hai template ở `D/resources/templates/examples/semester/`, dùng layout main, PageShell, th:action và [fragment 07](../../guides/UI_COMPONENTS.md). Kiểm danh sách rỗng, thêm, sửa, lỗi tổng và tại trường, ngày giờ, liên kết và CSRF. Đối chiếu phản hồi HTML, số dòng, dữ liệu đọc lại bằng truy vấn độc lập và audit.

| Ca kiểm bắt buộc | Kỳ vọng |
| --- | --- |
| Trống, thiếu trường, ngày sai kiểu, ngày đầu bằng hoặc sau ngày cuối | Lỗi đúng trường, không ghi. Cặp ngày liền kề hợp lệ |
| Mã 30/31, tên 100/101, chữ Việt, ký tự HTML | Chấp nhận đúng biên, bác vượt biên, escape khi hiển thị. Không tự đổi quy tắc hoa thường hay cắt dữ liệu |
| Tạo và sửa trùng mã, hai yêu cầu cùng mã | Tối đa một hàng cho một mã, không có audit thành công thừa. Sửa giữ ID, created_at và liên kết |
| Học kỳ có course_classes tham chiếu | Cập nhật hợp lệ tại chỗ, giữ FK. Thử trực tiếp ON DELETE RESTRICT trong giao dịch test riêng. Không có URL xóa |
| Khách, sinh viên, giảng viên, tài khoản khóa, bị thu hồi quyền sau GET, CSRF thiếu/sai, ID không tồn tại | Kiểm quyền trước dữ liệu lỗi. 403 khi thiếu quyền, 404 cho ID thiếu khi đủ quyền. Không có nội dung cũ trong HTML, model, flash và log. Không ghi |

### 08.4 · Chọn đúng bên cung cấp, tách fake và stub

[Quy tắc liên module](../../rules/domains/module-integration.md) · [Academic](../../contracts/ACADEMIC_CONTRACTS.md) · [Registration](../../contracts/REGISTRATION_CONTRACTS.md) · [Assessment](../../contracts/ASSESSMENT_CONTRACTS.md).

- [ ] Viết `T/contracts/ProviderSelectionTest.java` trước. Dựng context nhỏ bằng constructor injection cho từng bên gọi. Kiểm số bean theo từng interface yêu cầu và nguồn lớp thực tế, kể cả khi có @Primary. Thiếu hoặc trùng phải làm context của bên cần hợp đồng thất bại rõ tên interface. Ứng dụng nền chưa có consumer thật vẫn khởi động được. Không ép ứng dụng luôn có đủ 18 interface.
- [ ] Phạm vi M2 là **9 Query, 12 phương thức** ở §3. Tạo dưới S các lớp cùng tên interface với hậu tố Stub, chia theo chủ cung cấp. Academic có ClassQuery, LecturerQuery, RubricQuery. Registration có EnrollmentQuery, AssignmentQuery, BusinessExceptionQuery, ProjectQuery, GroupQuery. Assessment có MilestoneQuery. Mỗi interface có đúng một bean, dùng lại AssignmentQuery và MilestoneQuery giữa các kịch bản. Các phương thức chưa có tình huống phải báo rõ giới hạn giả lập khi được gọi, không trả thành công, null, danh sách rỗng hay quyền mặc định sai. Giữ kiểm tra lỗi ProjectCommand ở M1 riêng bằng Mockito. Không tạo stub ghi thành công hoặc thay đổi chữ ký.
- [ ] `S/DevStubConfiguration.java` đăng ký tập trung, chỉ khi có bản dev và duy nhất Spring profile dev. Đối chiếu dấu /seed-dev.mode của bản dựng, loại mọi tổ hợp dev với test, docker, prod hay profile khác. Không dùng DEMO_SEED làm công tắc stub. Chặn kích hoạt đồng thời Maven dev và demo trước bước sao chép để tránh JAR lai. Khi có provider thật, bỏ đăng ký stub tương ứng, chạy lại cùng bộ kỳ vọng, không che xung đột bằng ghi đè bean.
- [ ] `T/support/fixtures/ConsumerFixtures.java` dựng bộ dữ liệu bất biến theo mã lớp, tên nhóm, tài khoản, mốc và lần gửi. `T/support/fakes/{academic,registration,assessment}/` triển khai các Query tương ứng cho test, chỉ đăng ký tường minh trong context thử. `S/DevScenarioData.java` giữ dữ liệu minh họa độc lập cho dev, không import T, không chứa bí mật, không ghi CSDL. Dùng định danh nội bộ của bộ giả lập có bảng tra theo mã, không lấy số thứ tự làm PK thật. Chỉ người có ngữ cảnh máy chủ hợp lệ và quan hệ trong mẫu mới nhận dữ liệu. Không tạo cơ chế đổi danh tính qua request. Khi ghép dữ liệu thật phải ánh xạ đúng bộ hoặc từ chối, không suy quyền từ ID trùng.
- [ ] `T/contracts/ConsumerExpectations.java` chứa kỳ vọng dùng lại qua interface cho fake mặc định và stub ở -Pdev. Nạp cấu hình dev theo tên lớp sau khi xác minh build, không import lớp chỉ có ở dev từ test chung. Test lớp provider thật về sau bằng cùng kỳ vọng. Kiểm cả kết quả và lỗi độc lập với dữ liệu triển khai, không dùng chính phương thức đang thử để tạo kết quả mong đợi.
- [ ] Áp dụng [quyền §3.3, §3.14](../../business/01-ACTORS_AND_PERMISSIONS.md) trước khi trả DTO, tổng hoặc danh sách. Kiểm danh tính thiếu, tài khoản khóa, ngoài phạm vi, quyền kiêm nhiệm, đổi quan hệ giữa hai lời gọi. Phân biệt ACCESS_DENIED, INVALID_STATE, VERSION_CONFLICT, RESOURCE_NOT_FOUND và Optional.empty() theo hợp đồng. Bên gọi chỉ dùng interface và DTO công khai. Giữ ContractSurfaceTest kiểm chữ ký và jdeps.

| Maven | Spring trong context kiểm | Kỳ vọng |
| --- | --- | --- |
| Mặc định, demo | Không profile, dev, test, docker, prod | Không có lớp stub trên classpath ứng dụng, không kích hoạt qua profile. Test dùng fake riêng |
| dev | Chỉ dev | Đúng một stub cho mỗi Query §3, chạy cả ba bộ kỳ vọng trong context tách khỏi fake |
| dev | Không profile, test, docker, prod, dev kết hợp profile khác | Không có bean stub. Thiếu provider bắt buộc thì consumer thử khởi động thất bại |
| Context mô phỏng thay thế | Fake hoặc provider thay thế, rồi cố ý thêm bản thứ hai | Một bản chạy đúng, hai bản bị phát hiện. Tách khỏi test chọn sai build |

## 3. Ba kịch bản độc lập · 08.5

- [ ] Giữ phần biên dịch và ví dụ M1 trong `T/contracts/*ConsumerTest.java`. Thêm các ca dưới đây. Với từng kịch bản ghi rõ người chạy, tài khoản thử, lớp, kết quả hợp lệ, lỗi và dữ liệu không được tiết lộ. Tên thành viên là chủ bài kiểm tra, không phải vai trò trong ứng dụng.
- [ ] Tạo `T/integration/ConsumerSeedParityTest.java` dùng SeedImporter, PostgresTestContainer, thư mục tệp tạm và T = `2026-12-29T10:00:00+07:00`. So fixture với CPM01 bằng truy vấn kiểm chứng theo mã và quan hệ, gồm trạng thái, số lượng, lịch, phiên bản, tư cách và trọng số. Không dùng truy vấn kiểm chứng làm đường gọi module. Tách biến thể khỏi SQL chuẩn, dùng Clock.fixed trong test thời gian. Đối chiếu [mốc seed](../../database/SEED_DATA.md), [luồng](../../business/06-BUSINESS_FLOWS.md), [vòng đời](../../business/05-STATE_MACHINES.md) và [ngoại lệ](../../business/07-BUSINESS_EXCEPTIONS.md).

### Nhi · AcademicConsumerTest · L01–L02

- [ ] Gọi getEnrollmentSummary(classId), getCapacitySummary(classId), getClassMilestones(classId), getOpenExceptions(classId). Trạng thái lớp và actualOpenAt lấy từ phía Academic của fixture. Không suy ra đã mở từ việc có lịch.
- [ ] L01 PREPARING, 10 sinh viên, nhóm 2–3 nên cần 4–5 nhóm. L02 ACTIVE, 32 sinh viên, cần 11–16 nhóm, còn 10 suất, actualOpenAt trống, ngoại lệ REGISTRATION_NOT_OPENED còn mở. Kiểm lịch tiến độ và cuối kỳ, người không thuộc phạm vi không nhận được cả số đếm. Bổ sung biến thể đủ định mức nhưng quá lịch để tránh coi bổ sung nguồn lực là tự mở. QĐ01, AT18.6, AT18.8 và AT22.

### Vinh · RegistrationConsumerTest · L03–L04

- [ ] Gọi getClassInfo(classId), getRegistrationPolicy(classId), getLecturerEligibility(classId, lecturerId), getSubmissionOpportunity(projectId, assignmentId). Kiểm mã, trạng thái ACTIVE, mở thực tế, sĩ số, các mốc gửi lại và xét duyệt, tư cách và giới hạn 10 nhóm. Tải thực tế thuộc Registration. L03 có 14 sinh viên, nhóm 1–2 nháp. L04 có 15 sinh viên, nhóm 6 đã phân công gv07, ngoại lệ điều phối đã giải quyết. Không lấy trạng thái này làm bằng chứng đủ thời gian nộp.
- [ ] Kiểm người gọi ngoài lớp bị từ chối, tách khỏi trường hợp người gọi hợp lệ tra ứng viên không đủ tư cách. Thay assignmentId trên cùng hồ sơ rồi gọi bằng ID cũ khi người gọi vẫn còn quyền, kỳ vọng VERSION_CONFLICT. Nếu mất quyền, từ chối trước khi trả chi tiết.
- [ ] Tạo biến thể L04 riêng cho QĐ03. So đủ thời gian có căn cứ, phân công lần đầu sau đóng, chỉ kéo dài nhận trễ, sau đó khôi phục hạn đúng hạn và thời điểm đóng hợp lệ. Đối chiếu accessFrom, schedules, evidence và unresolved. Không đóng ngoại lệ thời gian chỉ vì đã phân công. [late.sql](../../../src/test/resources/seed/variants/late.sql) của 05 dùng L05, chỉ tham khảo điều kiện. AT06.10, AT07.14–16, AT22.13–14.

### Huy · AssessmentConsumerTest · L05

- [ ] Gọi getProject(projectId), getLockedMembers(projectId), getCurrentAssignment(projectId), getLockedRubric(classId). Chọn nhóm 4 đang chấm, đối chiếu projectId, classId, version, phân công hiện hành, hai thành viên khóa và PROGRESS/PRODUCT/REPORT 30/40/30, tổng 100, có dấu khóa. So BigDecimal theo giá trị. Đối chiếu thêm nhóm 5 có ba thành viên và lần trả. Không dùng trọng số M1 cho L05.
- [ ] Kiểm nhóm chưa khóa bằng biến thể riêng, tiêu chí chưa khóa trả INVALID_STATE. Người có quyền đọc nhưng chưa có phân công nhận Optional.empty(), người không được xem nhận ACCESS_DENIED. Thử sai lớp và phân công hết hiệu lực. L05 nhóm 1 do gv08 hướng dẫn, gv07 đã bị thay nhưng còn phụ trách lớp. Không cấp quyền chấm từ tư cách phụ trách. Dùng biến thể độc lập cho người cũ không còn quan hệ nào. AT06, AT09–10, AT13, AT21.

- [ ] Dùng biến thể L05 có hồ sơ APPROVED chưa phân công cho phép kiểm Optional rỗng với người phụ trách lớp. Tách khỏi ảnh chuẩn CPM01. Kiểm cả lỗi sai lớp khi người gọi cố truyền lớp khác với classId do getProject trả về.

### Mốc đối chiếu chung · L06

- [ ] Sau seed kiểm CLOSED, 19 lượt học, 5 nhóm hoàn thành, nhóm 6 Không hoàn thành, sv19 chưa tham gia, kết quả công bố và phân công đã kết thúc. Tách quyền tra cứu của GVHD cuối khỏi quyền ghi và người đã bị thay. Không gán điểm 0. So dữ liệu sau phục hồi ở M3, quyền trên giao diện thật ở M4. Không thêm kịch bản thứ tư vào điều kiện chạy độc lập.

## 4. Kiểm tra, tài liệu và chuyển việc · 08.6

Lệnh dự kiến từ gốc dự án trên PowerShell, chỉ chạy nhóm tương ứng sau thay đổi. Dùng Docker cho Testcontainers riêng. Không clean giữa build CSS và package. Khi cần bản dựng sạch, làm sạch đầu ra thử trước bước tạo CSS.

```powershell
npm run build:css
.\mvnw.cmd -B -ntp "-Dtest=LoginTemplateTest,UiResourceTest,WebSecurityTest" test
.\mvnw.cmd -B -ntp "-Dtest=ExampleResourcesTest,SemesterExampleTest,DatabaseStartupTest,LayoutRenderingTest,UiFormTest" test
.\mvnw.cmd -B -ntp "-Dtest=ProviderSelectionTest,ContractSurfaceTest,SharedTypesTest" test
.\mvnw.cmd -B -ntp "-Dtest=ConsumerSeedParityTest,SeedScenarioTest,SeedDataTest" test
.\mvnw.cmd -B -ntp "-Dtest=AcademicConsumerTest" test
.\mvnw.cmd -B -ntp "-Dtest=RegistrationConsumerTest" test
.\mvnw.cmd -B -ntp "-Dtest=AssessmentConsumerTest" test
npm run test:ui
```

- [ ] Mở rộng [kiểm tra Chrome](../../../design-system/check.mjs) để nhận HTML MVC của BM01 và BM02.2 đã loại token và dữ liệu riêng. Khi kiểm 08 phải báo thiếu mẫu, không âm thầm bỏ qua. Kiểm layout, bàn phím, tên dài, hiển thị lỗi và cuộn ở các dải MASTER. Thử riêng 390px theo NFR05. Giữ các ca 07. Kiểm HTTP thật và CSS sau đóng gói theo [biên bản 07](../../testing/2026-12-29-nen-tang-v1.0-07.md).
- [ ] Chạy nhóm đóng gói sau khi hoàn nguyên dấu thử. So Surefire tại target/dev, target, target/demo. Kiểm cả tên bài và số ca thật sự chạy. Với phần seed kiểm lại SeedDataTest#applicationRunnerUsesIsolatedDatabase ở dev và demo khi thay cấu hình nguồn.

```powershell
npm run build:css
$checks = "ExampleResourcesTest,LoginTemplateTest,SemesterExampleTest,ProviderSelectionTest,ContractSurfaceTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,SeedModeTest,UiResourceTest"
.\mvnw.cmd -B -ntp -Pdev "-Dtest=$checks" package
.\mvnw.cmd -B -ntp "-Dtest=$checks" package
.\mvnw.cmd -B -ntp -Pdemo "-Dtest=$checks" package
```

| Thành phần trong JAR | dev | Mặc định | demo |
| --- | --- | --- | --- |
| Login BM01, hai layout, 36 fragment, tám JS, font, logo và một CSS trùng SHA-256 với CLI | Có | Có | Có |
| Hai template học kỳ và mã stub | Có, chỉ stub đủ điều kiện mới chạy | Không | Không |
| Bộ seed gồm loader, 13 SQL, 26 tệp, manifest và dấu chế độ | dev | Không | docker |
| Controller mẫu, entity mẫu, test, fake, fixture, preview, .env, bí mật | Không | Không | Không |

- [ ] Kiểm bằng jar tf và đọc entry, không dựa vào tên profile. Mở từng JAR trên loopback với seed tắt, dùng PostgreSQL và kho thử cô lập khi cần. Khách bị chặn 403 chưa đủ để chứng minh không có route. Trong context ứng dụng không import ví dụ, kiểm RequestMappingHandlerMapping không có đường dẫn mẫu và MockMvc với phiên thử nhận 404. Đối chiếu JAR không có lớp controller mẫu. Kiểm tra đăng ký bean không phụ thuộc việc có dữ liệu seed.
- [ ] Cập nhật README, [BACKEND_GUIDE](../../guides/BACKEND_GUIDE.md), [FRONTEND_GUIDE](../../guides/FRONTEND_GUIDE.md), [UI_COMPONENTS](../../guides/UI_COMPONENTS.md) với cách chạy từng người, vị trí mẫu, phân biệt hai loại profile, lỗi dự kiến và cách thay stub bằng provider thật. Ghi rõ cách xem ví dụ qua test và preview, tránh hướng dẫn truy cập URL thử trong JAR.
- [ ] Lập `docs/testing/<ngày>-nen-tang-v1.0-08.md` theo [Rule bằng chứng](../../rules/domains/testing-and-quality.md), [truy vết](../../business/08-TRACEABILITY_MATRIX.md), [ma trận AT](../../testing/ACCEPTANCE_MATRIX.md) và [hướng dẫn](../../testing/TESTING_GUIDE.md). Ghi phiên bản, máy, lệnh, profile, fixture, kỳ vọng, lỗi ban đầu, kết quả sửa, HTML đã lọc, hàng và audit sau commit/rollback, danh sách bean, JAR và các phần chưa kiểm. Không chép thông tin bí mật.
- [ ] **Điều kiện kết thúc 08** — Đủ năm đầu việc §3 của bản 1.0, mỗi consumer chạy riêng được và cho cả kết quả hợp lệ lẫn lỗi đúng nghĩa, cùng kỳ vọng khi ghép stub, không lẫn tài nguyên giữa các bản. Nếu còn lỗi cô lập hoặc lộ quyền, xử lý trong 08 trước khi chuyển tiếp.
- [ ] **Sau 08** — Kiểm chứng M2 trên máy Huy theo 01–08 và ba kịch bản §5, tái dùng bằng chứng còn hiệu lực. Sau đó làm 09 và chuẩn bị 10 theo phương án B. Trước bàn giao kiểm lại từ bản sao sạch. M1/M2 toàn nhóm chờ minh chứng từng máy sau bàn giao. Giữ một lượt kiểm thử toàn bộ phần nền cho M3. Xác thực thật, phục hồi đầy đủ qua giao diện và 11 giao dịch với các module thật thuộc M4.
