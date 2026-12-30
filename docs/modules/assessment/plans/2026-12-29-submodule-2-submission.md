# M1 Assessment · Thiết kế và kế hoạch triển khai submission

**Phiên bản 1.1 · 29/12/2026 · Giai đoạn 12, chờ duyệt**

Bản 1.1 bổ sung đối chiếu quy trình và LMS do các trường đại học công bố tại §1.

**Mục tiêu** — Thành viên nộp báo cáo tiến độ và cuối kỳ trên UI07. Thành viên và GVHD xem lịch sử, tải đúng bản. M1 cung cấp tình trạng và căn cứ bài nộp cho M2/M3. Mỗi lượt thành công phải đối chiếu được tệp, phiên bản, lịch và trạng thái hồ sơ.

**Căn cứ** — [Yêu cầu M1](../REQUIREMENTS.md) · [Phân công 5.0](../../../../REQUIREMENTS.md) · [UC M1](../../../business/modules/assessment.md) · [Kiến trúc 1.1](../../../architecture/PROJECT_ARCHITECTURE.md) · [Ranh giới](../../../architecture/MODULE_BOUNDARIES.md) · [Giao dịch](../../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [Kho tệp](../../../rules/domains/file-storage.md) · [Nghiệm thu](../../../testing/assessment.md). SHA-256 của RULE_ver12 ở thư mục cha khớp bản trích tại §1 Kiến trúc. Mục 3 quyết định nghiệp vụ, §16.8 quyết định thứ tự xử lý.

Bản yêu cầu đi kèm có SHA-256 `DAE25D180277EB68B9417EE9E35C647260430604E4CC655CCC7F43278C2B1A60`.

**Công nghệ** — Java 17, Spring Boot 4.2.0, MVC, Security, Thymeleaf, Tailwind 4.3.5, JavaScript thuần, JPA và JDBC trong cùng giao dịch PostgreSQL 18.7. Dùng kho riêng hiện hữu, Maven Wrapper và Testcontainers.

## 1. Phạm vi xin phê duyệt

UC-031, UC-032, UC-033, UC-034, UC-049, UC-050 và UC-051 thuộc FR09, BM09. Liên kết lịch UC-069 và phần theo dõi UC-030 thuộc FR08. Ba phương thức [SubmissionQuery](../../../contracts/ASSESSMENT_CONTRACTS.md) phục vụ FR12, FR15 và đối chiếu FR11. Bảo toàn dữ liệu cho FR10. Việc phản hồi, chấm, công bố, xác nhận Không hoàn thành và xây UI01/UI02 thuộc các phần việc riêng.

### Ba lựa chọn theo chỉ dẫn tại giai đoạn 06

Tôi chọn các quy ước dưới đây sau khi đối chiếu BM09, §3.10, §3.13–3.16, dữ liệu V011, UI08, DTO và các hệ thống đang vận hành. Các hệ thống tham khảo minh họa cách tổ chức dữ liệu. Quyền và thời hạn vẫn theo RULE_ver12.

| Điểm | Đối chiếu | Quyết định và hệ quả |
| --- | --- | --- |
| D1 · Mô tả | BM09 ghi “mô tả và đường dẫn tùy chọn”. V011 cho phép mô tả rỗng, cấm NULL. Google Classroom cho gửi tệp kèm ghi chú tùy chọn. [Hướng dẫn nộp bài](https://support.google.com/edu/classroom/answer/6020285?hl=en) | Cho phép bỏ trống cả hai trường. Lưu mô tả vắng bằng chuỗi rỗng, đường dẫn vắng bằng NULL. Tránh buộc nhập văn bản thay thế khi tệp đã đủ thông tin. |
| D2 · Mẫu số | UI08 đang liệt kê cả hồ sơ nháp của nhóm chưa giải tán. Classroom theo dõi bài được giao, Moodle hỗ trợ nộp chung theo nhóm. [Classroom](https://support.google.com/edu/classroom/answer/9157286) · [Moodle](https://docs.moodle.org/500/en/Adding/editing_an_assignment) | Với thống kê SubmissionQuery, chỉ tính hồ sơ từng bước vào thực hiện. Gồm IN_PROGRESS, FINAL_SUBMITTED, GRADING, GRADED, COMPLETED và NOT_COMPLETED từ IN_PROGRESS. Dùng trạng thái nguồn và phân công cuối do M2 xác minh khi kết thúc. Tránh ghi thiếu bài cho nhóm chưa được phân công và tránh mất lịch sử khi kết thúc. |
| D3 · Tổng toàn lớp | Classroom tổ chức tình trạng theo người học và bài được giao. Canvas thống kê đúng hạn/trễ trên các bài. M1 quản lý phiên bản theo hồ sơ và mốc. [Classroom API](https://developers.google.com/workspace/classroom/guides/manage-coursework) · [Canvas Analytics](https://developerdocs.instructure.com/services/canvas/resources/analytics) | Cộng số cặp hồ sơ–mốc sau lọc. Một nhóm thiếu hai mốc tính 2. Nhiều bản cùng mốc tính một lần theo bản mới nhất. Tổng đối chiếu được với từng dòng theo mốc. |

#### Đối chiếu hướng dẫn của các trường đại học

| Quyết định | Thực tế tại trường | Áp dụng cho Đề tài 33 |
| --- | --- | --- |
| D1 · Nộp tệp | UEF hướng dẫn nộp đồ án cuối kỳ bằng tệp trên LMS và kiểm tra trạng thái bài nộp. Khoa Viễn thông 1 của PTIT yêu cầu mỗi nhóm nộp một PDF toàn văn trong đợt thu đồ án tốt nghiệp được công bố. [LMS UEF](https://help.uef.edu.vn/lms/sinh-vien) · [Thông báo PTIT](https://tel.ptit.edu.vn/thong-bao-huong-dan-nop-do-an-tot-nghiep-sinh-vien-khoa-2022-nganh-ky-thuat-dien-tu-vien-thong/) | Tệp là sản phẩm cần nộp. Tính tùy chọn của mô tả và đường dẫn trên BM09 dựa vào đặc tả và V011. Áp giới hạn PDF/ZIP và dung lượng theo Rule của đề tài. |
| D2 · Hồ sơ thuộc diện nộp | Quy trình capstone của AIUB xác lập nhóm và GVHD trước bước nộp báo cáo tiến độ trực tuyến. Monash hướng dẫn trường hợp một thành viên nộp đại diện cả nhóm trên Moodle. [Capstone AIUB](https://www.aiub.edu/faculties/engg/departments/eee/research/capstone-projects/capstone-project-guidelines) · [Nộp bài nhóm tại Monash](https://www.monash.edu/student-academic-success/moodle/moodle-assignments/submit-a-group-assignment) | Dùng hồ sơ nhóm đã bước vào thực hiện làm đơn vị theo dõi. Các trạng thái được tính và cách giữ hồ sơ đã kết thúc dựa vào vòng đời §3.9–3.16 của đề tài. |
| D3 · Đơn vị tổng hợp | University of Florida hướng dẫn xem số bài thiếu và trễ theo từng bài tập. MSU Denver hướng dẫn lọc báo cáo tình trạng theo bài tập, sinh viên hoặc lớp học. [Canvas tại University of Florida](https://onsite.elearning.ufl.edu/instructor-help/teaching-and-learning-tools/tool-finder/items/new-analytics.html) · [Canvas tại MSU Denver](https://ready.msudenver.edu/canvas-spotlight/use-course-analytics/) | Tính theo cặp hồ sơ–mốc để đối chiếu tổng với từng mốc. Cách cộng qua nhiều mốc và dùng phiên bản mới nhất là quyết định của Đề tài 33 dựa trên khóa phiên bản V011 và DTO SubmissionQuery. |

“Chưa nộp” là chưa có phiên bản tính đến lúc truy vấn, kể cả khi còn thời gian. M2 chỉ xác nhận thiếu bài cuối kỳ khi đủ điều kiện §3.13 và §16.11. UI08 hiện có phạm vi liệt kê khác D2. Khi đối chiếu số liệu phải giới hạn về cùng tập. Việc thay cách tính trên UI08 cần được xét riêng nếu đồng bộ giao diện đó.

## 2. Hiện trạng và ảnh hưởng

| Điểm nối | Quan sát tại main, nền 6027bb5 cùng thay đổi milestone trong thư mục làm việc | Ràng buộc triển khai |
| --- | --- | --- |
| M1 · lịch | MilestoneQueryService có getEffectiveSchedule và getSubmissionOpportunity. MilestoneSchedulePolicy phân loại thời gian và giữ lịch đã khóa. UI07 đã có GET /projects/{projectId}/milestones cho thành viên. | Dùng provider lịch thật của M1 trong kiểm thử. Tái dùng truy vấn theo tập, lịch gia hạn và phân loại hiện có. Kiểm tra hồi quy UC-030/069 sau khi có bài. |
| M1 · dữ liệu | [V011](../../../../src/main/resources/db/migration/V011__create_submissions_and_feedbacks.sql) có submissions, request_deduplications, feedbacks. Có FK, CHECK và UQ phiên bản, khóa kho, khóa yêu cầu. SQL seed CPM01 có SUBMIT với dấu đối chiếu mẫu. | Ghi thêm vào hai bảng đầu. Đọc căn cứ khóa từ grade_sheets. Kiểm tra cùng lớp và quyền tại service. Dữ liệu cũ phải xem, tải và nộp tiếp được. Giữ nguyên FK phản hồi, lịch và dấu vết seed. |
| M1 · tệp | LocalSubmissionStorage.stage kiểm tra cấu trúc, kích thước, MIME, tên, checksum. SubmissionPublication.promote gắn bằng chứng với XID và callback recover. StorageConfig chỉ tạo trong ngữ cảnh servlet. | Dùng kho riêng cùng hệ tệp hỗ trợ hard-link. Kiểm thử qua service và HTTP thật, ngoài test hạ tầng đã có. Không gọi promote độc lập của LocalSubmissionStorage trong lượt nộp. |
| [M2](../../../contracts/REGISTRATION_CONTRACTS.md) | Có ProjectQuery, GroupQuery, AssignmentQuery, BusinessExceptionQuery và ProjectCommand. Chưa có provider nghiệp vụ thật. getClassProjectSummary trả số tổng hợp, thiếu ID từng hồ sơ. | M2 xác minh tư cách, khóa dữ liệu của mình và ghi trạng thái. Cần tập hồ sơ có quyền kể cả hồ sơ chưa nộp để tính T4. Xem §4. |
| [M3](../../../contracts/ACADEMIC_CONTRACTS.md) | Cần UI01, CurrentUser hợp lệ, AccountQuery, ClassQuery, LecturerQuery và AuditLogWriter. Phiên dev hiện thiếu đăng nhập thật. | Tách kiểm chứng độc lập bằng fake trong test khỏi nghiệm thu với provider thật. M3 khóa lớp và ghi audit trong giao dịch chủ trì. |
| Cấu hình | MilestoneConfiguration phụ thuộc cả BusinessExceptionCommand. DevStubConfiguration có MilestoneQueryStub và một số query mẫu, thiếu các lệnh ghi cần thiết. | Đăng ký có điều kiện trong M1. Kiểm tra đủ provider khi bật đường gọi và phát hiện trùng bean. Phối hợp gỡ stub trước khi ghép thật. |

**Giới hạn** — Phạm vi là Java, giao diện, test và nhật ký của M1. Bất kỳ việc đổi hợp đồng, public-api.txt, DevStubConfiguration, vùng chung, migration mới hay phụ thuộc mới phải dừng phần liên quan và phối hợp theo [Git workflow](../../../guides/GIT_WORKFLOW.md). Duyệt bản này chỉ cho phép phạm vi M1 được mô tả. Tôn trọng thay đổi chưa commit trên main và quy ước nhánh feat/assessment/submission. Thao tác Git thay đổi lịch sử, chuyển nhánh và tạo worktree nằm ngoài lần trình duyệt này.

## 3. Thiết kế luồng ghi

**Phương án chọn** — Tách điều phối ngoài giao dịch khỏi service ghi có @Transactional. Phương án đặt toàn bộ xử lý trong một giao dịch dễ gọi hơn nhưng vừa giữ kết nối lâu khi đọc tệp vừa khó phân biệt lỗi commit với lỗi kiểm tra. Phương án chọn cho phép đóng luồng và xử lý kết quả sau khi proxy đã commit hoặc rollback. Chi phí là phải kiểm tra quyền và yêu cầu lặp lần nữa sau lúc chờ khóa.

1. **Nhận BM09.** Lấy actor từ CurrentUser, kiểm tra AccountQuery, ProjectQuery và GroupQuery.isOfficialMember. Xác định mốc thuộc lớp hồ sơ trước khi hiển thị lỗi trường. Nhận ID mốc, loại mốc đã thấy, phiên bản hồ sơ, số phiên bản hiện hành của mốc (0 khi chưa có), khóa yêu cầu do máy chủ cấp, mô tả, đường dẫn và tệp. Hồ sơ lấy từ đường dẫn. Không nhận quyền, thời điểm, phân loại, đường dẫn lưu hoặc checksum từ trình duyệt.
2. **Đối chiếu gửi lặp.** Tra (actor, SUBMIT, idempotency_key) trước so phiên bản và trước từ chối lượt mới do lịch. Khi đã có kết quả, dùng byte thực tế và trường nghiệp vụ đối chiếu với bản gốc. Dùng SHA-256 trên bộ trường có thứ tự, phân định bằng độ dài, phân biệt giá trị vắng, gồm hồ sơ, mốc, loại, hai phiên bản dự kiến, mô tả, đường dẫn, tên gốc và SHA-256 tệp. Cùng dữ liệu, còn quyền và tham chiếu khớp thì trả đúng biên nhận cũ. Khác nội dung trả DUPLICATE_REQUEST_CONFLICT. Thiếu tham chiếu hoặc tệp không khớp thì chuyển đối chiếu an toàn. Khóa sample- của seed chỉ có dấu mẫu, không suy đoán các trường gốc còn thiếu hoặc bỏ qua đối chiếu.
3. **Chuẩn bị lượt mới.** Kiểm tra giới hạn ký tự theo code point. Gọi stage(input, originalFilename, declaredType) ngoài vùng giữ khóa. Dùng metadata thực để lập cùng dấu yêu cầu. Đóng input và StagedFile kể cả khi lỗi hoặc có người đã ghi trước. Đọc theo luồng, tránh nhân bản tệp 20 MiB trong bộ nhớ. Dùng lại chính sách PDFBox/ZIP hiện có. Không giải nén ra đĩa.
4. **Khóa và đọc lại.** Qua một bean giao dịch riêng, M3 khóa lớp trước. M2 xác minh nhóm/thành viên, hồ sơ rồi phân công liên quan. M1 khóa mốc theo ID tăng dần đồng bộ với lockByClassIdOrderById, tiếp đến phiên bản và căn cứ chấm. Khóa mốc bảo vệ cả v1 khi chưa có hàng bài nộp. Bỏ qua tập không liên quan. Mọi bên dùng chung giao dịch, tránh khóa ngược. Đọc lại dữ liệu mới sau chờ, tránh Entity đã cache từ trước khóa. Kiểm tra lại tài khoản, quan hệ, hồ sơ, mốc và khóa gửi lặp trước so phiên bản. Nếu trùng hợp lệ, trả kết quả và bỏ tạm. Nếu chưa thấy kết quả mà còn bằng chứng giao dịch chưa rõ của cùng yêu cầu, chỉ tiếp tục sau khi đối chiếu xác nhận đã hủy.
5. **Quyết định.** Lượt mới phải khớp ProjectRef đã xem và phiên bản gần nhất của đúng cặp hồ sơ–mốc. Thay loại mốc hoặc thay căn cứ đã xác nhận thì yêu cầu tải lại. Đối chiếu trạng thái, phân công hiện hành, khóa chấm và getEffectiveSchedule. Đọc ServerTime.now() ngay trước ghi, dùng cùng giá trị theo độ chính xác microsecond của PostgreSQL cho classifySubmissionTime và submitted_at. Lưu effective_opens_at, effective_due_at, effective_closes_at, is_late theo thời điểm đó. Giữ riêng hạn và đóng. Ngoại lệ thời gian đang mở thuộc bước xác minh cơ hội, tự nó không tạo thêm điều kiện cấm nộp.
6. **Ghi một lần.** Gọi SubmissionPublication.promote với Request khớp dấu gửi lặp, rồi ghi submissions ở version_no kế tiếp. Với bài cuối kỳ gọi ProjectCommand.recordFinalSubmission(ProjectRef, submissionId) trong cùng giao dịch, kiểm tra Transition đúng hồ sơ và trạng thái, các lần sau giữ FINAL_SUBMITTED. Tiến độ bỏ qua lệnh này. Ghi request_deduplications.resource_id trỏ đúng bài và AuditLogWriter.record cho thao tác M1. M2 chịu trách nhiệm lịch sử trạng thái của mình. Chỉ trả thành công sau commit.
7. **Cạnh tranh và sự cố.** Khi va UQ, để giao dịch thua rollback rồi kiểm tra quyền và đọc lại độc lập. Khớp yêu cầu thì trả bản cũ, khác nội dung cùng khóa thì báo trùng khóa, khác khóa cùng phiên bản cũ thì VERSION_CONFLICT. Các lỗi khác không được gán nhầm thành xung đột. Khi commit chưa rõ, kiểm tra lại giao dịch, dấu yêu cầu, metadata, tham chiếu và tệp trên đúng kho gốc. Dùng recover với bằng chứng .pending còn tồn tại theo [hướng dẫn backend](../../../guides/BACKEND_GUIDE.md). REFERENCED giữ đích, REMOVED chỉ khi đã hủy, không tham chiếu và đủ bằng chứng sở hữu. PENDING giữ nguyên để đối chiếu, chặn thử lại khi chưa xác định, không tự gửi lại hoặc dọn theo tuổi. Lỗi dọn sau commit không đảo kết quả đã xác minh.

## 4. Thiết kế đọc, hợp đồng và UI07

### Quyền theo điểm vào

| Điểm vào | Kiểm tra trước khi trả dữ liệu |
| --- | --- |
| Danh sách và tải | Tài khoản hoạt động. Sinh viên qua isOfficialMember. GVHD khớp lecturerId của getCurrentAssignment khi hồ sơ đang xử lý hoặc getFinalAssignment khi COMPLETED/NOT_COMPLETED. Đối chiếu hồ sơ, lớp, mốc và chính phiên bản yêu cầu. Lịch đóng chỉ chặn ghi. Quyền phụ trách lớp hoặc Phòng Giáo vụ riêng lẻ chỉ cho theo dõi theo phạm vi, không cấp tải. |
| BM09 | Chỉ thành viên chính thức. Máy chủ kiểm tra lại khi gửi, kể cả khi người dùng giữ trang cũ. UC-051 là bước chung trong hai lệnh nộp. |
| getSubmissionSummary(Long projectId) | Kiểm tra phạm vi hồ sơ cho nhóm, GVHD và vai trò theo dõi theo §3.3, §3.14, §3.16. Trả SubmissionSummary với danh sách EffectiveSchedule và hai map theo milestoneId. Mốc chưa nộp vắng trong cả hai map. Có bài thì latestVersions là số bản lớn nhất, classifications là is_late của cùng hàng. |
| getClassSubmissionSummary(Long classId, ReportFilter filter) | Xác thực quyền theo lớp và tập hồ sơ. Phòng Giáo vụ theo lớp quản lý, phụ trách đúng lớp, GVHD trong phân công hiện hành hoặc cuối cùng theo UC-045. UC-047 của sinh viên dùng truy vấn hồ sơ nhóm. Từ chối thống kê lớp bằng quyền sinh viên. Kiểm tra status thuộc ProjectStatus, milestoneId thuộc lớp, assignmentId thuộc phạm vi. Không mở rộng tập khi bộ lọc sai. Lọc quyền, D2 và BM12 trước đếm. Mỗi mốc trả MilestoneCounts(submittedCount, missingCount, lateCount), trễ là tập con đã nộp. Áp D3 cho hai tổng. |
| getFinalSubmissionEvidence(Long projectId) | Dùng cho giảng viên phụ trách khi M2 kiểm tra thiếu bài theo UC-065. Đọc lại trong giao dịch M2 sau khóa, chọn đúng mốc FINAL, trả FinalEvidence gồm ID bản hợp lệ mới nhất hoặc null, effectiveClose, gradingLocked và bằng chứng từ getSubmissionOpportunity với phân công được xác minh. Thiếu hoặc trùng mốc cuối kỳ là lỗi cấu hình. Không coi lỗi đọc dữ liệu là thiếu bài. |

**Cơ hội nộp.** FinalEvidence chỉ chứa danh sách văn bản cho opportunityEvidence. Truyền căn cứ theo quyền. M2 vẫn kiểm tra ngoại lệ còn mở bằng dữ liệu có cấu trúc và căn cứ gốc trước kết luận. Không phân tích chuỗi thành quyết định. Khi GVHD thay đổi, ngày bắt đầu phân công mới chưa chứng minh ngày đầu có quyền. Giữ điểm cần đối chiếu với M2 khi lịch sử chưa đủ. Truy vấn phục vụ xác nhận được phép tham gia giao dịch đang ghi, tránh mở một giao dịch độc lập đọc dữ liệu cũ.

**Điểm chặn tích hợp.** Từ submissions chỉ thấy nhóm đã có bài. ProjectQuery hiện trả tổng theo trạng thái nhưng thiếu danh sách định danh sau lọc. JdbcClassProjectDirectory của milestone đọc bảng M2 trực tiếp và thiếu ngữ cảnh phân công. Theo AGENTS §2, T4 dùng một cổng đọc nội bộ M1 cho tập đã được phân quyền, fake trong src/test. Đề nghị M2 cung cấp qua hợp đồng tập hồ sơ theo lớp kèm trạng thái, phân công hiện hành/cuối cùng và căn cứ đã vào thực hiện. Chỉ nối adapter thật sau thống nhất. Không triển khai SQL chéo module, lấy số 0 thay dữ liệu thiếu, hoặc đăng ký provider công khai thiếu chức năng. Dịch vụ đọc UI07 và ghi bài phải có thể chạy với các phụ thuộc riêng khi thống kê chưa sẵn sàng.

**Khóa của chủ dữ liệu.** Chữ ký ClassQuery.getClassState, GroupQuery, ProjectQuery và AssignmentQuery chưa chứng minh provider thật lấy khóa theo giao dịch. Phải xác minh với M2/M3 cả thời điểm lấy khóa, thứ tự, đọc lại và rollback trước khi nghiệm thu. Dùng fake có khóa thật trong PostgreSQL khi kiểm thử M1. Nếu buộc phải đổi chữ ký, dừng phần ghép tương ứng theo AGENTS §2.

### Giao diện đề xuất

- GET /projects/{projectId}/submissions hiển thị UI07 theo [MASTER](../../../../design-system/MASTER.md). Vùng chính có mốc, lịch sử phiên bản mới nhất trước, thao tác tải và BM09 theo quyền. Cột phụ có ngữ cảnh nhóm, GVHD, lịch hiện hành, lịch sử gia hạn áp dụng và trạng thái khóa. Phân biệt lịch đã lưu trên bản cũ với lịch hiện hành. Giữ ngữ cảnh chưa phân công, chưa có bài và khóa chấm. Chỉ đưa liên kết tới chức năng đã khả dụng. Nối hai chiều với lịch UC-069 cho sinh viên qua liên kết có điều kiện.
- POST /projects/{projectId}/submissions dùng multipart, th:action và CSRF ở header theo _csrf.headerName và _csrf.token cùng phiên. Chỉ một file. Thông báo đang gửi, ngăn nhấp lặp, cho chọn lại tệp khi cần. Sau thành công hiển thị đúng biên nhận và làm mới lịch sử bằng GET. Giữ khóa cho lần thử lại cùng yêu cầu bị mất phản hồi, cấp khóa mới cho thao tác mới. Tách “dữ liệu đã thay đổi” khỏi “mã yêu cầu đã dùng cho nội dung khác”. Không tự đổi phiên bản căn cứ rồi gửi lại.
- GET /projects/{projectId}/submissions/{submissionId}/download chỉ mở khóa lưu lấy từ hàng thuộc đúng hồ sơ sau kiểm quyền. Trả attachment, tên an toàn, MIME đã xác minh, giới hạn cache và đóng luồng. Thiếu tệp hoặc sai toàn vẹn phải báo lỗi trước khi gửi nội dung. Không đưa khóa lưu, đường dẫn, điểm nháp hay dữ liệu ngoài quyền vào DOM, log hay header.
- Dùng PageShell mới, layouts/main, tabs, table, empty-state, ui/badge, alert, file-upload, textarea, input, error-summary và form-actions. Dùng th:text và hiển thị đường dẫn kho mã dưới dạng văn bản. Khi lỗi trường, kiểm quyền rồi dựng lại dữ liệu hợp lệ còn được xem. Khi mất quyền, bỏ cả model, flash và trường ẩn cũ. Bám mã 400/403/404/409/500 của ErrorPages. Lỗi dung lượng ở tầng servlet trả 413 an toàn trước MVC, cần thử riêng với HTTP thật.

## 5. Bản đồ tệp dự kiến

Gốc Java là src/main/java/vn/edu/ptit/courseproject/assessment/submission/. Tệp test tương ứng dưới src/test/java/vn/edu/ptit/courseproject/assessment/submission/. Tên dưới đây là thiết kế nội bộ M1. Dùng đúng [bản đồ kiến trúc](../../../architecture/ARCHITECTURE_MAP.md).

| Việc | Tệp tạo trong phạm vi trên | Trách nhiệm |
| --- | --- | --- |
| T1 | domain/SubmissionPolicy.java, application/SubmissionAccess.java, application/dto/SubmissionInput.java | Điều kiện, quyền, dữ liệu đã giới hạn. |
| T2 | application/SubmissionService.java, application/SubmissionWriter.java, application/dto/SubmissionReceipt.java, infrastructure/persistence/SubmissionRepository.java, infrastructure/SubmissionConfiguration.java | Điều phối, giao dịch ghi, kết quả, truy cập V011 và cấu hình bean của M1. |
| T2–T3 | application/SubmissionFingerprint.java | Định danh nội dung yêu cầu. Hoàn thiện nhánh cạnh tranh và phục hồi trong service và repository ở T2. |
| T4 | application/SubmissionHistoryService.java, application/SubmissionQueryService.java, application/SubmissionProjectScope.java, infrastructure/persistence/SubmissionReadDao.java | Lịch sử và tải, ba query, tập hồ sơ, đọc theo tập. |
| T5 | presentation/SubmissionController.java, presentation/form/SubmissionForm.java, presentation/viewmodel/SubmissionPage.java | Điểm vào MVC, các trường cho phép và mô hình UI07. |

T5 tạo src/main/resources/templates/assessment/submission/detail.html, fragments/submission-form.html và fragments/version-history.html bên cạnh trang trong thư mục fragments của submission, cùng src/main/resources/static/js/assessment/submission-form.js. Chỉ bổ sung liên kết từ src/main/resources/templates/assessment/milestone/project-schedule.html khi có điểm đến và quyền. Tái dùng CSS chung và JS form.js. Ghi nối [MODULE1.md](../MODULE1.md) theo AGENTS §6 khi thực hiện các thay đổi sau duyệt.

## 6. Trình tự thực hiện sau duyệt

Tại giai đoạn 13, đối chiếu xác nhận, đường dẫn, SHA-256 kế hoạch và phiên bản yêu cầu. Giữ bản đã duyệt, theo dõi việc kỹ thuật ngoài bản khóa. Tại giai đoạn 14, thực hiện tuần tự bằng executing-plans trong phạm vi đã duyệt. Mỗi việc dưới đây dùng chu trình viết ca bắt lỗi, chạy riêng để xác minh nguyên nhân, thực hiện phần tối thiểu, chạy lại và đối chiếu kết quả. Các lệnh ở §8 là chỉ dẫn cho giai đoạn sau duyệt.

### T1 · Quyền và điều kiện

1. Dựng domain/SubmissionPolicyTest.java và application/SubmissionAccessTest.java theo ma trận K1–K4. Xác minh ca thất bại đúng ở nhánh cần bổ sung. Dùng Clock.fixed và hai mốc tiến độ giao nhau.
2. Tạo SubmissionAccess cho requireMember(Long projectId) và requireReader(Long projectId) trả ProjectContext sau xác minh actor. Tách quyền xem tình trạng và quyền xem tệp. Tạo SubmissionInput mang căn cứ BM09 tại §3, tên gốc và MIME khai báo. Tầng MVC giữ MultipartFile, cấp luồng đọc có thể mở lại từ phần multipart khi cần. Tạo SubmissionPolicy kiểm tra dữ liệu, trạng thái lớp/hồ sơ, loại mốc, khóa, phiên bản và trả SubmissionTiming qua MilestoneSchedulePolicy.classifySubmissionTime.
3. Chạy nhóm A. Đối chiếu cả ca được phép và bị từ chối theo từng vai trò và biên.

### T2 · Lưu bài và chuyển trạng thái

1. Tạo support/SubmissionTestSupport.java và application/SubmissionServiceIntegrationTest.java. Tái dùng PostgresTestContainer, SubmissionFiles, TestSessions và dữ liệu MilestoneTestSupport.resetAndSeed khi phù hợp. Fake hợp đồng M2/M3 trong test phải khóa theo thứ tự, kiểm tra phiên bản, tham gia cùng giao dịch, cho phép mô phỏng lỗi giữa các lần ghi.
2. Tạo SubmissionService.submit(SubmissionInput, InputStream) trả SubmissionReceipt sau khi SubmissionWriter ghi bằng bean giao dịch riêng. Dùng JdbcTemplate của cùng DataSource cho ghi và đọc khóa V011. Biên nhận lấy từ bản đã lưu gồm ID hồ sơ, mốc, bài, số phiên bản, thời điểm và phân loại. Ghép provider theo điều kiện từng nhóm chức năng, tránh vòng gọi. Thực hiện §3 cho lượt mới, tạo SubmissionFingerprint theo §3 ngay khi ghi lần đầu.
3. Chạy B cho K2–K4 và nhánh ghi thành công của K5–K6. Đối chiếu sau commit bằng kết nối mới, metadata, nội dung tải, trạng thái M2, lịch sử và số hàng chống lặp.

### T3 · Gửi lặp, cạnh tranh và khôi phục

1. Tạo application/SubmissionReplayIntegrationTest.java và application/SubmissionRaceIntegrationTest.java. Dùng hai giao dịch độc lập, chốt đồng bộ để điều khiển thứ tự. Tạo lỗi trước và sau công bố tệp, tại lệnh M2, audit và lúc xác nhận kết quả.
2. Hoàn thiện so dấu trước kiểm phiên bản, đọc lại sau khóa, đối chiếu khi va UQ và khi mất phản hồi. Kiểm chứng qua service thật và bằng chứng XID của kho. Kiểm tra khả năng nhận biết yêu cầu chưa rõ kết quả khi tiến trình khởi động lại. Nếu cần mở rộng tra cứu .pending, giới hạn trong infrastructure/storage/SubmissionPublication.java, khớp actor, operation và dấu khóa, chỉ đọc bằng chứng liên quan, giữ nguyên quy tắc dọn của recover.
3. Chạy C, K5–K7. Xác minh số bản, lượt chuyển, nhật ký và cặp tệp chính/tạm của từng kết cục.

### T4 · Lịch sử, tải và ba truy vấn

1. Tạo application/SubmissionQueryIntegrationTest.java. Dùng dữ liệu có hồ sơ chưa có bài, thay GVHD, hồ sơ kết thúc và nhiều phiên bản khác phân loại. Tạo fake cho SubmissionProjectScope trong support/SubmissionTestSupport.java.
2. Dùng SubmissionHistoryService đọc lịch sử và mở tệp theo cặp projectId, submissionId sau kiểm quyền. Tái dùng AssessmentMilestoneReadDao và truy vấn gia hạn của M1. Lấy tên bằng AccountQuery.getAccounts theo tập đã lọc. Truy vấn lớp một lần theo tập ID và mốc được phép, lấy hàng cao nhất theo version_no cho mỗi cặp, ghép các cặp chưa có bài. Tránh một truy vấn trên từng dòng.
3. Thực thi nguyên chữ ký SubmissionQuery tại §4. Dùng trạng thái nguồn do M2 xác minh khi hồ sơ kết thúc. Nếu thiếu căn cứ thì chặn tổng hợp thay vì suy ra từ việc có bài. Kiểm chứng bằng D, K1, K8–K9. Dừng ghép thống kê thật khi chưa có nguồn tập hồ sơ được thống nhất.

### T5 · MVC và giao diện

1. Tạo presentation/SubmissionWebMvcTest.java và presentation/SubmissionHttpIntegrationTest.java. Kiểm tra chuỗi Security, MVC, Thymeleaf và multipart trên servlet thật bằng cấu hình thử riêng.
2. Dựng ba điểm vào ở §4. Nhận Form DTO giới hạn trường và BindingResult liền sau. Tránh lỗi chuyển kiểu tự động làm lộ dữ liệu trước kiểm quyền. Kiểm tra riêng ID đường dẫn, giá trị lặp, file thừa, giả actor, giờ và khóa lưu. Truyền lỗi an toàn, phân tách phản hồi thành công và lỗi sau khi giao dịch kết thúc.
3. Build CSS rồi chạy E, K1, K4, K10. Thử cả thao tác từ lịch nhóm, tải bản cũ, nút quay lại, mất mạng và gửi lại có chủ đích. Ghi riêng phần trình duyệt khi có UI01 và provider thật.

### T6 · Đối chiếu tích hợp

1. Chạy F cho hợp đồng và hồi quy có liên quan. Kiểm tra riêng ba phương thức mới qua interface vì ConsumerExpectations hiện chưa gọi SubmissionQuery.
2. Khi có provider thật và môi trường đã thống nhất, chạy K6–K11 qua điểm vào tích hợp. Kiểm tra hai thứ tự hoàn tất cùng thay đổi dữ liệu của mỗi bên. Ghi giới hạn khi thiếu thành phần.
3. Giai đoạn 15–17 lần lượt kiểm chứng, truy ngược yêu cầu và báo cáo theo mã. Lưu lệnh, môi trường, cấu hình không nhạy cảm, số đạt/lỗi/bỏ qua, kết quả quan sát, bằng chứng, sai lệch và người cần phối hợp trong nhật ký M1. Checkbox yêu cầu do người dùng quản lý.

## 7. Ma trận kiểm chứng và rà độ phủ

Năm rủi ro cần xem kỹ là trả nhầm kết quả cũ cho người đã mất quyền (K1, K5), hai yêu cầu cùng tạo v1 (K6), bỏ mất bài đúng lúc đóng (K3, K6), dọn nhầm tệp khi commit chưa rõ (K7) và bỏ sót nhóm chưa có bài (K8). Các ca dưới đây là kết quả mong đợi cho từng nhánh.

| Ca | Yêu cầu → việc | Dữ liệu và kết quả cần quan sát |
| --- | --- | --- |
| K1 · UC-031/032/049/050, BR24, AT08/13/17/21 | 2.1.1, 2.1.2, 2.1.3, 2.1.4, 2.6.1 → T1, T4, T5 | Thành viên thường và Trưởng nhóm xem, tải v1 sau v2, so byte/checksum. GVHD hiện tại thấy đúng người nộp và lịch chung/riêng của hồ sơ. Thay GVHD thì người cũ mất quyền, người mới được xem. Kết thúc cả hai loại thì GVHD cuối được đọc và tải, người từng bị thay bị chặn. Kiểm tra giảng viên kiêm nhiệm mất một vai trò, chỉ phụ trách, Phòng Giáo vụ, sinh viên nhóm khác, đổi ID tệp/mốc/lớp/hồ sơ, khách, khóa tài khoản, hết phiên, chưa đổi mật khẩu tạm. Từ chối theo quyền ở cả GET, POST và tải, kể cả khi gửi kèm trường sai. HTML, số đếm, header và thân phản hồi không rò dữ liệu. |
| K2 · UC-033/034/051, BR12–14, AT09.1–2, AT09.5–6, AT12.4, AT13.1 | 2.2.1, 2.2.2, 2.2.3, 2.2.4, 2.2.7 → T1, T2 | Hai loại mốc × IN_PROGRESS và FINAL_SUBMITTED. Tiến độ giữ nguyên cả hai. Cuối kỳ v1 chuyển đúng một lần dù thiếu tiến độ, v2 giữ trạng thái. Cho tiến độ sau cuối kỳ. Thử riêng DRAFT, SUBMITTED, REVISION_REQUIRED, REJECTED, APPROVED chưa có GVHD, GRADING kể cả sau trả lại, GRADED, COMPLETED, NOT_COMPLETED, lớp PREPARING/CLOSED, dấu khóa chấm dù trạng thái chưa khớp. Tất cả bị chặn, giữ dữ liệu. Mốc sai lớp, sai loại và yêu cầu giả thành viên bị chặn. |
| K3 · BR11–13/19, AT07.1–3, AT07.6–9, AT07.11–12, AT07.14–16, AT09.4 | 2.2.5, 2.2.6, 2.2.7 → T1, T2, T6 | Với mỗi biên, thử trước, đúng và sau 1 µs. Mở và hạn tính đúng hạn, sau hạn đến đóng tính trễ, ngoài cửa sổ từ chối. Hạn bằng đóng và ba mốc thời gian trùng nhau vẫn nhận đúng tại biên. Hạn 10/12 kéo tới 15/12 thì ngày 14 đúng hạn, chỉ kéo đóng thì trễ. Đóng riêng 17/12 thắng đóng chung 15/12. Hạn riêng 26/12 18:00, đóng 28/12 18:00 thì 18:00 đúng hạn, 18:01 trễ. So nhóm B, hồ sơ đã chấm, bản trễ cũ và lần nộp mới. UI08 chặn đổi loại/xóa mốc đã có bài, UC-069 hiển thị đúng bản và phân loại. |
| K4 · BM09, D1, NFR02, AT08 | 2.3.1, 2.3.2, 2.3.3, 2.3.5 → T1, T2, T5 | PDF/ZIP hợp lệ ở 20.971.519 và 20.971.520 byte được nhận. Vượt 1 byte bị chặn. Tệp thiếu, rỗng, 1 byte sai cấu trúc, giả đuôi, MIME mâu thuẫn, ZIP hỏng phần được kiểm tra, PDF không đọc được, tên chứa đường dẫn/ký tự điều khiển hoặc quá 255 ký tự bị từ chối. Thử tên hợp lệ 255 ký tự, trùng tên khác nội dung, MIME vắng/octet-stream và ZIP x-zip-compressed. Kiểm tra không ghi đè. Cả hai trường trống vẫn nhận. Thử riêng 4.999/5.000/5.001 và 2.047/2.048/2.049 ký tự kể cả Unicode ngoài BMP, chỉ vượt trần bị chặn. URL chứa script hiển thị dạng chữ. |
| K5 · §16.8, BR20, AT14.2 | 2.4.1, 2.4.2, 2.4.4 → T2, T3, T5 | Gửi lại sau mất phản hồi, sau khi có v2, sau đóng và sau khóa khi còn quyền đọc, trả đúng biên nhận v1. Thu hồi quyền trước retry thì từ chối. Thay từng trường hoặc byte cùng kích thước và giữ khóa thì xung đột. Khác actor dùng cùng chuỗi khóa không nhận kết quả người khác. Cùng nội dung, khóa mới, căn cứ mới hợp lệ thì tạo bản kế tiếp. Kiểm tra riêng sai tham chiếu và dấu mẫu cũ. |
| K6 · §3.18, AT07.4, AT09.3–4, AT14.1, AT22.3/13/14 | 2.4.2, 2.4.3, 2.4.4, 2.5.4 → T2, T3, T6 | Hai actor cùng v0 hoặc cùng v1, đảo thứ tự thắng, chỉ một bản kế tiếp, bên thua VERSION_CONFLICT. Cùng actor cùng khóa cùng dữ liệu nhận một kết quả, cùng khóa khác dữ liệu báo xung đột khóa. Hai mốc độc lập, hồ sơ không đổi thì cả hai thành công. Chờ khóa qua giờ đóng phải dùng giờ mới. Gia hạn thắng thì dùng lịch mới, nộp trước gia hạn giữ phân loại cũ. Nộp đúng đóng thắng thì bản mới nhất được xét chấm và chặn kết luận thiếu. Chấm trước hoặc hồ sơ đã kết thúc thì lượt mới thất bại. Thay phân công trước thì kiểm lại căn cứ cũ. Lặp cả hai thứ tự với provider thật, kiểm tra trạng thái, audit và rollback. |
| K7 · NFR02/03/08, AT14.2/16 | 2.3.3, 2.4.4, 2.4.5, 2.6.1 → T2, T3, T6 | Lỗi đọc, hết khả năng ghi, lỗi promote, insert, lệnh M2, chống lặp, audit. So trước/sau số hàng, phiên bản, phản hồi, project.version, trạng thái, audit, tệp và bằng chứng. Giao dịch hủy chỉ dọn khi khớp liên kết và không tham chiếu. Commit có thật nhưng mất phản hồi phải tìm lại đúng bản. CSDL mất kết nối, giao dịch đang chạy, marker hỏng, checksum lệch hoặc tham chiếu lạ phải giữ để đối chiếu. Thử khởi động lại và dọn lỗi sau commit. Log loại trừ payload, token và thông tin nhạy cảm. |
| K8 · FR08/12, BM12, D2–D3, AT07.11, AT13, AT21 | 2.5.1, 2.5.2, 2.5.3 → T4, T6 | Hai mốc P, F. A thiếu cả hai. B có P trễ v1, đúng hạn v2 và F trễ. C có P và F trễ. Thêm nhóm nháp và nhóm kết thúc trước phân công đều bị loại. P trả (đã nộp 2, chưa nộp 1, trễ 1), F trả (2,1,2), tổng chưa nộp 2 và trễ 3. Chỉ B trả (0,1) cho hai tổng. Chỉ A trả (2,0). Thay A bằng hồ sơ kết thúc từ Đang thực hiện, vẫn đếm theo D2. Kiểm tra lớp trống, mốc chưa có bài, tiến độ sau cuối kỳ, hai map thiếu khóa của mốc chưa nộp. Lọc từng trường và kết hợp, phân công cũ, quyền kiêm nhiệm, trạng thái sai, ID ngoài lớp và tập hợp lệ rỗng. Đo số truy vấn khi tăng số hồ sơ, phát hiện truy vấn lặp từng dòng. |
| K9 · FR15, AT07.4, AT07.14, AT22.2–3, AT22.13–14 | 2.5.4, 2.4.3 → T4, T6 | Chỉ có tiến độ thì ID cuối kỳ rỗng. Có v1/v2 cuối kỳ chọn v2 kể cả đúng lúc đóng. Trả giờ đóng mới sau gia hạn, giữ giờ đã khóa khi lịch chung thay đổi. Thử thiếu và thừa mốc FINAL. Phân công sau đóng, chỉ nhận trễ hoặc còn ngoại lệ thì chưa đủ căn cứ xác nhận thiếu. Kiểm tra phân công thay thế thiếu lịch sử và trường hợp đã xác minh đủ. M2 chỉ xét xác nhận sau đóng, đúng trạng thái, có lý do, hết ngoại lệ liên quan và chưa có bài. Không tự gán điểm. |
| K10 · UI07, NFR01/05 | 2.3.4, 2.3.5, 2.6.1 → T5, T6 | MockMvc và HTTP thật. Kiểm tra CSRF thiếu/sai/đúng, cookie, multipart 22.020.095/22.020.096/22.020.097 byte với tệp trong giới hạn, tệp quá cỡ, HTTP 413 cho phần vượt. Thử sai kiểu khi đã mất quyền, XSS, trường trái phép, dữ liệu ẩn cũ, flash, lịch trống, tên dài, lỗi trùng khóa và phiên bản, tải lại, gửi kép và mất phản hồi. Kiểm tra thao tác bàn phím, focus, nhãn, chọn lại tệp và giờ Việt Nam. Trình duyệt theo các khoảng dưới 768, 768–1023, 1024–1279, từ 1280 px. 390 px và NFR04 chỉ tham khảo. |
| K11 · NFR06/07, AT01/16 | 2.4.5, 2.6.2 → T6 | Trên bộ sạch có quyền sử dụng, kiểm tra khởi động, chọn provider, CSS, lịch sử CPM01 lớp 05/06 và tải bản cũ. Thử nộp tiếp với lịch hợp lệ. Khi nghiệm thu chung, phục hồi đồng bộ CSDL và kho sang môi trường riêng, so metadata, checksum, tệp tải và kết quả công bố theo quyền. Không dùng XID cụm gốc để dọn trên cụm phục hồi. |

## 8. Lệnh kiểm chứng dự kiến và tiêu chí bàn giao

Chỉ sau duyệt. Chạy từng lớp liên quan khi phát triển, sau đó nhóm nhỏ nhất cần cho mốc tương ứng. Dùng lại kết quả còn hiệu lực. Trước Testcontainers, kiểm tra Docker Desktop Linux containers/WSL 2 bằng docker version và docker info. PostgreSQL 18.7 qua PostgresTestContainer.create() và CourseProjectApplication.application() hoặc cấu hình Asia/Ho_Chi_Minh. Kho thử riêng, seed tự động tắt trừ kiểm tra CPM01. Nếu có clean, build CSS lại trước package/verify.

| Nhóm | Lệnh từ thư mục gốc |
| --- | --- |
| A | `.\mvnw.cmd -B -ntp "-Dtest=SubmissionPolicyTest,SubmissionAccessTest" test` |
| B | `.\mvnw.cmd -B -ntp "-Dtest=SubmissionServiceIntegrationTest,StorageTest" test` |
| C | `.\mvnw.cmd -B -ntp "-Dtest=SubmissionReplayIntegrationTest,SubmissionRaceIntegrationTest,StorageTransactionTest" test` |
| D | `.\mvnw.cmd -B -ntp "-Dtest=SubmissionQueryIntegrationTest,MilestoneQueryIntegrationTest" test` |
| E | `npm run build:css` rồi `.\mvnw.cmd -B -ntp "-Dtest=SubmissionWebMvcTest,SubmissionHttpIntegrationTest,MultipartUploadTest,WebSecurityTest,MilestoneWebMvcTest" test` |
| F | `.\mvnw.cmd -B -ntp "-Dtest=MilestoneSchedulePolicyTest,MilestoneServiceIntegrationTest,ContractSurfaceTest,ProviderSelectionTest,AssessmentConsumerTest,AcademicConsumerTest,RegistrationConsumerTest,DatabaseStartupTest" test` |

Mỗi nhóm cần build thành công, đúng lớp được chạy, không có ca lỗi hoặc bị bỏ qua trong phạm vi cần xác minh. So cả kết quả ngoài HTTP, dữ liệu đọc sau commit và tệp trên đĩa. Kiểm tra đóng gói kho bằng DockerStorageStartupTest nếu sửa hạ tầng kho. Khi có thay đổi hợp đồng được duyệt riêng, bổ sung SharedTypesTest và kiểm tra ba bộ ConsumerExpectations theo Git workflow.

**Nghiệm thu độc lập M1** yêu cầu K1–K10 ở các đường gọi M1 có thể tái hiện, gồm PostgreSQL, kho thật, lịch M1 và fake M2/M3 trong test. Ghi riêng nhánh chưa chạy hoặc chỉ kiểm tra bằng fake. **Nghiệm thu tích hợp** cần xác minh nguồn dữ liệu D2, khóa và rollback với provider thật, UI01/UI07 qua trình duyệt, xử lý stub, liên kết đến chấm và xác nhận thiếu bài, cùng AT01/16. Khi thiếu một trong các bằng chứng đó, ghi rõ phần còn chờ.

**Mốc dừng** — Theo AGENTS và MODULE_WORKFLOW, giai đoạn 12 duyệt chung thiết kế và kế hoạch. Chỉ chuyển sang 13 khi người dùng xác nhận rõ phiên bản này. Thay đổi lớn sau duyệt cần bản riêng và duyệt lại.
