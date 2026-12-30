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
