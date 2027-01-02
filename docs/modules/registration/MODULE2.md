# Nhật ký tiến độ · Module 2 (`registration`)

- **Phụ trách**: Nguyễn Đức Vinh (`N23DCCN136`)
- **Phạm vi**: xem [đặc tả UC](../../business/modules/registration.md) và [ca AT](../../testing/registration.md)
- **Quy tắc ghi**: Nếu tệp này đã tồn tại thì **chỉ ghi nối thêm mục mới, không tạo lại hay ghi đè lịch sử cũ**. Không ghi mật khẩu, token hoặc nội dung `.env`. Xem [AGENTS.md](../../../AGENTS.md).

## Mẫu mục ghi

```markdown
### YYYY-MM-DD HH:mm (+07:00) · <Nhánh/Người thực hiện>
- **Công việc / Mã liên quan**: <Mô tả ngắn · UC-xxx, FRxx, BRxx, ATxx>
- **Tệp tạo/sửa/xóa**: <Đường dẫn và tóm tắt>
- **Ảnh hưởng liên module**: <Không / nêu rõ contracts, V017+, vùng dùng chung hoặc gỡ stub>
- **Kết quả kiểm thử**: <Lệnh đã chạy, số ca đạt/lỗi/bỏ qua hoặc ghi rõ chưa chạy>
- **Việc tiếp theo / cần phối hợp**: <Nội dung>
```

---

## Lịch sử thay đổi

### 2026-12-29 14:20 (+07:00) · Khởi tạo khung nhật ký
- **Công việc / Mã liên quan**: Khởi tạo tệp theo dõi tiến độ sau khi hoàn tất nền tảng dùng chung M1–M3 trên máy Huy (Công việc 01–10).
- **Tệp tạo/sửa/xóa**: Tạo `docs/modules/registration/MODULE2.md`.
- **Ảnh hưởng liên module**: Không (nền tảng chung xem tại [biên bản 10 / M3](../../testing/2026-12-29-nen-tang-v1.0-10.md)).
- **Kết quả kiểm thử**: Chưa có mã nghiệp vụ module 2; nền tảng M3 đạt `verify` 26 lớp / 159 ca trên máy Huy.
- **Việc tiếp theo / cần phối hợp**: Vinh clone repo, dựng môi trường theo [GETTING_STARTED.md](../../guides/GETTING_STARTED.md), gửi kết quả kiểm thử nhận khung (`DatabaseStartupTest`, `ContractSurfaceTest`, `RegistrationConsumerTest`) rồi bắt đầu lập yêu cầu/kế hoạch `registration`.

### 2026-12-30 09:09 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing

- **Công việc / mã liên quan** · Nhận khung M2. Triển khai kiểm tra khả năng chia nhóm và sĩ số khi gửi lần đầu theo mục 3.5, BR02, FR05, UC-023. Phần tính toán bao phủ AT03.1, AT03.3–AT03.5. Nhóm hợp lệ vẫn được gửi khi số còn lại không thể chia nhóm.
- **Tệp tạo/sửa** · Thêm GroupSizePolicy.java và GroupSizePolicyTest.java trong registration/group/domain ở src/main/java và src/test/java. Ghi nối tiếp docs/modules/registration/MODULE2.md.
- **Ảnh hưởng liên module** · Không đổi contracts, migration, vùng dùng chung hoặc DevStubConfiguration.
- **Kiểm thử** · Temurin 17.0.21.1+2 tạm thời, Docker Desktop. ./mvnw.cmd -B -ntp "-Dtest=DatabaseStartupTest,ContractSurfaceTest,RegistrationConsumerTest" test đạt 6/6. ./mvnw.cmd -B -ntp "-Dtest=GroupSizePolicyTest" test đạt 7/7. Cả hai không lỗi, không bỏ qua.
- **Tiếp theo** · Tích hợp vào giao dịch gửi đầu tiên, tính số người chưa khóa từ dữ liệu lớp nhất quán, gồm cả nhóm nháp. Kiểm thử đồng thời AT03.6 và hiển thị cảnh báo UI05. Chưa có xử lý lưu hồ sơ hay giao diện trong thay đổi này.

### 2026-12-30 09:19 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing
- **Phạm vi** · Spec và kế hoạch 20 UC, UI04 BM03, UC-012–017 và UC-067, FR03, BR01–05, BR23, AT02–03, AT19.
- **Tệp** · Thêm REQUIREMENTS.md, plans/01-registration.md trong docs/modules/registration. Thêm group/infrastructure/GroupStore.java, group/application/GroupService.java, group/presentation/GroupController.java, templates/registration/group/detail.html và test group/GroupFlowTest.java.
- **Kiểm thử** · npm ci, npm run build:css thành công. Sau khi sửa lỗi hiển thị tên, mvnw.cmd -Dtest=GroupFlowTest,GroupSizePolicyTest,LoginTemplateTest,ContractSurfaceTest test đạt 16/16, 0 lỗi, 0 bỏ qua. PostgreSQL 18.7, mock hợp đồng Academic.
- **Tiếp theo** · UI05. Cần AccountQuery, ClassQuery, AuditLogWriter và phiên xác thực thật để chạy qua ứng dụng.
- **Ảnh hưởng liên module** · Không thay contracts, migration, stub hoặc vùng chung.

### 2026-12-30 09:22 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing
- **Phạm vi** · UI05, UC-022–023, FR04–05, BR02, BR04–08, AT03–05.
- **Tệp** · Thêm registrationrequest/infrastructure/RequestStore.java, application/RequestService.java, presentation/RequestController.java, templates/registration/registration-request/form.html. Sửa group/detail.html, GroupFlowTest.java. Bắt đầu review/application/StaffAccess.java cho giảng viên.
- **Kiểm thử** · npm run build:css và mvnw.cmd -Dtest=GroupFlowTest,GroupSizePolicyTest test đạt 12/12, 0 lỗi, 0 bỏ qua. Chưa kiểm tra StaffAccess.
- **Tiếp theo** · Quản lý đề tài, xét duyệt và gửi lại.
- **Ảnh hưởng liên module** · Không thay contracts, migration, stub hoặc vùng chung.

### 2026-12-30 09:28 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing
- **Phạm vi** · UI05–06, UC-018, 024–027, 052, 063, FR04/06/07, BR06–10/24, AT04–07, AT20. UI03/04 phân bổ và thay trưởng nhóm UC-010/058, FR02/03, AT18–19.
- **Tệp** · Các lớp TopicStore/Service/Controller, ReviewStore/Service/Controller, StaffAccess, StaffPages, AssignmentStore/Service/Controller, RosterStore/Service/Controller và list.html trong topic, review, assignment, enrollment. Mở rộng GroupFlowTest.java.
- **Kiểm thử** · mvnw.cmd -Dtest=GroupFlowTest,GroupSizePolicyTest test đạt 13/13, 0 lỗi, 0 bỏ qua, gồm xét duyệt qua hai lần gửi và phân công thiếu căn cứ lịch. Chưa kiểm tra roster và thay đặc biệt.
- **Tiếp theo** · Kiểm tra UI03 và UI11, cần M1 xác nhận lịch và bàn giao khi thay GVHD trong lúc chấm.
- **Ảnh hưởng liên module** · Không thay contracts, migration, stub hoặc vùng chung.

### 2026-12-30 09:35 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing
- **Phạm vi** · UI11, UC-065–066, FR15, BR08/18/24/25, AT20/22. Kiểm tra lại UC-013, UC-015, UC-067, phạm vi UC-022–023, AT02, AT04, AT19.
- **Tệp** · Thêm closure/application/ClosureService.java, closure/infrastructure/ClosureStore.java, closure/presentation/ClosureController.java, templates/registration/closure/list.html. Sửa RequestService.java, RequestStore.java và GroupFlowTest.java để kiểm tra lại chủ đề khi gửi, lưu HTML test đã loại CSRF và thử các trạng thái lời mời.
- **Kiểm thử** · npm run build:css và mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify đạt 174/174, 0 lỗi, 0 bỏ qua. Playwright chạy Chrome ẩn trên tám trang HTML do MockMvc xuất, 390 và 1440 px, không tràn chiều ngang ở các khung đã đo. Ảnh và HTML cục bộ trong target/ui-08/m2-* là dữ liệu test, không commit.
- **Tiếp theo** · Bổ sung AT20.5 và AT19.2, kiểm tra lại nhánh quyết định thiếu thời gian.
- **Ảnh hưởng liên module** · Không thay contracts, migration, stub hoặc vùng chung.

### 2026-12-30 09:37 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing
- **Phạm vi** · UC-025, UC-063, UC-058, FR03/06, BR04/08/20, AT19.2 và AT20.5. Giữ hồ sơ và ghi ngoại lệ một lần khi thời lượng không đủ, hỗ trợ nhập hạn riêng, giữ thành viên khi thay đại diện đặc biệt.
- **Tệp** · Sửa review/application/ReviewService.java, review/infrastructure/ReviewStore.java, templates/registration/review/list.html, GroupFlowTest.java, docs/modules/registration/REQUIREMENTS.md và nhật ký này.
- **Kiểm thử** · npm run build:css, mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify đạt 175/175, 0 lỗi, 0 bỏ qua. M2 có 7 test chính sách và 9 test luồng. Chrome kiểm tra lại 8 trạng thái ở 390 và 1440 px không phát hiện tràn ngang. Test sử dụng PostgreSQL 18.7 và giả lập hợp đồng Academic, Assessment.
- **Tiếp theo** · Chờ thống nhất Huy về thay stub và tích hợp provider M2 cho sáu Query, hai Command. Cần thử với phiên thật, dữ liệu từ M1/M3, kiểm thử riêng đổi GVHD giữa lúc chấm, thời hạn riêng, giao dịch đồng thời và các ca AT còn lại. Kết quả verify chưa phải nghiệm thu đủ 20 UC.
- **Ảnh hưởng liên module** · Không thay contracts, migration, stub hoặc vùng chung.

### 2026-12-30 09:59 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing
- **Phạm vi** · Sáu Query và hai Command M2, UC-010, UC-023–027, UC-065–066, FR02–07/09/11/12/15, BR01–10/17–25, AT03–06/09–13/18–22.
- **Tệp** · Thêm registrationrequest/infrastructure/RegistrationReader.java, ProjectTransitions.java, closure/infrastructure/ExceptionCommands.java, sửa GroupFlowTest.java. Chạy trực tiếp trong test, chưa đăng ký Spring bean. StudentSummary cần nguồn studentCode được Academic cấp quyền. Các lệnh cần xác thực minh chứng chấm và sự kiện tự động từ module chủ trì.
- **Kiểm thử** · mvnw.cmd -Dtest=GroupFlowTest,ContractSurfaceTest,ProviderSelectionTest,RegistrationConsumerTest test đạt 18/18, không lỗi, không bỏ qua. Kiểm tra PostgreSQL với đầu vào giả lập tại biên Academic và Assessment.
- **Tiếp theo** · Bổ sung kiểm tra ranh giới thời gian, ngoại lệ mất đề tài, cạnh tranh ghi. Phối hợp Huy trước khi thay provider.
- **Ảnh hưởng liên module** · Không thay contracts, migration, stub hoặc vùng chung.

### 2026-12-30 10:05 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing
- **Phạm vi** · UC-013/015/017/022–027/052/063/065, FR03–07/15, BR01–10/18–20/23, AT02–06/19–20/22. Khi duyệt cùng đề tài, kiểm tra cả hai phản hồi để phát hiện lỗi khóa. Tuần tự hóa theo danh sách lớp trước khi khóa dự án và đề tài. Chặn việc kết thúc do mất đề tài. Tách quy tắc hạn gửi lại, đối chiếu phiên bản chấm trước khi chuyển GVHD.
- **Tệp** · ReviewService, ReviewStore, ReviewController, ResubmissionWindow, ClosureStore, ClosureService, RequestService, AssignmentService, các trang review/list, closure/list, registration-request/form, GroupFlowTest, ResubmissionWindowTest.
- **Kiểm thử** · mvnw.cmd -Dtest=GroupFlowTest,GroupSizePolicyTest,ResubmissionWindowTest test. Lượt 27/27 phát hiện PessimisticLockingFailureException qua log. Sau sửa đạt 31/31, 0 lỗi, 0 bỏ qua, không còn lỗi này. Đang thử thêm mốc thời gian cố định và thao tác song song.
- **Tiếp theo** · Chạy lại kiểm thử toàn dự án sau khi bổ sung các ca giao hạn, xét cuối đợt và cảnh báo UI06.
- **Ảnh hưởng liên module** · Không thay contracts, migration, stub hoặc vùng chung.

### 2026-12-30 15:31 (+07:00) · Nguyễn Đức Vinh · feat/registration/group-sizing
- **Phạm vi** · UC-013/015/017/022–027/052/063/065, FR03–07/15, BR01–10/18–20/23, AT02–06/19–20/22. Kiểm tra nhận lời mời khi khóa hoặc giải tán nhóm, đổi đại diện, cảnh báo thiếu đề tài, hạn gửi lại, gia hạn đồng thời với kết thúc, chuyển GVHD, hồ sơ đã duyệt và sinh viên đã rời nhóm.
- **Tệp** · src/test/java/vn/edu/ptit/courseproject/registration/group/GroupFlowTest.java, docs/modules/registration/plans/01-registration.md. Bổ sung đối chiếu nhóm AT và phạm vi kiểm tra.
- **Kiểm thử** · npm run build:css và mvnw.cmd -B -ntp -Duser.timezone=Asia/Ho_Chi_Minh verify thành công, 202/202, 0 lỗi, 0 bỏ qua. M2 gồm 33 lượt GroupFlowTest, 7 GroupSizePolicyTest và 3 ResubmissionWindowTest. PostgreSQL qua Testcontainers, giả lập phụ thuộc Academic và Assessment. Chrome đo 8 HTML kết xuất ở 390 và 1440 px, không thấy tràn ngang tại các vùng đã kiểm tra. Chưa nghiệm thu E2E liên module.
- **Ảnh hưởng liên module** · Giữ nguyên contracts, migration, stub và vùng dùng chung. Sáu Query và hai Command M2 được kiểm tra trực tiếp, chưa chọn làm provider chạy thật.
- **Tiếp theo** · Phối hợp Huy và Nhi về nguồn mã sinh viên, minh chứng chấm và quyền xử lý sự kiện. Đổi provider đồng bộ rồi kiểm thử từ đăng nhập và dashboard đến kết thúc lớp.

### 2026-12-30 21:42 (+07:00) · Nguyễn Đức Vinh · vinh-branch
- **Phạm vi** · Bàn giao A1–A9 và B1–B4, UC-010/013/015/018/022–027/052/058/063/065/066, FR03–07/15, BR01–10/18–20/23–24, AT02–06/19–20/22. Sửa các luồng nội bộ M2 trên nền f9f1084.
- **Nhóm và danh sách** · GroupService.java, GroupStore.java, RosterService.java, RosterStore.java, RosterController.java. Khóa theo lớp kể cả danh sách rỗng, kiểm tra người thay, phân biệt nhóm nháp đã kết thúc và thành viên chính thức, dùng lại ngoại lệ đang mở và giải quyết khi đủ điều kiện.
- **Đăng ký và duyệt** · RequestService.java, RequestStore.java, RequestController.java, RegistrationReader.java, TopicService.java, TopicController.java, ReviewService.java, ReviewStore.java, ReviewController.java. Lưu nháp đề xuất sau từ chối, đồng bộ đề tài, xét quá hạn, giữ lịch sử hạn riêng, kiểm tra đề tài của lần gửi hiện hành, sửa thống kê và quyền GVHD cuối.
- **Phân công và đối chiếu** · AssignmentService.java, AssignmentStore.java, AssignmentController.java, ClosureService.java, ClosureStore.java, ClosureController.java, ExceptionCommands.java. Kiểm tra tải khi ghi đồng thời, tách lỗi nhập khỏi thông báo thành công, lưu bằng chứng JSON và kiểm tra hạn của quyết định hiện hành.
- **Giao diện** · StaffPages.java, templates/registration/{assignment,closure,enrollment,review}/list.html và registration-request/form.html. Hiển thị giờ Việt Nam, họ tên sinh viên, trạng thái và lựa chọn hợp lệ. Giữ dữ liệu khi lỗi.
- **Kiểm thử** · GroupFlowTest.java thêm 11 ca và mở rộng các ca cũ. npm run build:css thành công. mvnw.cmd -B -ntp -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=ContractSurfaceTest,ProviderSelectionTest,RegistrationConsumerTest,DatabaseStartupTest,GroupSizePolicyTest,ResubmissionWindowTest,GroupFlowTest test đạt 62/62, 0 lỗi, 0 bỏ qua. PostgreSQL 18.7 qua Testcontainers. Chrome đo 8 trạng thái HTML tại 390 và 1440 px, không tràn ngang tại các vùng đã đo.
- **Ảnh hưởng liên module** · Không thay contracts, migration, cấu hình, vùng dùng chung hoặc stub. Chưa đăng ký bean cho ba lớp triển khai hợp đồng. Academic và Assessment giả lập tại biên trong GroupFlowTest.
- **Tiếp theo** · Chạy verify toàn dự án. Khi tích hợp, phối hợp Huy về thứ tự khóa M1 và M2, minh chứng cơ hội nộp và các phụ thuộc liên module.

### 2026-12-30 21:42 (+07:00) · Nguyễn Đức Vinh · vinh-branch
- **Phạm vi** · Kiểm chứng A1–A9, B1–B4, UC-010/013/015/018/022–027/052/058/063/065/066, FR03–07/15, BR01–10/18–20/23–24, AT02–06/19–20/22. Chỉ ghi nối MODULE2.md sau lần chạy cuối.
- **Kết quả** · npm run build:css và mvnw.cmd -B -ntp -Duser.timezone=Asia/Ho_Chi_Minh verify thành công, 213/213, 0 lỗi, 0 bỏ qua, gồm 54 lượt M2. git diff --check không có lỗi. git diff --name-only main chỉ ghi nhận tệp thuộc registration.
- **Ảnh hưởng liên module** · Không đổi contracts, migration, vùng chung hay stub.
- **Tiếp theo** · Bàn giao Huy kiểm tra tích hợp với provider thật và chạy E2E liên module.

### 01/01/2027 12:18 (Asia/Ho_Chi_Minh) · Huy · Tích hợp bản 2 trên 4e25966

**M2 · UC-010, UC-012, UC-020, UC-047, UC-059, FR02–05, FR12, BR02, BR15, BR19, AT18–20.** RegistrationReader cắt vòng kiểm tra sinh viên, cấp danh sách lớp và nhóm theo phiên. RegistrationProviderBeans giới hạn sự kiện hệ thống, phân biệt đề nghị với quyết định và bỏ đọc trực tiếp mã từ student_profiles. RosterService, enrollment/list.html nhận mã sinh viên. EnrollmentQuery, StudentProject (mới), EnrollmentQueryStub, REGISTRATION_CONTRACTS.md và GroupFlowTest đồng bộ.

- Phạm vi chung đã được Huy đồng ý. SecurityConfig mở GET và POST /login, giữ CSRF. DevStubConfiguration bỏ đăng ký 9 stub. Sửa WebSecurityTest, UiResourceTest, ProviderSelectionTest, ConsumerExpectations, ContractSurfaceTest và public-api.txt (18 interface, 63 phương thức). Thêm ThreeModuleContextTest chạy web thật bằng MockMvc và PostgreSQL 18.7. Không đổi migration.
- Đã chạy `npm run build:css`. Lượt đầu 13 ca M1–M2 lỗi trùng AccountQuery, sau tách context đạt 13/13. Các lượt Maven theo mẫu `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=..." test`. Nhóm `ThreeModuleContextTest,GroupFlowTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,TopicAndRegistrationLookupServiceTest,M1M2EndToEndFlowIntegrationTest,M1M2ConcurrencyIntegrationTest,M1M2SeedCpm01IntegrationTest,M1M2WebMvcIntegrationTest,AccountManagementIntegrationTest` đạt 80/80, 0 lỗi, 0 bỏ qua. Trước đó `-Pdev` nhóm `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,AssessmentConsumerTest,RegistrationConsumerTest,PublishedResultQueryIntegrationTest,ConsumerSeedParityTest,RubricIntegrationTest,M1M2EndToEndFlowIntegrationTest` đạt 31/31. Hai lượt có ca trùng. Ca mới tạo lớp từ đầu ở lượt sau thất bại khi đọc stamp rỗng của danh sách chưa có người, đang kiểm tra lại.
- Còn đối chiếu luồng từ lớp mới qua công bố, đóng lớp, giao dịch, trình duyệt, hai môi trường và phục hồi. Chưa tính đạt toàn bộ 130 AT.

### 01/01/2027 12:45 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Tích hợp bản 2

**M2 · UC-012–026, UC-063–066, FR03–06, FR14–15, BR08, BR19–21, BR24, AT06.10, AT07, AT20–22.** AssignmentStore và AssignmentService yêu cầu có căn cứ của giảng viên sau khi khắc phục thiếu năng lực. AssignmentQuery, AssignmentQueryStub, AssignmentOption, TopicSummary, RegistrationReader trả lựa chọn phân công đúng quyền và tên nhóm đề xuất. Tách chứng cứ khỏi RegistrationProviderBeans. Thêm ProjectLockCommand, JdbcProjectLocks, AssessmentProject, mở rộng ProjectQuery, ProjectQueryStub, REGISTRATION_CONTRACTS.md để M2 giữ khóa hồ sơ và lọc quyền trước khi trả dữ liệu cho M1. Lấy mã, tên sinh viên theo lô qua M3.

- Huy đã duyệt cả ba module, Security, kiểm thử chung, hợp đồng và gỡ 9 stub. Đợt này không gỡ thêm bean, không sửa migration. Sửa ThreeModuleContextTest, ContractSurfaceTest và public-api.txt từ 18 interface/64 phương thức sau khi bổ sung phân công lên 20/70 sau khi chuyển SQL. Kiểm tra phiên thật bằng MockMvc và PostgreSQL 18.7, tách khỏi nhóm kiểm thử dùng phiên dựng sẵn.
- Dùng `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=..." test`. Sau sửa stamp rỗng, `-Pdev ThreeModuleContextTest#newClassToStudentGroup` 1/1. Các nhóm sau có ca trùng nhau, mỗi nhóm 0 lỗi và 0 bỏ qua.
  - `ThreeModuleContextTest,ThreeModuleProjectFlowTest,M1M2EndToEndFlowIntegrationTest,LookupReportDashboardIntegrationTest,CatalogAndClassIntegrationTest` 19 ca đạt.
  - `ThreeModuleProjectFlowTest,ThreeModuleContextTest,ClassLifecycleIntegrationTest,GroupFlowTest` 64 ca đạt.
  - `ThreeModuleConcurrencyTest,ThreeModuleContextTest,LookupReportDashboardIntegrationTest,ResultReportServiceTest,MilestoneWebMvcTest` 19 ca đạt.
  - `-Pdev ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest` 21 ca đạt.
  - `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,GroupFlowTest,TopicAndRegistrationLookupServiceTest` 66 ca đạt.
- `ThreeModuleContextTest` với `-Pdev -Dspring.profiles.active=dev` và `-Pdemo -Dspring.profiles.active=docker` đạt 6/6 mỗi lượt trước đợt tách SQL. `npm run test:ui` đạt 160 kiểm tra bản xem trước. `mvnw.cmd clean`, `npm ci`, `npm run build:css`, `mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify` chạy 474 ca, 468 đạt, 1 thất bại, 5 lỗi, không bỏ qua. LoginTemplateTest sửa kỳ vọng GET /login khi không có datasource, đạt lại 3/3. SemesterExampleConfig tách bộ ghi thử và quét đủ repository JPA sau khi phát hiện thiếu JpaMilestoneRepository, SemesterExampleTest đạt lại 5/5.
- Sau tách SQL, `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,GroupFlowTest,TopicAndRegistrationLookupServiceTest,ThreeModuleProjectFlowTest,ThreeModuleConcurrencyTest,M1M2EndToEndFlowIntegrationTest,MilestoneServiceIntegrationTest,SubmissionQueryIntegrationTest` đạt 100/100. Bộ chọn có thêm tên PublicationServiceIntegrationTest không khớp lớp nào, kiểm tra riêng PublicationWorkflowIntegrationTest ở lượt tiếp. Tiếp tục kiểm tra lịch chạy nền, gói Docker và lượt verify bổ sung Huy đã đồng ý.

### 01/01/2027 12:56 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Kết quả xác minh

**M2 · UC-012–026, UC-063–066, FR03–06, BR01–10, BR20, AT02–06, AT18–20, AT22.**

- Cập nhật ThreeModuleContextTest chờ Spring chạy lịch trên luồng nền, chu kỳ thử 500 ms. Nhóm `-Pdev -Dtest=ThreeModuleContextTest,ThreeModuleProjectFlowTest,PublicationWorkflowIntegrationTest,PublicationSeedIntegrationTest,SubmissionClassReportIntegrationTest,ProviderSelectionTest,ContractSurfaceTest,RegistrationConsumerTest,AssessmentConsumerTest,AcademicConsumerTest test` đạt 31/31. Lượt toàn bộ bổ sung sau clean và dựng CSS đạt 471/474, 2 thất bại và 1 lỗi ở DockerStorageStartupTest, không bỏ qua. Sửa MilestoneProviderBeans và JdbcAssessmentEvidence để đăng ký bộ kiểm chứng khi đủ phụ thuộc, kể cả context không có web, tránh tạo trong chế độ tắt datasource. `-Pdev -Dtest=DockerStorageStartupTest test` đạt 3/3.
- Sau sửa, `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=DockerStorageStartupTest,DatabaseStartupTest,SeedModeTest,ProviderSelectionTest,ContractSurfaceTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,WebSecurityTest,ThreeModuleContextTest,ThreeModuleProjectFlowTest,ThreeModuleConcurrencyTest,M1M2EndToEndFlowIntegrationTest,MilestoneQueryIntegrationTest,SemesterExampleTest,LoginTemplateTest" verify` đạt 65/65, 0 lỗi, 0 bỏ qua. Gói JAR chính thức có JdbcAssessmentEvidence và JdbcProjectLocks, không thấy seed, stub hay dữ liệu CPM01 trong BOOT-INF/classes. Tổng hợp báo cáo mới nhất của 95 lớp đạt 474/474 qua nhiều lượt. Theo yêu cầu của Huy không chạy lại toàn bộ lần thứ ba.
- AT01, AT15–17, NFR04–05. Chạy `docker compose up -d --build --wait` với project riêng, Development dùng `docker compose up -d --wait postgres` và `.\mvnw.cmd -B -ntp -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"`. Chrome 390 px kiểm tra đăng nhập theo vai trò, điều hướng, lịch sử, CSV, tải bài và chặn phiên đổi mật khẩu. Trên lớp thử, Esc/Hủy trả tiêu điểm không POST, xác nhận tạo đúng một POST được chặn tại trình duyệt. Phục hồi pg_dump và kho tệp ở bộ Docker riêng với seed tắt, Flyway 016, 6 bảng đã công bố, SHA-256 khớp 26/26 tệp, tải lại một bài qua HTTP khớp. Trước lần thay đổi đăng ký bean cuối, đo trang 20 đề tài với 20 phiên, 10 lớp × 50 sinh viên, 200 lượt đọc sau làm nóng, p95 397 ms. Docker Linux 8 CPU, khoảng 15,5 GiB. Đây là số đo tham khảo. Đã dừng các container thử, giữ volume.
- Thay đổi chung đã duyệt, không thêm migration, hợp đồng hoặc gỡ thêm stub trong đợt xác minh. Giữ checkbox. Cần tiếp tục nghiệm thu trọn hành trình UI01–UI11 từ lớp mới tới đóng lớp, toàn bộ nhánh của 130 AT và kiểm tra đầy đủ sau phục hồi.


### 2027-01-01 14:18 (+07:00) · Trần Huy · Khắc phục sau kiểm tra tích hợp 3 module (M2)
- **Công việc / Mã liên quan**: Đồng bộ nhóm menu `Tổng quan` và menu tài khoản (`/profile`, `/change-password`) trên `StaffPages`, `GroupController`, `RequestController`; bổ sung kiểm tra quyền trước chuyển kiểu ID (`403` trước `400`) trên 7 controller M2 (`Roster`, `Topic`, `Review`, `Assignment`, `Closure`, `Group`, `Request`) · `UC-010`, `UC-012`–`UC-018`, `UC-022`–`UC-027`, `UC-052`, `UC-058`, `UC-063`, `UC-065`–`UC-067`, `AT13`, `AT17`.
- **Tệp tạo/sửa/xóa**:
  - Sửa `registration/review/application/StaffAccess.java` (thêm `requireRole(boolean office)`).
  - Sửa `registration/group/application/GroupService.java` và `registration/registrationrequest/application/RequestService.java` (thêm `requireStudent()`).
  - Sửa `registration/review/presentation/StaffPages.java`, `registration/group/presentation/GroupController.java`, `registration/registrationrequest/presentation/RequestController.java` (thêm nhóm `Tổng quan` + menu tài khoản).
  - Sửa 7 controller M2 (`RosterController`, `TopicController`, `ReviewController`, `AssignmentController`, `ClosureController`, `GroupController`, `RequestController`): đổi `@PathVariable` ID sang `String`, gọi `requireRole` / `requireStudent` trước `StaffAccess.id(...)`.
- **Ảnh hưởng liên module**: Không đổi `contracts/`, `public-api.txt` (20 interface / 70 phương thức), migration `V001`–`V016`, `DevStubConfiguration`, `shared/`, `layouts/` hay `fragments/`; `0` annotation `@Primary` trong `src/main/java`.
- **Kết quả kiểm thử**:
  - Bộ kiểm thử chuẩn (22 lớp, PostgreSQL 18.7 Testcontainers, `-Duser.timezone=Asia/Ho_Chi_Minh`): **131/131 đạt (0 lỗi, 0 bỏ qua)** gồm `GroupFlowTest` (45/45), `M1M2WebMvcIntegrationTest`, `ThreeModuleContextTest` (7/7), `ThreeModuleProjectFlowTest`, `ThreeModuleConcurrencyTest`, `ContractSurfaceTest`, `ProviderSelectionTest`.
  - Bộ kiểm thử `-Pdev -Dspring.profiles.active=dev`: **11/11 đạt (0 lỗi, 0 bỏ qua)**.
- **Việc tiếp theo / cần phối hợp**: Tiếp tục nghiệm thu trình duyệt thủ công và các nhánh `AT` còn lại trên bản tích hợp.


### 2027-01-01 17:12 (+07:00) · Trần Huy · Hoàn thiện M4 (dọn stub M2 cũ & nghiệm thu E2E 3 module)
- **Công việc / Mã liên quan**: Dọn các tệp stub M2 cũ không còn dùng trong `src/dev/java/.../support/stubs/registration/` và chạy kiểm chứng E2E trình duyệt + 3 chế độ build cho toàn bộ hành trình `UI05`–`UI07` · `UC-012`–`027`, `UC-057`–`067`, `UC-069`–`070`, `AT01`–`AT12`, `AT21`.
- **Tệp tạo/sửa/xóa**: Xóa 5 tệp stub cũ (`AssignmentQueryStub`, `BusinessExceptionQueryStub`, `EnrollmentQueryStub`, `GroupQueryStub`, `ProjectQueryStub`) trong `src/dev/java/vn/edu/ptit/courseproject/support/stubs/registration/` (giữ nguyên `DevStubConfiguration.java` và `support/seed/*`). Tạo biên bản chung `docs/testing/2027-01-01-tich-hop-3-module-v1.0.md`. Không sửa mã nguồn `src/main/java` hay template thuộc M2 trong lượt này.
- **Ảnh hưởng liên module**: Không thay đổi `contracts/`, `public-api.txt` (20 interface / 70 phương thức), migration `V001`–`V016`, `DevStubConfiguration` hay vùng dùng chung. `0` annotation `@Primary`.
- **Kết quả kiểm thử thực tế**:
  - E2E Chrome thực tế (`ThreeModuleBrowserScenario`, 46 trang × 2 viewport `1280×800`, `390×844`): **92/92 checks OK**, `errors: []` (gồm `admin-enrollment`, `coord-topic`, `coord-review`, `coord-assignment`, `coord-closure`, `student-active-group`, `student-active-topics`).
  - `-Pdev`: **11/11 đạt** · `-Pdemo`: **9/9 đạt** · `prod verify`: **95 lớp · 480/480 đạt** (gồm `GroupFlowTest` 45/45, `GroupSizePolicyTest` 7/7, `ResubmissionWindowTest` 3/3, `ThreeModuleContextTest` 7/7).
- **Việc tiếp theo / cần phối hợp**: Nguyễn Đức Vinh rà soát biên bản nghiệm thu `docs/testing/2027-01-01-tich-hop-3-module-v1.0.md` trước khi nhóm commit/chốt bàn giao v1.0.

## 01/01/2027 20:14 +07:00 · Trần Huy · Huy · Bổ sung nghiệm thu xuyên module

- UC-010, FR02–FR07, FR15, BR04–BR08, BR20, BR23, AT04.1/3/5, AT19.1/3/11, AT20.7/11, AT22.2. Trước M4 sửa RequestController.java và registration-request/form.html hiển thị hạn nhóm tại Việt Nam, bỏ nhắc khóa lần đầu khi gửi lại. GroupFlowTest kiểm tra hạn và thành viên đã khóa. Chrome ATMORE nhận đúng hạn riêng, ATRACE chặn ghi sau đóng.
- Maven test với -Dtest=GroupFlowTest#at04_5_specialDueAllowsResubmissionAtTheLastSecond,LookupReportDashboardIntegrationTest#uc043Uc045Uc047Uc068DashboardRendersRoleScopedAggregates đạt 2/2. at19_1AndAt19_3LockedMembersSurviveWithdrawal đạt trong nhóm 3/4, ca lỗi thuộc SQL kiểm thử M1 đã sửa và đạt riêng.
- Sau M4 sửa RosterService.java kiểm tra lại định danh, loại và trạng thái tài khoản người thay trước khi chuyển bắt buộc. GroupFlowTest thêm ca tài khoản bị khóa giữa chừng, người ngoài và sai quyền, đề tài sau hạn, giải phóng suất khi đủ định mức.
- `.\mvnw.cmd -B -ntp -Pdev "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=GroupFlowTest#at19_11MandatoryTransferRechecksStudentAfterFormWasOpened+at19_11OutsiderAndLecturerCannotForceTransfer+at04_3RejectedProposalCannotChangeAfterDeadline" test` đạt 2/3, ca tài khoản bị khóa trả 302 sai. Sau sửa chạy riêng at19_11MandatoryTransferRechecksStudentAfterFormWasOpened đạt 1/1, gồm cả thử lại khi mở khóa. `.\mvnw.cmd -B -ntp -DskipTests package` thành công, bytecode RosterService trong JAR khớp bản biên dịch.
- Sau M4 chạy riêng `.\mvnw.cmd -B -ntp -Pdev "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ThreeModuleProjectFlowTest#at14_2BrokenUploadAndAt09_2At22_3At06_4AfterGrading,GroupFlowTest#at22_2MissingFinalReleasesOneSlotAtCapacity" test`. M1 đạt 1, M2 lỗi thiết lập Mockito gọi đồng hồ trong khi khai báo mock. Tách thời điểm và chạy riêng GroupFlowTest#at22_2MissingFinalReleasesOneSlotAtCapacity đạt 1/1. Không bỏ qua.
- Không đổi hợp đồng, migration, stub hay vùng dùng chung sản xuất trong đợt nghiệm thu. Có dùng kiểm thử tích hợp chung. Dùng lại báo cáo 480/480 prod của Huy trước các ca mới, không chạy lại toàn bộ. Không cần phối hợp thêm cho các lỗi đã sửa. Giữ nguyên checkbox.

## 02/01/2027 01:18 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Giao diện máy tính

- Chỉnh nhãn đề tài, nhóm, lịch sử đăng ký, xét duyệt và số lần sửa. Thêm proposal.js cho trang đề xuất. Giữ nguyên điều kiện xác nhận giảng viên hướng dẫn.
- Phạm vi đối chiếu UC-010, FR02–07, FR15, BR04–08, BR20, BR23, AT04.1/3/5, AT06.10, AT19.1/3/11, AT20.7/11, AT22.2.
- Người dùng đã duyệt phối hợp cả ba module và phần chung, sau đó giới hạn nghiệm thu trên máy tính. Giữ bản gốc 1.3 trong plan/. Danh sách dùng chung ghi ở MODULE1.md. Không thay đổi hợp đồng, migration, stub hoặc xác thực.
- Tệp thay đổi trong đợt này, không xóa tệp
  - src/main/java/vn/edu/ptit/courseproject/registration/assignment/application/AssignmentService.java
  - src/main/java/vn/edu/ptit/courseproject/registration/closure/infrastructure/ClosureStore.java
  - src/main/java/vn/edu/ptit/courseproject/registration/closure/presentation/ClosureController.java
  - src/main/java/vn/edu/ptit/courseproject/registration/enrollment/application/RosterService.java
  - src/main/java/vn/edu/ptit/courseproject/registration/review/presentation/StaffPages.java
  - src/main/resources/static/js/registration/proposal.js
  - src/main/resources/templates/registration/assignment/list.html
  - src/main/resources/templates/registration/closure/list.html
  - src/main/resources/templates/registration/enrollment/list.html
  - src/main/resources/templates/registration/group/detail.html
  - src/main/resources/templates/registration/registration-request/form.html
  - src/main/resources/templates/registration/review/list.html
  - src/main/resources/templates/registration/topic/list.html

- Kiểm tra chung trên môi trường thử riêng. npm.cmd run build:css thành công, npm.cmd run test:ui đạt 160 kiểm tra. Maven theo nhóm có giao nhau, nhóm web và tích hợp đạt 151/151, sau đó các nhóm liên quan đạt 44/44 và 42/42, không bỏ qua.
- .\mvnw.cmd -B -ntp -Pdev -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=MilestoneSchedulePolicyTest,MilestoneWebMvcTest,GradingWebMvcTest,PublicationWebMvcTest,GroupFlowTest,AccountManagementIntegrationTest,LookupReportDashboardIntegrationTest test đạt 78/79, lỗi câu thông báo xác nhận. Sau khi chỉnh, chạy lại với -Dtest=GroupFlowTest#at06_10_verifiedScheduleAndSpecialTransferRollback đạt 1/1, không lỗi, không bỏ qua.
- Chrome qua Playwright ở 1024, 1280, 1366, 1440 và 1920 px. 290 lượt kiểm tra bố cục và 20 thao tác bàn phím đạt. Truy cập trực tiếp lớp ngoài quyền trả 403. Kiểm tra bổ sung bằng sinh viên đúng lớp đạt 65/65, hiển thị hạn riêng của nhóm.
- Chưa chạy toàn bộ bộ kiểm thử hoặc triển khai lên phiên đang dùng. Tiếp theo đối chiếu trực quan trên máy tính khi nghiệm thu cùng nhóm.

## 02/01/2027 11:09 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Giao diện máy tính

Kế hoạch plan/2027-01-02-ke-hoach-khac-phuc-18-van-de-giao-dien.md · UC-013, UC-015, UC-023, UC-026–027 · FR03, FR05, FR07 · BR03–10, BR24 · AT02–06, AT19–20

- Mục 2, 3, 17. Sinh viên vào hồ sơ từ lớp đang chọn. L03 còn biểu mẫu, L06 chỉ đọc bản đã gửi và có liên kết lịch sử. Kiểm tra quyền và hạn gửi lại theo trạng thái. GroupFlowTest, ThreeModuleProjectFlowTest.
- Mục 10. Trưởng nhóm L03 mở danh sách mời. Người có thể mời và lời mời đang chờ đều có họ tên và mã sinh viên, lần lượt SV56 và SV55. GroupFlowTest.
- Mục 15. Giảng viên L05 vào Phân công thấy định mức, số nhóm đang nhận, đề tài, trạng thái và thao tác đổi giảng viên trên từng hàng. ThreeModuleProjectFlowTest.

Tệp sửa trong đợt này (phần dùng chung và dữ liệu mẫu liệt kê tại MODULE1.md)

- src/main/java/vn/edu/ptit/courseproject/registration/assignment/application/AssignmentService.java
- src/main/java/vn/edu/ptit/courseproject/registration/assignment/infrastructure/AssignmentStore.java
- src/main/java/vn/edu/ptit/courseproject/registration/group/application/GroupService.java
- src/main/java/vn/edu/ptit/courseproject/registration/group/presentation/GroupController.java
- src/main/java/vn/edu/ptit/courseproject/registration/registrationrequest/application/RequestService.java
- src/main/java/vn/edu/ptit/courseproject/registration/registrationrequest/infrastructure/RequestStore.java
- src/main/java/vn/edu/ptit/courseproject/registration/registrationrequest/presentation/RequestController.java
- src/main/java/vn/edu/ptit/courseproject/registration/review/presentation/StaffPages.java
- src/main/resources/templates/registration/assignment/list.html
- src/main/resources/templates/registration/group/detail.html
- src/main/resources/templates/registration/registration-request/form.html

- Phối hợp cả ba module và phần giao diện dùng chung theo phê duyệt của Huy. Không đổi contracts, migration, schema, cơ chế xác thực hay stub.
- Kết quả chung, chỉ tính một lần cho cả ba module. .\mvnw.cmd -B -ntp -Pdev -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=<nhóm liên quan> test. Đợt đầu 118/122, đã sửa bốn lỗi và kiểm tra lại nhóm liên quan 37/37. Đợt cuối 97/97. Tổng hợp báo cáo mới nhất của từng lớp trong target/dev/surefire-reports từ 01:43 có 25 lớp, 184 đạt, 0 lỗi, 0 bỏ qua. Chưa chạy toàn bộ bộ kiểm thử.
- npm.cmd run build:css thành công, npm.cmd run test:ui đạt 160 lượt. Chrome với dữ liệu tách biệt ghi nhận 143 lượt mở trang trên 6 tài khoản, không tràn ngang. Sáu màn hình mẫu kiểm tra thêm ở 125% và 150% với giảm chuyển động, 12/12 không tràn ngang.
- Còn nghiệm thu trực quan trên dữ liệu máy hiện tại. Chưa kiểm tra mọi tổ hợp dữ liệu và mức phóng trên từng trang thật. Chỉ thay dữ liệu cũ khi được duyệt riêng.
