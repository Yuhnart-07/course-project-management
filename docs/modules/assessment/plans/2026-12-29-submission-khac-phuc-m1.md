# M1 Assessment · Kế hoạch khắc phục submission

**Phiên bản 1.0 · 29/12/2026 · Chờ duyệt cả năm giai đoạn**

**Mục tiêu** — Khắc phục S01–S06. Bổ sung bằng chứng cho K1–K11 của [thiết kế và kế hoạch 1.1 đã duyệt](2026-12-29-submodule-2-submission.md). Giữ nguyên bản gốc, mã yêu cầu và checkbox trong [yêu cầu M1](../REQUIREMENTS.md). Bản này chỉ điều chỉnh các điểm nêu cụ thể dưới đây.

**Nền rà soát** — main tại 6027bb5 cùng thay đổi chưa commit của milestone, submission và feedback. SHA-256 bản 1.1 là `51BAB779DB23DE31EBF366682B83D2F81FF005D9B4562ABB4C11384B44761D89`. RULE_ver12 có SHA-256 `4FE92B3809664CBB75FF8016F07F4428E0B4C450AECF3F4BDC0A7816933D8AA2`. Nhật ký cũ ghi 107 ca qua 25 lớp, gồm 18 ca ở tám lớp nghiệp vụ submission. Chỉ dùng làm mốc so sánh. UI07 đã nối feedback sau lần kiểm tra này.

**Căn cứ** — RULE_ver12 §3.2–3.3, §3.9–3.18, §16.6–16.9, §16.11, FR09, BR11–14, BR19–20, BR24, BM09/BM12, UI07, UC-031–034 và UC-049–051. Đọc cùng [nghiệp vụ](../../../business/modules/assessment.md), [AT](../../../testing/assessment.md), [giao dịch](../../../contracts/CROSS_MODULE_TRANSACTIONS.md), [kho tệp](../../../rules/domains/file-storage.md), [hợp đồng M1](../../../contracts/ASSESSMENT_CONTRACTS.md), [M2](../../../contracts/REGISTRATION_CONTRACTS.md), [M3](../../../contracts/ACADEMIC_CONTRACTS.md) và [ranh giới](../../../architecture/MODULE_BOUNDARIES.md). Ma trận §7 bản 1.1 tiếp tục áp dụng đầy đủ, kể cả các biến thể không lặp lại ở đây.

## Quyết định trình duyệt

| Vấn đề | Thay đổi trong M1 | Điều kiện đạt |
| --- | --- | --- |
| S01 · Căn cứ phân công | BM09 mang thêm ID phân công đã thấy. So lại dưới khóa cho lượt mới. | Thay GVHD dù version hồ sơ đứng yên vẫn chặn thao tác cũ. Retry hợp lệ còn quyền trả bản cũ. |
| S02 · Bằng chứng hỏng | Định vị bằng chứng mới bằng dấu của tài khoản, thao tác và khóa. Bảo toàn khả năng phục hồi tệp cũ. | Lỗi đã định vị ở A chặn A, B độc lập vẫn nộp được. Không xóa khi chưa rõ kết quả. |
| S03 · Sai biên nhận | Đối chiếu chính hàng được tham chiếu và tệp với dữ liệu gửi lại. | Đổi liên kết v1 sang v2 của cùng người, kể cả tệp giống nhau, không trả nhầm bản. |
| S04 · Log | Loại khóa kho ở cả hai cảnh báo và kiểm tra đầu ra. | Lỗi vẫn tra được theo loại sự cố và trạng thái, không lộ dữ liệu lưu trữ. |
| S05 · Đọc lịch | Đọc theo tập cho lịch sử và tổng hợp một hồ sơ, đo riêng báo cáo lớp. | Số truy vấn không tăng theo số mốc hoặc số hồ sơ trong cùng tập thử. |
| S06 · UI07 | Dùng thành phần chung phù hợp, phân biệt bản được xác nhận và bản mới nhất, giữ liên kết feedback. | Dùng được bằng bàn phím, báo lỗi đúng ngữ cảnh, mất quyền không giữ thông tin cũ. |

### Đối chiếu thực tế tại trường đại học

- [Monash · Moodle](https://www.monash.edu/student-academic-success/moodle/moodle-assignments/submit-a-group-assignment) mô tả nhiều hình thức nộp nhóm, gồm một thành viên nộp đại diện. Áp dụng theo §3.10 bằng lịch sử chung, ghi đúng người gửi, thử hai thành viên. Giữ quyền nộp của mọi thành viên chính thức.
- [University of Southampton · Turnitin](https://elearn.soton.ac.uk/knowledge-base/how-to-view-your-turnitin-submission-and-feedback-score/) hướng dẫn kiểm tra ID, thời điểm và tệp trên biên nhận. UI07 sẽ chỉ rõ mốc, phiên bản, tên tệp và thời điểm của bản được xác nhận, đối chiếu với ID nội bộ. Giữ biên nhận hiện có trên trang.
- [Arkansas State University · Canvas](https://kb.astate.edu/books/canvas-instructor-how-tos/page/how-do-i-view-the-details-of-a-submission-for-a-student-in-speedgrader) hướng dẫn xem bản trước và nhận biết khi đang xem bản cũ. Áp dụng khi gửi lại yêu cầu v1 sau khi đã có v2. Hiển thị rõ v1 đã tiếp nhận và v2 đang mới nhất.
- Những tài liệu này cung cấp kinh nghiệm giao diện. Căn cứ cho khóa, XID, chống lặp và phạm vi thống kê là quy tắc nội bộ. D1 giữ mô tả và URL tùy chọn, tệp bắt buộc. D2 giữ hồ sơ từng vào thực hiện. D3 tính từng cặp hồ sơ–mốc theo bản mới nhất.

### Giới hạn và cách thực hiện

Sau duyệt dùng `executing-plans` theo từng giai đoạn. Java 17, Spring Boot 4.2.0, JPA/JDBC, PostgreSQL 18.7, Thymeleaf, Tailwind 4.3.5, JavaScript thuần. Không đổi hợp đồng công khai, migration, cấu hình chung, thư viện, stub hoặc mã M2/M3. Không đọc bảng M2 từ mã chạy thật. Chỉ fake trong test. Không tự commit, đổi nhánh hoặc tạo worktree.

Đường dẫn Java dưới đây tính từ `src/main/java/vn/edu/ptit/courseproject/assessment/submission/`. Test phản chiếu dưới `src/test/java/vn/edu/ptit/courseproject/assessment/submission/`. Giao diện tính từ `src/main/resources/`. Tên lớp Java tương ứng tệp .java. Các lớp mới nêu rõ vị trí. Giữ tương thích với `feedback/support/FeedbackTestSupport` đang kế thừa bộ dựng dữ liệu submission.

Mỗi mục thực hiện theo thứ tự viết ca tái hiện, chạy lớp liên quan, ghi nhận nguyên nhân, sửa tối thiểu, chạy lại và so trạng thái. Ca bổ sung có thể đạt ngay nếu hành vi đã đúng. Không sửa mã chỉ để tạo thất bại. Ghi nối [MODULE1.md](../MODULE1.md) theo AGENTS §6. Nếu cần thay đổi vượt quyền, dừng riêng phần đó và trình bản điều chỉnh. Không chuyển giai đoạn khi còn lỗi thuộc phần vừa thay đổi chưa giải thích được.

## Giai đoạn 1 · S01–S04, bảo toàn thao tác và tệp

**1.1 · S01, K1/K2/K5/K6.** Sửa `presentation/form/SubmissionForm`, `application/dto/SubmissionInput`, `domain/SubmissionPolicy`, `application/SubmissionHistoryService`, `presentation/SubmissionController`, `application/SubmissionWriter`, `application/SubmissionFingerprint` và `templates/assessment/submission/fragments/submission-form.html`. Cập nhật nơi khởi tạo input và fixture M1 liên quan.

1. Thử mở biểu mẫu khi phân công A, thay bằng B với cùng project.version, gửi lại biểu mẫu A. Thử thêm trường hợp version tăng, phân công kết thúc, trường lặp, thiếu và sai kiểu.
2. Lấy `expectedAssignmentId` từ cùng bản ghi dùng hiển thị GVHD. Thêm vào danh sách trường cho phép. Kiểm tra quyền trước lỗi kiểu. ID này chỉ để so dữ liệu cũ. Lấy quyền và phân công thật từ máy chủ. Dưới khóa so projectId, currentAssignmentId, ID đã thấy và hiệu lực. Dữ liệu đã thay đổi trả VERSION_CONFLICT, mất quyền trả ACCESS_DENIED. Không ghi gì khi bị từ chối.
3. Phân giải khóa đã ghi trước kiểm tra phiên bản và phân công cũ. Phân biệt yêu cầu mới bằng khóa `v2.<UUID>` do máy chủ sinh (dấu chấm nằm ngoài mẫu cũ `[A-Za-z0-9_-]{1,100}`, V011 cho phép chuỗi này), trong giới hạn 100 ký tự. Dấu nội dung mới gồm cả expectedAssignmentId. Giữ thuật toán cũ cho retry khóa đúng mẫu cũ đã ghi, không suy đoán dấu sample-. Khóa cũ chưa ghi thiếu căn cứ phải tải lại. Không cho dùng định dạng cũ để vượt kiểm tra lượt mới. Thử cả hai thế hệ và cùng khóa mới đổi ID.

**1.2 · S02, K5/K7/K11.** Sửa `infrastructure/storage/SubmissionPublication`, `LocalSubmissionStorage`. Thêm `infrastructure/storage/SubmissionPendingEvidence` và test cùng tầng `SubmissionPendingEvidenceTest`.

1. Dựng hai yêu cầu A và B. Làm hỏng bằng chứng A trong kho thử, xác nhận B hiện bị ảnh hưởng. Thử cả trường hợp cùng chuỗi khóa khác tài khoản, ghi dở, khởi động lại, hai giao dịch chạy song song.
2. Với định dạng mới, dùng tên dạng `<dấu phạm vi>.<UUID>.pending-v2` trong temporary. Dấu tính từ bộ trường phân định độ dài gồm actor, operation và khóa, không gồm nội dung bài. Tên do máy chủ sinh, kiểm tra định dạng, thư mục và liên kết trước I/O. Ghi bằng chứng vào tệp riêng rồi công bố nguyên tử trước khi tạo liên kết tệp chính. Không ghi đè. Giữ XID, dấu yêu cầu và checksum. Đọc đúng phạm vi dưới khóa yêu cầu. Không mở nội dung tệp khác. Đối chiếu tên với nội dung, giữ nguyên khi hỏng, mâu thuẫn hoặc có nhiều kết quả chưa rõ.
3. Giữ `recover(String key)` theo UUID cho cả hai định dạng. Bằng chứng cũ `UUID.pending` chưa có dấu trong tên chỉ tra khi xử lý khóa cũ. Khóa mới dùng không gian riêng đã xác minh chưa được dùng ở bản cũ. Nếu không phân định được nguồn, giữ bằng chứng và chặn lượt có thể trùng, ghi nhận cần đối chiếu. Không bỏ qua tệp cũ bị hỏng để cho phép retry chưa xác minh. Không tự di chuyển hoặc quét xóa kho thật.
4. Chỉ dọn khi đã xác nhận rollback, không tham chiếu và đúng liên kết sở hữu. Khi commit khớp, giữ tệp chính và dọn bằng chứng phụ an toàn. Thử lỗi trước và sau công bố, lỗi đọc thư mục, tệp tạm còn sót, CSDL mất kết nối. Không dựa vào tuổi tệp. Đối chiếu quy trình phục hồi với StorageTransactionTest.

**1.3 · S03, K5.** Sửa `application/SubmissionService` và `infrastructure/persistence/SubmissionRepository`. Bổ sung `application/SubmissionReplayIntegrationTest`.

1. Sau v1 và v2, đổi resource_id của yêu cầu v1 trong fixture sang v2 cùng người và mốc. Chạy với byte giống và khác nhau, tham chiếu thiếu, tên hoặc metadata lệch, tệp mất và tệp cùng kích thước bị thay.
2. Trước khi trả receipt, kiểm quyền, dấu yêu cầu, tác giả, hồ sơ, mốc, version_no bằng phiên bản căn cứ cộng một, tên và nội dung BM09 đã chuẩn hóa, checksum đầu vào và hàng lưu. Kiểm tra kích thước, checksum tệp trên đĩa qua luồng đã xác minh. Dùng cùng logic cho retry trực tiếp, sau va chạm và sau lỗi giao dịch. Nội dung gửi khác trả DUPLICATE_REQUEST_CONFLICT. Dấu khớp nhưng tham chiếu sai trả FILE_STORAGE_FAILED an toàn và giữ dữ liệu để đối chiếu. Không tạo bản thay thế.

**1.4 · S04, K7.** Trong hai lớp kho tại 1.2, thay cảnh báo chứa key bằng loại sự cố và trạng thái giao dịch. Thu log bằng tiện ích kiểm thử sẵn có của dự án khi lỗi dọn tạm và khi recover trả PENDING. Kiểm tra không xuất khóa, đường dẫn, nội dung, token, tên tệp và dữ liệu nhận dạng. Không đưa giá trị thực vào nhật ký bằng chứng.

**Kết thúc** — Chạy nhóm A bên dưới. Chứng minh thao tác cũ bị chặn, retry đúng bản, giao dịch lỗi được cô lập và cảnh báo an toàn.

## Giai đoạn 2 · Cạnh tranh, gửi lặp và rollback

**Tệp** — Mở rộng `support/SubmissionTestSupport`, `application/SubmissionRaceIntegrationTest`, `SubmissionReplayIntegrationTest`, `SubmissionServiceIntegrationTest`. Thêm `application/SubmissionFailureIntegrationTest` và `support/SubmissionTransactionFixture`. Chỉ sửa service, writer, repository hoặc kho khi ca kiểm thử chỉ ra sai lệch trong phạm vi đã duyệt.

1. **K2/K3 · Thiết lập.** Dùng PostgreSQL, kho riêng và MilestoneQuery thật. Fake chủ dữ liệu chỉ trong test tham gia giao dịch đang gọi, lấy khóa lớp → nhóm và thành viên → hồ sơ → phân công → mốc tăng theo ID → phiên bản → bảng điểm khi liên quan. Kiểm tra không để lệnh M2 lấy khóa hồ sơ lần đầu sau khóa mốc. Ghi dấu thứ tự và xác nhận bằng kết nối độc lập đang chờ. Kiểm tra giờ máy chủ sau khi chờ. Dùng barrier/latch có giới hạn thời gian, không dùng sleep để suy đoán ai thắng.
2. **K2 · Trạng thái.** Xét PROGRESS và FINAL với IN_PROGRESS và FINAL_SUBMITTED. Xác nhận tiến độ giữ trạng thái, FINAL v1 thiếu tiến độ vẫn chuyển đúng một lần, v2 giữ trạng thái. Chạy bảng tham số mọi trạng thái bị cấm trong K2, PREPARING, CLOSED, APPROVED thiếu GVHD, khóa chấm dù trạng thái còn mở, bảng đã trả, sai loại, sai lớp và giả thành viên. Kiểm tra dữ liệu không đổi sau từ chối.
3. **K3 · Biên.** Dùng mốc thời gian ±1 µs quanh mở, hạn, đóng, kể cả hạn bằng đóng và cả ba trùng nhau. Thực hiện đúng các ví dụ ngày giờ ở K3 gốc. So nhóm A/B, lịch riêng và chung, chỉ kéo đóng, kéo hạn, hồ sơ đã chấm, bản cũ trễ và bản mới đúng hạn. Đọc lại ba thời điểm, submitted_at và is_late. Không thay phản hồi hay trừ điểm.
4. **K5 · Retry.** Cùng khóa sau mất phản hồi, sau v2, sau đóng và sau khóa chấm còn quyền đều nhận cùng ID, thời điểm và phân loại. Thu hồi quyền chính actor trước khi thử lại phải bị chặn. Đổi lần lượt trường nghiệp vụ hợp lệ, tên, byte cùng độ dài, thử cùng chuỗi khóa khác actor, cùng nội dung nhưng khóa và căn cứ mới. Xác minh không phát sinh thêm bản, tệp hoặc audit ngoài dự kiến.
5. **K6 · Hai giao dịch.** Đảo thứ tự hai người ở v0 và v1. Một thành công, bên thua VERSION_CONFLICT. Cùng actor và khóa trả cùng bản hoặc xung đột nội dung. Hai mốc độc lập cùng thành công khi version hồ sơ không đổi. Chờ qua giờ đóng thì từ chối. Gia hạn thắng dùng lịch mới, nộp thắng giữ snapshot cũ. Thử thay phân công, khóa chấm và kết thúc thiếu bài ở cả hai thứ tự. Mô phỏng phía chưa có bằng giao dịch thử có khóa và đọc lại, không tạo chức năng grading hay kết thúc thật. Đúng lúc đóng nhận bản mới, chỉ sau đóng mới xét chấm hoặc thiếu bài. Bản thắng chặn kết luận thiếu. Khi đã khóa hoặc kết thúc, lượt mới bị từ chối.
6. **K7 · Sự cố.** Gây lỗi có kiểm soát khi đọc, ghi tạm, promote, insert, lệnh M2, ghi chống lặp và audit. Thử mất kết nối trước và sau commit, transaction còn chạy, lỗi callback, khởi động lại, checksum sai, tham chiếu lạ, liên kết khác cùng byte. Gọi qua proxy SubmissionService và kho thật. Chỉ sử dụng tài nguyên thử. Sau mỗi ca dùng kết nối mới so submissions, request_deduplications, phản hồi, trạng thái, version, chuyển trạng thái, audit, tệp chính, .part và bằng chứng. Nếu commit thành công chỉ có một kết quả. Rollback không để lại dữ liệu nghiệp vụ. Chưa xác định thì bảo toàn bằng chứng và không cho gửi lại mù.

**Kết thúc** — Nhóm B đạt. Báo riêng thứ tự khóa quan sát được của fake, không xác nhận thay M2/M3.

## Giai đoạn 3 · Ba truy vấn và quyết định D2–D3

**Tệp** — Mở rộng `application/SubmissionQueryIntegrationTest`, `support/SubmissionTestSupport`. Thêm `support/SubmissionScopeFixture`. Kiểm tra `application/SubmissionAccess`, `SubmissionProjectScope`, `SubmissionQueryService` và `infrastructure/persistence/SubmissionReadDao`. Giữ nguyên ba chữ ký SubmissionQuery.

1. **K1/K8 · Phạm vi.** Thay dữ liệu thử cố định bằng tập theo lớp, actor, trạng thái, phân công hiện hành/cuối và lịch sử từng vào thực hiện. Xét thành viên, GVHD cũ/mới, GVHD cuối, phụ trách lớp, kiêm nhiệm và Phòng Giáo vụ. Mất một vai trò chỉ giữ quyền còn lại. Sinh viên xem nhóm mình, không lấy báo cáo lớp. Thiếu căn cứ D2 phải báo không đủ dữ liệu. Không suy từ việc đã có tệp.
2. **K8 · getSubmissionSummary.** Có lịch cho mọi mốc. Mốc chưa nộp vắng trong cả hai map. Tạo v1 trễ, gia hạn, v2 đúng hạn và kiểm tra hai map cùng lấy v2. Giữ lịch sử v1. Thử tiến độ sau cuối kỳ.
3. **K8 · getClassSubmissionSummary.** Tạo A thiếu P và F, B có P trễ v1 rồi đúng hạn v2 và F trễ, C trễ cả hai. Thêm nháp và hồ sơ kết thúc trước phân công. Kiểm tra từng ô sau lọc.

| Phạm vi | P (đã nộp, thiếu, trễ) | F (đã nộp, thiếu, trễ) | Tổng thiếu | Tổng trễ |
| --- | --- | --- | ---: | ---: |
| A + B + C | 2, 1, 1 | 2, 1, 2 | 2 | 3 |
| Chỉ A | 0, 1, 0 | 0, 1, 0 | 2 | 0 |
| Chỉ B | 1, 0, 0 | 1, 0, 1 | 0 | 1 |
| Chỉ C | 1, 0, 1 | 1, 0, 1 | 0 | 2 |

4. Thay A bằng hồ sơ kết thúc sau khi đã vào thực hiện, giữ nguyên tổng. Thử từng bộ lọc và kết hợp, phân công cũ, trạng thái sai, ID ngoài lớp, lớp trống, mốc chưa ai nộp và tập được phép rỗng. Không mở rộng quyền khi bộ lọc sai. Tổng theo mốc khớp tổng toàn lớp, trễ luôn thuộc đã nộp.
5. **K9 · getFinalSubmissionEvidence.** Thử chỉ tiến độ, FINAL v1/v2 và v2 đúng đóng, gia hạn, khóa chấm trước đổi lịch chung, thiếu hoặc thừa FINAL. Nếu schema chặn dữ liệu thừa, dùng MilestoneQuery giả riêng cho nhánh phòng vệ, giữ nguyên constraint. Thử phân công sau đóng, chỉ kéo nhận trễ, ngoại lệ mở, thay GVHD thiếu lịch sử và căn cứ đã xác minh. So ID mới nhất, effectiveClose, gradingLocked, opportunityEvidence và quyền phụ trách. Lỗi truy vấn phải truyền ra, không được hiểu là thiếu bài. M2 giữ quyền quyết định UC-065.

**Kết thúc** — Nhóm C đạt qua interface với fixture. Chưa đăng ký provider thật khi M2 chưa cung cấp tập hồ sơ đủ quyền và lịch sử.

## Giai đoạn 4 · S05–S06, UI07 và hồi quy M1

**4.1 · S05, K3/K8.** Thêm `application/SubmissionScheduleReader` và `application/SubmissionScheduleReadIntegrationTest`. Nối vào `SubmissionHistoryService`, `SubmissionQueryService`, `infrastructure/SubmissionConfiguration` và cấu hình test.

- Sau kiểm quyền, đọc danh sách mốc theo lớp một lần, lấy gia hạn theo tập và khóa chấm một lần cho hồ sơ. Nhóm theo mốc, dùng lại `MilestoneSchedulePolicy.computeEffectiveSchedule` và thứ tự gia hạn của milestone. Giữ lịch áp dụng theo cutoff khóa và không lộ gia hạn nhóm khác. Không cache xuyên giao dịch. Luồng ghi tiếp tục đọc lịch hiện hành dưới khóa.
- So từng kết quả với MilestoneQuery thật trên cùng dữ liệu ổn định. Đếm SQL bằng bộ đếm chỉ trong test, tách khâu dựng dữ liệu và truy vấn đối chiếu. So 1 và 20 mốc cho history/summary, 2 và 40 hồ sơ cùng số mốc cho báo cáo lớp. Cùng hình dạng dữ liệu có bài và có gia hạn, số lệnh đọc M1 không tăng theo số dòng. Ghi số đo trước và sau cho từng đường gọi.

**4.2 · S06, K1/K4/K10.** Sửa `templates/assessment/submission/detail.html`, `fragments/submission-form.html`, `fragments/version-history.html` cùng thư mục, `static/js/assessment/submission-form.js`, `presentation/SubmissionController` và `presentation/viewmodel/SubmissionPage`. Dùng [MASTER](../../../../design-system/MASTER.md) và [fragment có sẵn](../../../guides/UI_COMPONENTS.md).

- Dùng tabs cho điều hướng sẵn có theo quyền, badge cho trạng thái, error-summary có focus và nhãn lỗi. Giữ nhãn tiếng Việt, giờ Việt Nam, lịch đang áp dụng và lịch lúc nhận, tên và dung lượng tệp. Giữ liên kết lịch nhóm, giám sát, số phản hồi từng bản khi có provider. Không tạo đường dẫn chưa khả dụng.
- Sau POST thành công, GET tra đúng bản trong lịch sử đã lọc quyền. Phân biệt bản cũ và mới nhất theo hướng dẫn trường ở trên. Không tin nội dung biên nhận do trình duyệt gửi. Phân biệt lỗi nhập, lịch, phiên bản, trùng khóa, kho và 413. Giữ trường hợp lệ khi còn quyền, hướng dẫn chọn lại tệp khi cần, mất phản hồi cho retry cùng khóa. Mất quyền xóa dữ liệu cũ kể cả trường ẩn, không lưu vào flash. Không tự đổi phiên bản rồi gửi lại.
- Mở rộng `application/SubmissionAccessTest`, `domain/SubmissionPolicyTest`, `StorageTest`, `presentation/SubmissionWebMvcTest` và `SubmissionHttpIntegrationTest`. Thêm `presentation/SubmissionNavigationIntegrationTest` cho luồng liên kết.

**4.3 · Ca giao diện và hồi quy.**

1. **K1.** Xem và tải v1 sau v2 với thành viên thường, trưởng nhóm, GVHD hiện hành và cuối ở cả hai trạng thái kết thúc. So byte, checksum, MIME, attachment và no-store. Thử GVHD bị thay, phụ trách riêng, kiêm nhiệm, giáo vụ, nhóm khác, khách, khóa tài khoản, hết phiên, mật khẩu tạm. Dùng fake trong phạm vi có thể mô phỏng. Đổi ID hồ sơ, mốc, lớp, bài, gửi kèm trường sai. Không lộ dữ liệu qua DOM, header, số đếm và lỗi. Thiếu tệp hoặc sai checksum không gửi byte bài.
2. **K4.** PDF/ZIP tại 20.971.519, 20.971.520 và 20.971.521 byte. Thiếu, rỗng, 1 byte sai, sai đuôi, cấu trúc hỏng trong phạm vi kiểm tra, MIME mâu thuẫn, vắng, octet-stream, x-zip-compressed. Tên dài 255/256, đường dẫn, ký tự điều khiển, tên trùng khác byte. Mô tả 4.999/5.000/5.001 và URL 2.047/2.048/2.049 ký tự gồm Unicode ngoài BMP. Thử trống, XSS và URL dạng script chỉ hiện chữ. Kiểm tra cả dữ liệu lưu và tệp sau từ chối.
3. **K10.** MockMvc và HTTP qua servlet thật với CSRF thiếu/sai/đúng, cookie, tên trường trùng, trường giả actor/giờ/khóa kho, tệp thừa. Đo toàn thân multipart gồm boundary và header tại 22.020.095/22.020.096/22.020.097 byte, tệp hợp lệ dưới giới hạn. Hai mức đầu qua giới hạn dung lượng, mức cuối trả 413, không ghi dữ liệu. Thử riêng tệp quá cỡ. Kiểm tra lịch trống, tên dài, lỗi khi mất quyền, tải lại, nút quay lại, gửi kép và mất mạng.
4. **K3/K10.** Tạo bài qua service, kiểm tra UI08 chặn đổi loại/xóa và UC-069 phản ánh đúng phiên bản, phân loại. Kiểm tra UI07 có và vắng feedback, số phản hồi đúng từng bản, tải đúng bản cũ. Thử trình duyệt trên môi trường thử M1 khi có thể với bàn phím, focus và chiều rộng 767/768/1023/1024/1279/1280 px, thêm 390 px tham khảo. Ghi rõ những gì chỉ kiểm tra được qua HTML. Để riêng nghiệm thu đăng nhập thật.

**Kết thúc** — Nhóm D đạt, ghi nhận đo SQL và bằng chứng UI. Không suy ra thao tác trình duyệt thành công từ MockMvc.

## Giai đoạn 5 · K11 và đối chiếu toàn bộ K1–K11

1. **K11, AT01/16.** Thêm `application/SubmissionSeedIntegrationTest`. Dùng bản sao CPM01 trong PostgreSQL và kho thử riêng, đúng bộ seed. Kiểm tra khởi động, version Flyway, provider, CSS, lịch sử lớp 05/06, tên, metadata, checksum và tải bản cũ qua service. Với đồng hồ thử và lịch hợp lệ, nộp tiếp, so phiên bản và giữ bài cũ. Không chỉnh seed gốc. Thử phục hồi cặp CSDL và kho nhất quán vào môi trường thử tách biệt, kiểm tra lại lịch sử và tệp theo quyền. Cách ly bằng chứng đang chờ của cụm cũ, không dùng XID cũ để quyết định dọn ở cụm khác. Nếu thiếu công cụ, bộ dữ liệu hay quyền, ghi rõ phần chưa chạy. AT16 toàn hệ thống gồm kết quả công bố chờ tích hợp.
2. Kiểm tra thay đổi từ đầu đợt. Chạy nhóm E và các lớp A–D bị ảnh hưởng sau lần đạt gần nhất. Đối chiếu hồi quy milestone và feedback, đặc biệt constructor dùng chung trong test, điều kiện tạo bean, liên kết, quyền và khóa. Không dùng @Primary che stub. Không chạy toàn bộ repo ngoài mốc được phép.
3. Đối chiếu từng nhánh §7 bản 1.1 với yêu cầu, mã và bằng chứng. Ghi trong MODULE1.md mã K, tên lớp/phương thức, đầu vào, kết quả mong đợi và thực tế, môi trường, lệnh, log, số đạt/lỗi/bỏ qua và phần bị chặn. Khi chạy lại cùng lớp, chỉ lấy kết quả cuối đủ phạm vi trên mã tương ứng. Không cộng trùng lượt chạy. Ghi riêng ca giao diện thủ công.
4. Chỉ kết luận hoàn thành độc lập khi sáu vấn đề được xử lý, mọi nhánh tái hiện được trong M1 đã đạt, ca bỏ qua được giải quyết và có bằng chứng kiểm tra hồi quy. Nếu thiếu ca M1, liệt kê cụ thể. Không đổi checkbox người dùng.

### Bảng đối chiếu 27 yêu cầu

| Mã yêu cầu | Nhóm kiểm chứng | Giai đoạn chịu trách nhiệm |
| --- | --- | --- |
| 2.1.1, 2.1.2, 2.1.3, 2.1.4 | K1, K10 | 3, 4 |
| 2.2.1, 2.2.2, 2.2.3, 2.2.4 | K2, K6 | 1, 2 |
| 2.2.5, 2.2.6, 2.2.7 | K2, K3, K6 | 2, 4 |
| 2.3.1, 2.3.2, 2.3.3 | K4, K7 | 1, 2, 4 |
| 2.3.4, 2.3.5 | K4, K10 | 4 |
| 2.4.1, 2.4.2 | K5, K6 | 1, 2 |
| 2.4.3, 2.4.4 | K5, K6, K7, K9 | 1, 2, 3 |
| 2.4.5 | K7, K11 | 1, 2, 5 |
| 2.5.1, 2.5.2, 2.5.3 | K8 | 3, 4 |
| 2.5.4 | K6, K9 | 2, 3 |
| 2.6.1 | K1, K7, K10 | 1, 2, 4 |
| 2.6.2 | K11 | 5 |

### Lệnh dự kiến sau duyệt

Các nhóm A–E sau đây dành riêng cho bản khắc phục. Trước Testcontainers kiểm tra Docker Desktop Linux/WSL 2. Dùng PostgresTestContainer.create() và CourseProjectApplication.application() hoặc múi giờ Asia/Ho_Chi_Minh. Từ gốc repo, thay DANH_SACH bằng một lớp khi tái hiện hoặc cả dòng tương ứng khi kiểm tra giai đoạn.

```powershell
docker info --format '{{.OSType}}'
.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=DANH_SACH" test
```

| Nhóm | DANH_SACH |
| --- | --- |
| A | SubmissionPendingEvidenceTest,SubmissionReplayIntegrationTest,SubmissionServiceIntegrationTest,SubmissionPolicyTest,StorageTest,StorageTransactionTest,DockerStorageStartupTest |
| B | SubmissionRaceIntegrationTest,SubmissionFailureIntegrationTest,SubmissionServiceIntegrationTest,SubmissionReplayIntegrationTest,SubmissionPolicyTest,StorageTransactionTest |
| C | SubmissionAccessTest,SubmissionQueryIntegrationTest,MilestoneQueryIntegrationTest |
| D | SubmissionScheduleReadIntegrationTest,SubmissionQueryIntegrationTest,SubmissionNavigationIntegrationTest,SubmissionAccessTest,SubmissionPolicyTest,StorageTest,SubmissionWebMvcTest,SubmissionHttpIntegrationTest,MultipartUploadTest,WebSecurityTest,MilestoneWebMvcTest,FeedbackWebMvcTest |
| E | SubmissionSeedIntegrationTest,DatabaseStartupTest,ConsumerSeedParityTest,SeedStorageTest,DockerStorageStartupTest,ContractSurfaceTest,ProviderSelectionTest,AssessmentConsumerTest,RegistrationConsumerTest,AcademicConsumerTest,MilestoneSchedulePolicyTest,MilestoneServiceIntegrationTest,MilestoneQueryIntegrationTest,MilestoneWebMvcTest,FeedbackPolicyTest,FeedbackAccessTest,FeedbackServiceIntegrationTest,FeedbackConcurrencyIntegrationTest,SupervisedProjectQueryIntegrationTest,FeedbackWebMvcTest |

Trước D chạy `npm run build:css` và `node --check src/main/resources/static/js/assessment/submission-form.js`. Sau clean phải dựng lại CSS trước package/verify. Cuối đợt chạy `git diff --check` và kiểm tra riêng tệp chưa theo dõi. Xác nhận đúng lớp có chạy qua Surefire. Không tính build thành công thay cho kết quả nghiệp vụ.

### Phần chờ phối hợp

- **M2** cung cấp tập hồ sơ lớp đã lọc quyền và căn cứ D2. Xác minh khóa nhóm, hồ sơ, phân công, hành vi tăng version, ProjectCommand và UC-065 thực tế.
- **M3** xác minh UI01, phiên và mật khẩu tạm, AccountQuery, khóa lớp và AuditLogWriter thật. Phối hợp chọn provider và xử lý stub theo quy định trước khi ghép.
- **M1 và cả nhóm** thử khóa chấm thật khi grading sẵn sàng, chạy hai thứ tự cạnh tranh với provider thật, kiểm tra UI01/UI07 trên trình duyệt và phục hồi AT16 toàn hệ thống. Việc đổi chữ ký, migration hoặc vùng chung cần thống nhất riêng.

**Điểm dừng** — Chờ bạn duyệt kế hoạch khắc phục submission phiên bản 1.0 cho cả năm giai đoạn trong M1. Chưa triển khai hoặc chạy kiểm thử theo kế hoạch này.
