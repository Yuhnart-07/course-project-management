# Kế hoạch khắc phục M1 · Lịch nộp và gia hạn

**Bản 1.0 · 29/12/2026 · Trần Huy · Đề xuất để rà soát, chưa triển khai**

**Mục tiêu** — Mỗi lần đổi lịch phải bảo toàn lịch hiệu lực của các nhóm. Giảng viên phụ trách có thể xác minh cơ hội nộp trên UI08, kể cả khi giữ lịch hiện hành. UI07, UI08 và bốn phương thức của `MilestoneQuery` phải cho kết quả nhất quán theo quyền.

**Phạm vi** — Sửa chức năng đang có của `assessment/milestone` trên Java 17, Spring Boot 4.2.0, Thymeleaf, Tailwind và PostgreSQL 18.7. Dùng lại service, chính sách miền, hợp đồng và giao dịch hiện có. Khi triển khai, thực hiện lần lượt theo `superpowers:executing-plans` và chỉ dẫn của dự án. Các ô dưới đây theo dõi công việc kỹ thuật riêng của bản kế hoạch này.

**Mốc đối chiếu** — Nhánh `main`, HEAD `6027bb5` và các tệp milestone cục bộ chưa được Git theo dõi. Chỉ checkout HEAD sẽ thiếu mã đang xét. Trước khi làm, đối chiếu lại tệp cục bộ, thay đổi sau ngày lập, AGENTS áp dụng và tài liệu bắt buộc. Giữ riêng [kế hoạch triển khai ban đầu](2026-12-29-submodule-1-milestone.md) và [nhật ký M1](../MODULE1.md).

## 1. Căn cứ và giới hạn trách nhiệm

- [Phân công 5.0](../../../../REQUIREMENTS.md), [ranh giới 1.1](../../../architecture/MODULE_BOUNDARIES.md), [cấu trúc](../../../architecture/ARCHITECTURE_MAP.md) và [phối hợp Git](../../../guides/GIT_WORKFLOW.md) §3.
- RULE_ver12 §§3.3, 3.9–3.10, 3.13, 3.18, 14.4, 16.6–16.8, 16.11. Xem [quyền](../../../business/01-ACTORS_AND_PERMISSIONS.md), [luồng](../../../business/06-BUSINESS_FLOWS.md), [ngoại lệ](../../../database/DATABASE.md#exceptions) và [từ điển dữ liệu](../../../database/DATA_DICTIONARY.md) phần `milestones`, `milestone_extensions`.
- [UC-028, UC-029, UC-030, UC-064, UC-069](../../../business/modules/assessment.md), [FR08, BM08](../../../business/03-FUNCTIONAL_REQUIREMENTS.md), BR11–13, BR19–20, NFR05, NFR08. Áp dụng [Base UI](../../../../design-system/MASTER.md), [hướng dẫn giao diện](../../../guides/FRONTEND_GUIDE.md) và [fragment](../../../guides/UI_COMPONENTS.md).
- [MilestoneQuery](../../../contracts/ASSESSMENT_CONTRACTS.md), [Registration](../../../contracts/REGISTRATION_CONTRACTS.md), [Academic](../../../contracts/ACADEMIC_CONTRACTS.md), [thứ tự khóa và giao dịch](../../../contracts/CROSS_MODULE_TRANSACTIONS.md). Đối chiếu [ca M1](../../../testing/assessment.md), [ma trận AT](../../../testing/ACCEPTANCE_MATRIX.md) và [hướng dẫn kiểm thử](../../../testing/TESTING_GUIDE.md).

Huy xử lý lịch, phần UI08 về mốc, phần lịch của nhóm trên UI07, lời gọi hợp đồng và kiểm thử M1. Giữ nguyên chữ ký công khai, `public-api.txt`, V001–V016, cấu hình, bảo mật chung, stub dev và mã M2/M3. Chỉ dùng fake trong kiểm thử M1. Chưa có căn cứ cần migration mới.

## 2. Năm điểm phải chứng minh

| Phát hiện qua đọc mã | Nguy cơ cần tái hiện | Công việc |
|---|---|---|
| `updateMilestone` chuyển các mốc gốc sang `validateMilestoneFields`. `evaluateConsistency` có nhánh thay trực tiếp lịch dự kiến. | Lịch lớp đúng nhưng một nhóm sai thứ tự, hoặc lịch hợp lệ bị từ chối vì bỏ qua gia hạn chung. | 1 |
| `evaluateOpportunity`, `verifySubmissionOpportunity` và `tryResolveOpportunityException` chủ yếu dựa vào hạn cuối kỳ. | Một mốc tiến độ chịu ảnh hưởng vẫn mất cơ hội nộp khi ngoại lệ đã bị đóng. | 2 |
| Controller có POST xác minh nhưng UI08 hiện chỉ có nhãn và ô chọn khi gia hạn. | Giảng viên chưa thể xác minh giữ nguyên lịch qua giao diện. | 3 |
| Biểu mẫu hiện thiếu định danh phân công và ngoại lệ mà giảng viên vừa xem. Nhật ký gia hạn chung ghi lịch chung trước/sau. | Xác nhận cũ có thể áp dụng cho ngoại lệ mới, thiếu bằng chứng về từng nhóm chịu tác động. | 2–4 |
| M1 khóa các dòng mốc. Fake `getClassState` chỉ đọc lớp, fake giải quyết ngoại lệ chưa kiểm số dòng cập nhật. | Kiểm thử xanh vẫn có thể bỏ sót tranh chấp và xác nhận lặp. | 4–5 |

Các rủi ro trên cần kiểm thử tái hiện. Báo cáo cũ có 19 ca đạt, trong đó 2 ca MockMvc. Đó là đường cơ sở, chưa phải kết quả kiểm chứng các tình huống bổ sung.

## 3. Công việc theo thứ tự

Đường dẫn Java dưới đây tính từ `src/main/java/vn/edu/ptit/courseproject/assessment/milestone/`. Tệp test cùng đường dẫn tương đối dưới `src/test/java/vn/edu/ptit/courseproject/assessment/milestone/`. Template tính từ `src/main/resources/templates/assessment/milestone/`. Mỗi cụm bắt đầu bằng ca tái hiện, chạy nhóm tương ứng ở §4, xác định nguyên nhân, sửa tối thiểu rồi chạy lại. Nếu ca đã đạt, kiểm tra dữ liệu và giữ hành vi đúng.

### 1. Kiểm tra lịch sau thay đổi ở cả lớp và nhóm

**Tệp** — `domain/MilestoneSchedulePolicy.java`, `application/MilestoneService.java`, `application/MilestoneQueryService.java`. Kiểm thử bằng `domain/MilestoneSchedulePolicyTest.java`, `application/MilestoneServiceIntegrationTest.java`, `application/MilestoneQueryIntegrationTest.java`.

- [ ] **Tái hiện lỗi sửa cuối kỳ.** Dùng giờ Việt Nam, tháng 12/2026, kế hoạch bao trùm tháng, xét duyệt xong trước 01/12. Tiến độ hạn 10/12, đóng 11/12. Cuối kỳ hạn 20/12, đóng 22/12, chưa có bài hoặc gia hạn. A được gia hạn tiến độ đến 17/12, đóng 18/12. Thử sửa cuối kỳ thành 15/12 và 16/12. M1 phải từ chối, giữ lịch, lịch sử và số quyết định thành công. Tách ca chỉ vi phạm giờ đóng bằng cặp 17/12 và 17/12. Cặp 17/12 và 18/12 phải hợp lệ. B giữ lịch tiến độ gốc.
- [ ] **Kiểm tra chiều ngược lại.** Cuối kỳ đã gia hạn chung từ 20/12 lên 24/12, đóng 25/12. Tiến độ ngày 23/12, đóng 24/12 hợp lệ nếu mọi lịch bị tác động đều hợp lệ. Nếu chỉ A có gia hạn cuối kỳ đó, từ chối lịch tiến độ chung vượt lịch cuối kỳ chung. Kiểm riêng trường hợp hạn muộn hơn thuộc lớp nhưng giờ đóng muộn hơn thuộc nhóm.
- [ ] **Tái dùng phép tính lịch trong miền.** Tách kiểm tra trường nhập, kế hoạch và thứ tự liên mốc. Dựng lịch sau thao tác trong bộ nhớ trước khi sửa entity. Với từng mốc, áp dụng lịch chung rồi lịch riêng, lấy giá trị muộn hơn độc lập cho hạn và giờ đóng. Giữ thời điểm mở theo mốc hợp lệ. Áp dụng quy tắc khóa chấm trên lịch đã dùng làm căn cứ, giữ nguyên phân loại và thời gian của bài cũ. So từng tiến độ với cuối kỳ về cả hạn lẫn đóng. Dùng dữ liệu theo tập từ các repository M1 và `AssessmentMilestoneReadDao`, tránh truy vấn từng nhóm.
- [ ] **Nối vào luồng ghi và truy vấn.** Dùng cùng phép kiểm tra cho `createMilestone`, `updateMilestone`, `extendMilestone` và phần lịch của `checkScheduleConsistency(Long, ProposedPlan)`. Phân biệt thay lịch gốc với đề nghị gia hạn. Trả đúng `affectedMilestoneIds`, `affectedProjectIds` và `blockers` khi lịch nhóm bị vi phạm. Bảo toàn bốn mốc đăng ký, quyền cấp lớp, kiểm tra số mốc ở bước kích hoạt/mở đăng ký và khả năng tạo từng mốc khi đang cấu hình. Giữ chặn sửa trực tiếp mốc đã có bài, xóa mốc có lịch sử và sửa lớp đã kết thúc.
- [ ] **Đối chiếu** AT07.2–3, AT07.5–6, AT07.8–13, AT12.4 và phần M1 của AT18. Khẳng định cùng lịch dự kiến cho kết quả nhất quán khi kiểm tra và khi ghi trên cùng trạng thái dữ liệu.

### 2. Đối chiếu cơ hội nộp theo từng mốc chịu ảnh hưởng

**Tệp** — Ba tệp Java ở công việc 1, `application/dto/MilestoneExtensionInput.java` và `support/MilestoneTestSupport.java` ở cây test. Dùng lại ba lớp test ở công việc 1.

- [ ] **Tái hiện AT07.14 và AT07.16.** Tạo hai nhóm A/B, một tiến độ hạn 07/12 đóng 08/12 và cuối kỳ hạn 09/12 đóng 10/12. A lần đầu có quyền nộp ngày 12/12 do chậm phân công, cả hai mốc đều bị ảnh hưởng. Tại 13/12, chỉ mở nhận trễ cuối kỳ đến 22/12 phải giữ ngoại lệ. Cấp hạn cuối kỳ 20/12 vẫn chưa đủ khi tiến độ chưa được khôi phục. Sau khi cấp hạn tiến độ 17/12, đóng 18/12, giảng viên xác nhận đủ thời gian và ghi căn cứ thì giải quyết đúng một ngoại lệ của A. B giữ nguyên lịch. Kiểm thêm hai mốc tiến độ, một mốc còn vướng.
- [ ] **Dùng chung kết quả đánh giá.** Giữ chữ ký `Opportunity getSubmissionOpportunity(Long projectId, Long assignmentId)`. Dùng một hàm miền nội bộ cho truy vấn, xác minh giữ lịch và gia hạn kèm xác minh. Đối chiếu thời điểm thực sự có quyền, mở, hạn, đóng, thời gian còn lại tại quyết định và trạng thái khóa theo từng mốc liên quan. Trả căn cứ riêng cho từng mốc qua `Opportunity.evidence`, giữ danh sách lịch hiệu lực. Phân biệt lịch đáp ứng về thời gian với việc ngoại lệ đang mở để tránh tình trạng chính cờ mở chặn mọi lần xác minh.
- [ ] **Giữ quyền đánh giá của giảng viên.** Không tự ấn định số ngày tối thiểu hoặc mặc định mọi mốc quá hạn đều do phân công muộn. Phân biệt bài được nộp đúng lúc hết hạn với việc còn đủ thời gian thực hiện khi phân công. Thử trước hạn, đúng hạn, sau hạn, sau đóng và trường hợp hạn mới đã qua tại lúc ra quyết định. Khi thiếu căn cứ, hiển thị điều cần xác minh và giữ ngoại lệ. Thiếu bài tiến độ tự nó không chặn nộp cuối kỳ.
- [ ] **Kiểm tra phạm vi dữ liệu.** Đối chiếu `ProjectContext`, phân công hiện hành, đúng lớp, đúng hồ sơ và đúng ngoại lệ mở `LATE_ASSIGNMENT_SUBMISSION`. Dùng `getOpenExceptions` theo lớp và lọc đúng hồ sơ khi cần xác nhận còn mở. `Assignment.startedAt` mô tả lần phân công hiện hành. Sau thay GVHD, trường này chưa đủ chứng minh lần đầu có quyền nộp. Tách ca thay GVHD sau khi đã nộp khỏi ca phân công muộn lần đầu. Khi hợp đồng chưa cung cấp đủ căn cứ, dừng phần kết luận tự động đó và ghi phụ thuộc tại §5. Không suy diễn từ việc hồ sơ thiếu bài.
- [ ] **Kiểm thử hai cách xác minh.** Giữ lịch khi đủ căn cứ bằng `verifySubmissionOpportunity`, hoặc đánh giá lại toàn bộ lịch đã bao gồm thay đổi vừa ghi trong `tryResolveOpportunityException`. Với gia hạn hợp lệ chỉ khôi phục một phần, giữ gia hạn và cho thấy còn chờ xác minh. Khi thực sự gọi lệnh giải quyết mà lệnh hoặc audit lỗi, hủy cả giao dịch. Kiểm tra ID, lý do, mốc trước/sau và thời điểm trong `Evidence`. Mọi ghi ngoại lệ đi qua `BusinessExceptionCommand.resolveSubmissionOpportunityIssue`.

### 3. Cho phép giảng viên xác minh lịch ngay trên UI08

**Tệp** — `presentation/MilestoneController.java`, `presentation/form/MilestoneExtensionForm.java`, `application/dto/MilestoneTrackingView.java`, hai service M1, `detail.html`, `extend.html`. Thêm `presentation/form/OpportunityVerificationForm.java` nếu cần gom tham số và lỗi binding. Chỉ sửa `src/main/resources/static/js/assessment/milestone-form.js` nếu cần đồng bộ lựa chọn nhóm. Kiểm thử `presentation/MilestoneWebMvcTest.java`.

- [ ] **Viết ca MockMvc trước.** Giảng viên phụ trách hiện hành mở Theo dõi, thấy đúng nhóm có ngoại lệ và thao tác **Xác minh lịch hiện hành**. Hiển thị căn cứ giờ Việt Nam theo từng mốc, hạn, đóng và tình trạng còn vướng. Nhập căn cứ, gửi thành công, quay lại đúng mốc, mất nhãn chờ xác minh, giữ nguyên số dòng gia hạn. Trường hợp còn vướng phải thấy lý do và có thể chuyển sang gia hạn cho đúng nhóm.
- [ ] **Tận dụng POST hiện có** `/classes/{classId}/milestones/projects/{projectId}/verify-opportunity`. Giữ mỗi form độc lập, dùng fragment Base UI, nhãn tiếng Việt, CSRF, escape và điều khiển bàn phím. Kiểm tra quyền phía máy chủ trước khi trả lỗi chuyển kiểu, kể cả `returnMilestoneId`. Đối chiếu mốc quay về thuộc lớp. Trả lỗi tại đúng nhóm, giữ nội dung còn được phép hiển thị. Kiểm tra căn cứ trắng, 2.000 và 2.001 ký tự, chuỗi HTML và Unicode.
- [ ] **Ngăn xác nhận nhầm.** Cả hai luồng xác minh phải đối chiếu lại ID phân công, ID ngoại lệ, phiên bản hồ sơ và lịch đã được giảng viên xem với dữ liệu máy chủ. Khi đổi nhóm trong form gia hạn, nạp lại căn cứ đúng nhóm trước khi cho xác nhận. Từ chối xác nhận đã cũ hoặc sai phạm vi, yêu cầu xem lại. Không tin cờ chọn hay định danh ẩn làm bằng chứng quyền. Chỉ hiện xác nhận kèm gia hạn cho đúng nhóm đang có ngoại lệ và hình thức `ON_TIME`.
- [ ] **Phân quyền và hồi quy.** Kiểm tra giảng viên vừa mất quyền, GVHD thuần, Giáo vụ, sinh viên, tài khoản khóa, lớp đóng, hồ sơ đã khóa chấm hoặc kết thúc, sai lớp và thiếu/sai CSRF. Với UI07, thành viên A thấy lịch và lịch sử áp dụng cho A, thành viên B không xem được hồ sơ A. Không lộ căn cứ nội bộ của ngoại lệ qua UI07. Đối chiếu UC-030, UC-064, UC-069, AT13 và AT12.4.

### 4. Kiểm soát giao dịch, nhật ký và cạnh tranh trong M1

**Tệp** — `application/MilestoneService.java`, `infrastructure/persistence/JpaMilestoneRepository.java` nếu cần điều chỉnh truy vấn khóa, `application/MilestoneServiceIntegrationTest.java`, `support/MilestoneTestSupport.java` ở cây test.

- [ ] **Rà thứ tự khóa.** Trong giao dịch ghi, kiểm tra quyền, lấy trạng thái lớp qua `ClassQuery.getClassState`, đối chiếu hồ sơ và phân công qua chủ dữ liệu khi liên quan, khóa mốc theo ID tăng dần, kiểm tra lại dữ liệu sau chờ, rồi xử lý ngoại lệ và nhật ký. Tránh lấy khóa cấp trước từ lệnh con sau khi đã khóa mốc. Xác minh lại quyền hiện hành, kế hoạch, lịch, trạng thái hồ sơ, bài nộp và khóa chấm trước ghi. Khóa mốc khi lớp chưa có mốc sẽ không khóa được lớp. Bằng chứng khóa của các provider thật thuộc §5.
- [ ] **Đối chiếu nhật ký tác động.** Dùng `AuditLogWriter.record` với thông tin quyết định, phạm vi và lịch trước/sau. Với gia hạn chung, đối chiếu các nhóm thực sự bị tác động, nhóm giữ quyền riêng muộn hơn và hồ sơ khóa chấm. Dùng dữ liệu theo tập qua `ClassProjectDirectory` và các nguồn M1 hiện có. Lưu liên kết ngoại lệ tương ứng khi giải quyết, theo §14 và §16.7. Không đưa bí mật hoặc tệp bài nộp vào nhật ký.
- [ ] **Tăng độ tin cậy của fake M1.** Kiểm tra số dòng cập nhật ngoại lệ trong test, phát hiện xác nhận lặp. Đối chiếu CSDL sau commit hoặc rollback thay vì chỉ kiểm tra biến trong bộ nhớ. Mô phỏng lỗi lệnh M2 và lỗi audit sau khi đóng ngoại lệ. Xác nhận không còn gia hạn, quyết định hoặc nhật ký thành công ghi dở.
- [ ] **Hai giao dịch PostgreSQL độc lập**, dùng điểm đồng bộ có thời hạn, thử cả hai thứ tự hoàn tất. Gia hạn riêng xa hơn đồng thời gia hạn lớp ngắn hơn phải giữ từng giá trị muộn nhất. Sửa cuối kỳ đồng thời gia hạn tiến độ phải để lại lịch hợp lệ. Hai xác nhận cho cùng ngoại lệ chỉ ghi một lần. Mô phỏng hồ sơ đã kết thúc hoặc bắt đầu chấm trước khi M1 ghi, xác nhận không mở lại quyền. Đối chiếu AT07.4, AT07.8–9, AT07.11–12, AT12.4, AT22.13–14. Phần xác nhận Không hoàn thành thật do M2 kiểm chứng cùng M1 khi tích hợp.

### 5. Đối chiếu kết quả theo từng luồng

| Tình huống kiểm thử | Bằng chứng đạt cần lưu |
|---|---|
| UC-028, UC-029 · tạo, sửa, xóa | Giá trị trước/sau ở CSDL và UI08. Khi tắt nhận trễ, đóng bằng hạn. Khi từ chối thay mốc có bài, phiên bản và lịch gốc còn nguyên. |
| UC-030, UC-069 · theo dõi, xem lịch | Đối chiếu cùng nhóm, mốc, phiên bản và phân loại ở UI08, UI07 và lịch do hợp đồng trả về. Tại hạn 26/12 18 giờ còn đúng hạn, 18 giờ 01 thuộc khoảng trễ nếu đóng 28/12 18 giờ. Test phân loại thời điểm riêng với test nhận tệp thật của submission. |
| UC-064 · gia hạn, xác minh | Trước/sau của lớp, A và B, danh sách mốc chịu ảnh hưởng, phân công, ngoại lệ còn mở hay đã giải quyết, quyết định và căn cứ. Lưu kết quả xác nhận đồng thời, lặp và rollback. |
| Bốn phương thức công khai | Đối chiếu lịch chung qua `getClassMilestones`, lịch nhóm qua `getEffectiveSchedule`, kế hoạch qua `checkScheduleConsistency` và chứng cứ qua `getSubmissionOpportunity`. Kiểm tra riêng từng phương thức khi mất quyền. |

## 4. Lệnh kiểm thử và tiêu chí bàn giao

Chạy từ thư mục chứa `pom.xml`. Chọn lệnh nhỏ nhất cho thay đổi. Trước Testcontainers xác nhận Docker Desktop có Server Linux/WSL 2. Dùng `PostgresTestContainer.create()`, `CourseProjectApplication.application()` và múi giờ `Asia/Ho_Chi_Minh`. Khi thay template hoặc JS, build CSS trước khi kiểm giao diện.

```powershell
# Miền
.\mvnw.cmd -B -ntp "-Dtest=MilestoneSchedulePolicyTest" test
# Ghi, truy vấn và giao dịch
.\mvnw.cmd -B -ntp "-Dtest=MilestoneServiceIntegrationTest,MilestoneQueryIntegrationTest" test
# Giao diện
npm run build:css
.\mvnw.cmd -B -ntp "-Dtest=MilestoneWebMvcTest" test
# Hồi quy tập trung khi các phần đã ghép
.\mvnw.cmd -B -ntp "-Dtest=MilestoneSchedulePolicyTest,MilestoneServiceIntegrationTest,MilestoneQueryIntegrationTest,MilestoneWebMvcTest,AssessmentConsumerTest,ContractSurfaceTest,ProviderSelectionTest" test
```

- [ ] Tái dùng kết quả còn hiệu lực khi cùng trạng thái mã. Yêu cầu đúng lớp test được chạy, build thành công, không có ca lỗi hoặc ca liên quan bị bỏ qua mà chưa giải trình. Kiểm cả bốn phương thức `MilestoneQuery` qua interface, dữ liệu ngoài phạm vi và lần phân công đã cũ. Không tự chạy toàn bộ dự án ngoài mốc được phép.
- [ ] Khi có bản tích hợp, thử UI08 bằng `gv07` trên L05, kiểm tra quyền cũ với `gv05`, so lịch UI07 bằng `sv71` và `sv73`. CPM01 chuẩn thiếu ngoại lệ phân công muộn đang mở. Dùng dữ liệu thử đúng trạng thái do luồng M2 tạo cho ca xác minh, kiểm tra giữ lịch, chỉ mở trễ, khôi phục một phần, đủ căn cứ và mất quyền khi đang mở biểu mẫu. Ghi bằng chứng trên trình duyệt riêng với kết quả MockMvc.
- [ ] Đối chiếu diff đúng phạm vi. Khi triển khai, ghi nối [MODULE1.md](../MODULE1.md) theo AGENTS sau từng đợt thay đổi hoặc kiểm thử, nêu tệp, mã UC/FR/BR/AT, lệnh, số đạt/lỗi/bỏ qua và giới hạn. Phân biệt phần M1 đã kiểm chứng độc lập với các ca còn chờ tích hợp.

## 5. Các phụ thuộc cần phối hợp trước khi nghiệm thu đầy đủ

| Phụ thuộc | Huy có thể làm trong M1 | Bằng chứng còn cần |
|---|---|---|
| Danh sách hồ sơ lớp | Giữ điểm gọi `ClassProjectDirectory`, kiểm thử cả nhóm chưa nộp. Khoanh vùng `JdbcClassProjectDirectory` đang đọc trực tiếp hai bảng M2, không mở rộng truy vấn này. | `ProjectQuery` hiện thiếu danh sách cần thiết. Chỉ thay adapter sau khi thống nhất với Vinh và có hợp đồng phù hợp. |
| Lần đầu thực sự có quyền nộp | Kiểm tra dữ liệu hiện có và trả căn cứ theo mốc. Đánh dấu trường hợp thay GVHD mà dữ liệu chưa đủ để xác minh. | Xác nhận nguồn dữ liệu với M2 khi ngày phân công hiện hành khác lần đầu. Không đổi nghĩa `accessFrom` hay tự bổ sung API. |
| Khóa lớp, hồ sơ và phân công | Kiểm tra thứ tự gọi và rollback M1 bằng test độc lập. | Xác minh với provider thật của Academic và Registration trên PostgreSQL, nhất là AT07.4, AT22.13–14. Không tự khóa bảng M2/M3. |
| Chạy web thật | Kiểm tra UI07/UI08 bằng MockMvc. | UI01, danh tính phù hợp, các provider M2/M3 gồm `AccountQuery`, `AuditLogWriter`, `BusinessExceptionCommand`. Việc gỡ `MilestoneQueryStub` và kiểm tra chọn provider thuộc đợt phối hợp riêng. |

**Điều kiện đóng phần sửa độc lập** — Các ca M1 đủ dữ liệu ở công việc 1–4 đạt, kết quả có bằng chứng và các trường hợp thiếu dữ liệu được ghi cụ thể. Chỉ nghiệm thu toàn bộ milestone sau khi xác minh các phụ thuộc liên quan, bao gồm thao tác trình duyệt và cạnh tranh với provider thật.
