# Cơ sở dữ liệu · Thiết kế 33 bảng

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §2, 6.2, 14

**Bước 3 · Phương án 1.0 đã duyệt** · [Lược đồ DBML](schema.dbml) · [Từ điển cột](DATA_DICTIONARY.md) · [Migration](MIGRATION_GUIDE.md) · [Seed](SEED_DATA.md) · [Hợp đồng và khóa](../contracts/CROSS_MODULE_TRANSACTIONS.md)

## Thiết kế đích

Một PostgreSQL 18.7 cục bộ mỗi thành viên, database `course_project_management`, schema `public`, UTF-8. PostgreSQL lưu thời điểm có múi giờ, Java dùng Instant và hiển thị Asia/Ho_Chi_Minh. Dùng Long cho bigint, Integer cho integer, LocalDate cho date, Duration cho interval thời lượng, BigDecimal cho numeric. Mã trạng thái dùng Java Enum ánh xạ chuỗi và CHECK. Các khóa tự sinh dùng identity. Thời điểm ứng dụng lấy từ máy chủ. Phiên bản hồ sơ và bảng điểm được kiểm tra khi ghi.

| Chủ ghi | Bảng nền | Bổ sung | Cột trong từ điển |
| --- | ---: | ---: | ---: |
| Academic · Nhi | 9 | 1 | 83 |
| Registration · Vinh | 9 | 4 | 120 |
| Assessment · Huy | 6 | 4 | 95 |

Nguồn kế thừa là `CoSoDuLieu/LuocDoVatLy.dbml` tại workspace báo cáo, SHA-256 `7C4A1D7EB2F9EA3AD53A9F59C0C597CC133209F49CE0B0D65914DDACD4592752`. Mục 14 bên dưới giữ nội dung trích của Rule, gồm cả tình trạng tài liệu tại thời điểm ver12. Lược đồ đích dùng 33 bảng, 298 cột và 78 FK. Tên bảng ở §14 liên kết với quyền sở hữu theo [phân công 5.0](../../REQUIREMENTS.md).

### Cách áp dụng

- Với bản ghi bất biến, từ điển dùng created_at và thời điểm nghiệp vụ. Lược updated_at của registrations, review_decisions, submissions, feedbacks và audit_logs theo §14.1. Quyết định tiếp theo là một dòng mới cùng lần gửi. Kiểm tra chuỗi dưới khóa để giữ một kết quả hiện hành.
- CHECK áp dụng trên từng dòng. Kiểm tra cùng lớp qua quan hệ gián tiếp, số lượng thành viên, đại diện, phạm vi chủ đề, thứ tự liên mốc, định mức, ma trận điểm và quyền tại service theo §14.5. Kiểm tra dữ liệu trước khi ép kiểu numeric(4,2). Tính tổng cá nhân theo trọng số, làm tròn HALF_UP hai chữ số một lần sau khi cộng.
- Khi trả lại, xóa current_finalization_id và finalized_at hiện hành. Khi công bố giữ cùng tham chiếu ở current_finalization_id và published_finalization_id. Kiểm tra lần chốt thuộc bảng, chưa bị trả và chưa công bố. Giữ lịch sử và quyền theo phân công cuối.
- FK tới người thao tác dùng users, xác minh tài khoản và vai trò tại dịch vụ. Đối chiếu entity_type và entity_id cho nhật ký, operation và resource_id cho gửi lặp theo loại đối tượng trong giao dịch. Với khóa ghép nghiệp vụ, ghi đủ thành phần trong details để truy vết.
- Mã ngoại lệ theo thứ tự sáu dòng §14.4 lần lượt là `RESUBMISSION_OPPORTUNITY`, `ACADEMIC_ROSTER_CHANGE`, `SUPERVISOR_CAPACITY`, `PLAN_ADJUSTMENT`, `REGISTRATION_NOT_OPENED`, `LATE_ASSIGNMENT_SUBMISSION`. Ghi nguyên nhân và căn cứ chi tiết, giữ phân biệt cảnh báo với ngoại lệ cần giải quyết.

## 14. Thiết kế cơ sở dữ liệu

### 14.1. Cơ sở và quy ước

Design ver1 mô tả 21 bảng. DBML ver5 (`CoSoDuLieu/LuocDoVatLy.dbml`) có 24 bảng, bổ sung tài khoản, hồ sơ Sinh viên và chống gửi lặp. Thiết kế dưới đây dùng 24 bảng đó làm nền. Chín bảng nằm trong mục 14.4, gồm tám bảng kế thừa từ ver10 và business_exceptions để lưu căn cứ xử lý ngoại lệ. Danh mục 33 bảng là phương án thiết kế cho ver11. DBML và SQL triển khai được đối chiếu và đồng bộ ở đợt sau.

Các cột không nêu thay đổi kế thừa tên, kiểu, khóa và khả năng nhận rỗng từ DBML. Các cột ID tự sinh dùng bigint, FK cùng kiểu. Trong bảng thay đổi dưới đây, cột mới mặc định bắt buộc, ký hiệu **?** cho phép rỗng. Thời điểm dùng timestamptz, hiển thị giờ Việt Nam. Dùng created_at và updated_at theo quy ước mục 6.2. Các bảng chỉ thêm bản ghi lịch sử dùng created_at, các cột thời điểm nghiệp vụ và quyền ghi giới hạn. Điểm dùng numeric(4,2), kiểm tra độ chính xác đầu vào trước khi lưu. Trọng số lưu số thập phân chính xác, kiểm tra dương và tổng 100%. Các FK lịch sử dùng RESTRICT. Ký hiệu PK, FK và UQ lần lượt là khóa chính, khóa ngoại và duy nhất.

### 14.2. Quan hệ và lực lượng số

- Môn và học kỳ đều có quan hệ 1–N với lớp. Lớp liên kết N–N với Sinh viên và Giảng viên qua danh sách lớp, có nhiều bản ghi phụ trách qua thời gian và tối đa một bản đang hiệu lực.
- Lớp có nhiều nhóm, đề tài, mốc và tiêu chí. Nhóm có nhiều lượt thành viên và lời mời, đúng một hồ sơ. Đại diện thuộc lượt thành viên hiện hành. Mỗi Sinh viên ở tối đa một nhóm đang hoạt động trong lớp.
- Hồ sơ có nhiều lần gửi bất biến, nhiều lượt phân công, nhiều bài nộp. Một lần gửi có thể có nhiều quyết định lịch sử và chỉ một kết quả hiện hành. Một đề tài có tối đa một bản ghi phê duyệt thành công. Một bài nộp có thể có nhiều phản hồi.
- Hồ sơ có tối đa một bảng điểm. Bảng điểm có nhiều điểm cá nhân, có thể có nhiều lần chốt và mỗi lần chốt có nhiều điểm bất biến. Mỗi lần chốt có tối đa một lần trả lại hoặc được chọn để công bố, và mỗi bảng chỉ được công bố một lần.
- Hạn gửi lại riêng liên kết hồ sơ. Lịch kéo dài nộp liên kết mốc và tùy phạm vi có thêm hồ sơ nhóm. Dữ liệu lịch áp dụng cho mỗi lần nộp và lúc bắt đầu chấm được lưu để đối chiếu.

### 14.3. Các bảng kế thừa và thay đổi

| Bảng | Khóa và thay đổi so với DBML |
| --- | --- |
| users | PK id. Giữ email, tên và loại tài khoản. Giá trị ADMIN hiện có chỉ ánh xạ với tác nhân Phòng Giáo vụ. Kiểm tra loại người dùng trong giao dịch cấp tài khoản và phân vai. |
| accounts | PK/FK user_id. Giữ username duy nhất, dữ liệu BCrypt, trạng thái khóa và cờ đổi mật khẩu tạm. Kiểm tra tài khoản hiện hành và phiên ở tầng xác thực. |
| student_profiles | PK/FK user_id, UQ student_code, chỉ dùng với loại Sinh viên. |
| semesters | PK id, UQ code, khoảng ngày hợp lệ. |
| courses | PK id, UQ code, giữ danh mục được tham chiếu. |
| course_classes | PK id, FK môn/học kỳ. Thay CHECK cố định 3–3 bằng 0 < min_members ≤ max_members, mặc định 2 và 3. Thêm status varchar(20) mặc định PREPARING, miền PREPARING/ACTIVE/CLOSED, resend_duration interval mặc định 48 giờ, active_at?, registration_actual_open_at?, closed_at? dạng timestamptz. registration_opens_at và registration_due_at là mở và hạn lần đầu. Thêm resubmission_due_at? và review_due_at? dạng timestamptz. Cho phép lịch chưa đủ ở Chuẩn bị bằng cách cho phép rỗng cả bốn mốc, kiểm tra thứ tự trên các mốc đã thiết lập và yêu cầu đủ khi chuyển trạng thái. Lưu kế hoạch thời gian gồm plan_starts_at?, plan_ends_at? dạng timestamptz. Giữ rubric_locked_at và dùng mốc mở thực tế làm dấu khóa sĩ số. Ghi các chuyển mốc, thay đổi kế hoạch và phạm vi ảnh hưởng theo audit_logs. Không điền registration_actual_open_at từ lịch dự kiến. Bắt buộc có giá trị khi kết thúc lớp hoặc ghi nhận chưa tham gia. |
| class_students | PK (class_id, student_id). Thêm in_scope boolean mặc định true để lưu liên kết lịch sử khi thay đổi danh sách. Thêm non_participation_at? timestamptz, non_participation_by? FK users, non_participation_reason? varchar(2000). Ba giá trị xác nhận cùng có hoặc cùng rỗng. Không đối chiếu trùng giữa hồ sơ kết thúc và ghi nhận chưa tham gia. Khi đặt in_scope = false, kết thúc lượt nhóm nháp, xử lý đại diện và lời mời cùng giao dịch theo mục 3.6. |
| class_lecturers | PK (class_id, lecturer_id). Dùng is_active boolean mặc định true cho danh sách hiện hành, giữ liên kết lịch sử. max_supervised_groups cố định 10, thay is_coordinator bằng quan hệ coordinator_assignments. Việc tính còn định mức dựa vào hồ sơ và phân công hiệu lực. |
| student_groups | PK id, FK class_id và leader_id. Thêm dissolved_at? timestamptz. Giữ membership_locked_at. Khi giải tán, ghi thời điểm và lịch sử, kết thúc lượt thành viên và làm hết hiệu lực lời mời chờ. |
| group_members | PK id bigint, thay PK (group_id, student_id) để lưu các lượt tham gia. Thêm ended_at? timestamptz và kiểm tra thứ tự thời điểm. Giữ hai FK ghép tới nhóm và danh sách Sinh viên lớp. Đổi quan hệ từ class_students tới group_members thành một–nhiều để giữ được các lượt tham gia. UQ có điều kiện (class_id, student_id) khi ended_at rỗng. Đại diện luôn thuộc một lượt hiện hành của nhóm đang hoạt động, kiểm tra trong giao dịch chuyển đại diện hoặc giải tán. Kiểm tra in_scope khi xác lập thành viên hoặc chọn đại diện nháp. |
| group_invitations | PK id, FK nhóm và người dùng tương ứng. Thêm EXPIRED vào miền trạng thái. UQ có điều kiện theo cặp nhóm–người được mời khi PENDING. Ghi thời điểm và căn cứ hết hiệu lực trong lịch sử. |
| topics | PK id, FK lớp và nhóm đề xuất. Giữ hạn mức cố định 1. Kiểm tra cùng lớp, nhóm sở hữu đối với đề xuất riêng và khóa sửa sau duyệt. |
| projects | PK id, UQ group_id. Giữ dữ liệu nháp, version. Thêm NOT_COMPLETED. Thay CHECK bắt buộc topic_id trên mọi trạng thái khác DRAFT bằng kiểm tra trên các trạng thái đã gửi hoặc duyệt đến Hoàn thành. Hồ sơ Không hoàn thành từ Nháp có thể chưa có đề tài. Các nguồn khác bảo toàn đề tài và lần gửi đã có trong giao dịch kết thúc. |
| registrations | PK id, UQ (project_id, revision_no), FK hồ sơ, đề tài, người gửi. Bản sao bất biến của mỗi lần gửi. Đảm bảo đúng trường theo mục 3.2, đúng lớp và đúng người đại diện tại thời điểm gửi. |
| review_decisions | PK id, FK registration_id, bỏ UQ registration_id để lưu quyết định tiếp theo. Bổ sung previous_decision_id? tự tham chiếu, notified_at? timestamptz, resubmit_due_at? timestamptz, required_resend_duration? interval. Quyết định yêu cầu sửa hoặc từ chối có phản hồi, thông báo và hạn đủ hiệu lực. Kiểm tra quan hệ giữa các quyết định cùng lần gửi và chỉ áp dụng kết quả mới nhất tương thích với trạng thái hồ sơ. |
| supervisor_assignments | PK id, FK hồ sơ, Giảng viên và người phân công. Giữ UQ có điều kiện trên project_id với ended_at rỗng, kiểm tra thời điểm và cùng lớp. Ghi lý do, tài khoản và thời điểm kết thúc hoặc thay trong lịch sử. |
| milestones | PK id, FK lớp. Thay allow_late bằng closes_at timestamptz, kiểm tra opens_at ≤ due_at ≤ closes_at. Giữ chỉ mục có điều kiện bảo đảm tối đa một FINAL mỗi lớp. Kiểm tra đủ mốc tiến độ và một mốc cuối kỳ tại các bước mục 3.4. |
| submissions | PK id, UQ (project_id, milestone_id, version_no) và (project_id, id). Thêm effective_opens_at, effective_due_at, effective_closes_at dạng timestamptz để giữ lịch đã áp dụng và phân loại tại lúc nộp. Giữ người nộp, siêu dữ liệu tệp và kho, kiểm tra cùng lớp, đúng mốc và quyền. |
| feedbacks | PK id, FK phiên bản và Giảng viên. Nội dung tối đa 2.000 ký tự. Kiểm tra quyền theo phân công hiệu lực và mốc khi ghi. |
| rubric_criteria | PK id, UQ (class_id, code). Giữ ba mã PROGRESS, PRODUCT, REPORT. Dùng numeric cho weight_percent để lưu số thập phân chính xác. Kiểm tra cả tập tiêu chí và tổng trước khi mở đăng ký, từ chối sửa trọng số đã khóa. |
| grade_sheets | PK id, UQ project_id, FK ghép (project_id, final_submission_id). Giữ trạng thái và version; bổ sung final_effective_closes_at timestamptz, grading_started_at timestamptz, current_finalization_id? và published_finalization_id? FK grade_finalizations cùng bảng điểm. Mốc finalized_at hiện hành cập nhật cùng trạng thái. Giữ published_at và published_by. grading_assignment_id FK supervisor_assignments biểu diễn phân công chịu trách nhiệm hiện tại/lần cuối, kiểm tra cùng hồ sơ. Bỏ grader_id trong thiết kế đích. Nhật ký bắt đầu chấm lưu người khởi tạo, mục 16.9. Thêm review_required boolean mặc định false, bật khi thay đặc biệt và đặt lại false khi chốt thành công. Một lần trả bảng điểm trước công bố giữ phân công và căn cứ chấm hiện hành. Mỗi lần thay tiếp theo cần rà soát dưới định danh phân công mới. |
| grade_items | PK (grade_sheet_id, student_id, criterion_id). Thêm entered_by FK users, reviewed_assignment_id? FK supervisor_assignments. Khi GVHD mới xác nhận hoặc điều chỉnh từng cặp, ghi reviewed_assignment_id theo phân công đang hiệu lực. Xác nhận giữ nguyên điểm thì giữ entered_by. Nhập mới hoặc điều chỉnh giá trị thì cập nhật entered_by. Chốt kiểm tra dấu rà soát của đủ từng cặp đúng với phân công hiện hành khi review_required. |
| audit_logs | PK id, FK actor_id. Lưu hành động, trạng thái trước/sau, thời điểm và lý do; thêm details? jsonb chứa giá trị nghiệp vụ trước/sau và tham chiếu liên quan cần đối chiếu. Sự kiện mở đăng ký tự động dùng ngữ cảnh hệ thống có định danh, với actor_id rỗng chỉ cho sự kiện hệ thống đã xác định. |
| request_deduplications | PK id, UQ (actor_id, operation, idempotency_key). Lưu dấu vết yêu cầu và kết quả tham chiếu, kiểm tra cùng khóa có cùng nội dung. Ghi cùng giao dịch nghiệp vụ đã thành công. |

### 14.4. Các bảng bổ sung

| Bảng | Cột, khóa và ràng buộc |
| --- | --- |
| coordinator_assignments | id PK, (class_id, lecturer_id) FK class_lecturers, assigned_by FK users, started_at timestamptz, ended_at? timestamptz. UQ class_id khi ended_at rỗng. Lưu người thao tác, lịch sử, kiểm tra người thuộc danh sách hiện hành lúc phân công. |
| registration_extensions | id PK, project_id FK, decision_id? FK review_decisions dùng khi đã có quyết định gắn hạn, due_before? timestamptz, due_after timestamptz, changed_by FK users, changed_at timestamptz, reason varchar(2000). Hạn riêng gắn đúng hồ sơ, có căn cứ thuộc đợt hiện hành và phạm vi kế hoạch. Khi có quyết định mới, đối chiếu hạn đang áp dụng của quyết định đó với gia hạn liên quan. |
| topic_approvals | topic_id PK/FK, project_id UQ/FK, decision_id UQ/FK review_decisions. Ghi khi duyệt thành công, kiểm tra cùng lớp và lần gửi, duy trì khóa đề tài và lịch sử khi kết thúc hồ sơ. |
| milestone_extensions | id PK, milestone_id FK, project_id? FK, kind varchar(20), due_before, due_after, closes_before, closes_after dạng timestamptz, changed_by FK users, changed_at timestamptz, reason varchar(2000). project_id rỗng biểu diễn phạm vi lớp. kind phân biệt ON_TIME và LATE_WINDOW. Kiểm tra phạm vi cùng lớp, kéo dài đúng loại, lịch hiệu lực của nhóm và kế hoạch. Lưu nhật ký tác động của gia hạn chung lên lịch nhóm. Liên kết căn cứ trong nhật ký với ngoại lệ thời gian của nhóm nếu có. |
| grade_finalizations | id PK, grade_sheet_id FK, sequence_no integer, finalized_by FK users, assignment_id FK supervisor_assignments, finalized_at timestamptz. UQ (grade_sheet_id, sequence_no), UQ (grade_sheet_id, id) cho FK ghép. Bản chốt bất biến liên kết bảng điểm, giữ phiên bản bài đã khóa qua bảng điểm. |
| grade_finalization_items | PK (finalization_id, student_id, criterion_id). Các cột khóa FK tới lần chốt, hồ sơ Sinh viên và tiêu chí. score numeric(4,2), weight_percent numeric, entered_by FK users. Dùng dữ liệu bất biến để tính lại tổng cá nhân ở mỗi lần chốt và công bố. |
| grade_returns | finalization_id PK/FK, returned_by FK users, returned_at timestamptz, reason varchar(2000). Trong cùng giao dịch ghi trả lại và nhật ký chuyển trạng thái, xóa tham chiếu chốt hiện hành, giữ bản chốt bất biến và mọi điểm nháp đã có. |
| project_closures | project_id PK/FK, from_status varchar(30), confirmed_by FK users, confirmed_at timestamptz, reason varchar(2000), evaluated_registration_id? FK registrations, prior_requirement_id? FK review_decisions, notified_at? timestamptz, applied_resubmit_due_at? timestamptz. Các trường căn cứ bắt buộc khi xét cuối đợt và cùng hồ sơ. Dùng cho Không hoàn thành. Lịch sử Hoàn thành lấy từ lần chốt đã được công bố và audit_logs. |
| business_exceptions | id bigint PK, class_id FK, project_id? FK, student_id? FK danh sách Sinh viên của lớp, exception_type varchar(40), reason text, recorded_by? FK users, recorded_at timestamptz, resolved_by? FK users, resolved_at? timestamptz, resolution_note? text, created_at timestamptz, updated_at timestamptz. Hồ sơ và Sinh viên thuộc đúng lớp. Dùng resolved_at để phân biệt còn tồn tại và đã giải quyết. Khi giải quyết phải có căn cứ ghi ở resolution_note và nhật ký liên quan đến chính ngoại lệ. Kiểm tra resolved_at ≥ recorded_at khi có. Người ghi hoặc xử lý lấy từ thao tác có quyền tương ứng hoặc để rỗng khi do hệ thống ghi nhận từ sự kiện hợp lệ. |

<a id="exceptions"></a>

**Phạm vi của ngoại lệ.** Nếu có hồ sơ hoặc Sinh viên chịu tác động cụ thể, ghi ngoại lệ theo đối tượng đó. Nếu có cả hai khóa, kiểm tra Sinh viên liên quan đến hồ sơ. Hai khóa cùng rỗng dùng cho trường hợp tác động cấp lớp. Khi kiểm tra hồ sơ hoặc xác nhận chưa tham gia, lấy ngoại lệ đúng hồ sơ, Sinh viên hoặc ngoại lệ cấp lớp thực sự áp dụng cho trường hợp đó. Khi kết thúc lớp, đối chiếu toàn lớp theo mục 3.15, kể cả khi hàng chờ xét duyệt đã rỗng.

| Loại dữ liệu ngoại lệ | Ghi nhận theo căn cứ hiện hành | Căn cứ giải quyết được lưu |
| --- | --- | --- |
| Nộp lại hồ sơ | Thiếu cơ hội gửi lại theo mục 3.7–3.8, gồm xét duyệt muộn, yêu cầu mới chưa thông báo, mất đề tài cuối đợt hoặc thiếu thời lượng do tổ chức | Quyết định và phản hồi đã được cung cấp với hạn hợp lệ, quyết định duyệt hợp lệ nếu hồ sơ đạt, hoặc kết quả xử lý hợp lệ theo mục 3.7–3.8. Ghi căn cứ và hạn áp dụng nếu có. |
| Quyết định học vụ ảnh hưởng danh sách | Quyết định học vụ bắt buộc gây bất khả thi theo mục 3.5 hoặc buộc xử lý đại diện nhóm nháp theo mục 3.6 | Kết quả xử lý theo thẩm quyền hiện hành được ghi nhận, giữ căn cứ và lịch sử thành viên đã khóa. |
| Điều phối hướng dẫn | Thiếu nguồn lực thực tế theo mục 3.9, gồm hồ sơ đã duyệt phải chờ hoặc GVHD không thể tiếp tục mà chưa có người thay phù hợp | Phân công hoặc thay người hợp lệ, hoặc kết quả xử lý hợp lệ theo mục 3.9 và 3.13. |
| Điều chỉnh kế hoạch | Ngoại lệ theo mục 3.7 hoặc 3.10 mà phương án cần vượt thẩm quyền điều chỉnh của Giảng viên phụ trách lớp | Quyết định của Phòng Giáo vụ theo đúng phạm vi, ghi lớp hoặc hồ sơ chịu tác động và các mốc trước/sau. Ngoại lệ về thiếu cơ hội gửi lại tiếp tục tồn tại nếu việc bố trí lại cơ hội chưa hoàn tất. |
| Chưa mở đăng ký | Hệ thống chặn mở theo mục 3.4, ghi cấp lớp với cả hai khóa tùy chọn rỗng | Chỉ khi mở thực tế thành công. Lưu mốc mở và đối chiếu lịch đã áp dụng, kể cả sau nhiều lần đổi lịch. |
| Thời gian nộp do phân công muộn | Theo hồ sơ khi chưa xác minh được cơ hội nộp hoặc lịch không đủ theo mục 3.10 | Giảng viên phụ trách ghi căn cứ xác minh lịch còn phù hợp hoặc lịch đã điều chỉnh có hiệu lực bảo đảm cơ hội nộp đúng hạn. Phân công thành công, điều chỉnh kế hoạch chung hoặc chỉ cho nộp trễ chưa đủ để giải quyết. |

Đối với nộp lại hồ sơ, kiểu dữ liệu phân biệt được nguyên nhân khi cần đối chiếu. Nguy cơ lẻ nhóm, nguy cơ thiếu định mức hoặc thiếu đề tài có sẵn vẫn là cảnh báo khi chưa phát sinh trường hợp phải giải quyết theo Rule. Áp dụng quyền hiện hành của thao tác mở đăng ký, cập nhật danh sách, xét duyệt, điều phối, xác minh lịch nộp hoặc điều chỉnh kế hoạch. Việc ghi kết quả ngoại lệ là một phần của thao tác nghiệp vụ đó.

Dùng khóa duy nhất có điều kiện cho bản ghi chưa giải quyết theo lớp, hồ sơ, Sinh viên và loại ngoại lệ. Phải xử lý giá trị rỗng theo từng phạm vi để hai bản ghi thiếu cùng khóa tùy chọn vẫn được đánh giá là trùng. Khi ghi lặp, đối chiếu và dùng bản ghi đang tồn tại. Nếu cùng phạm vi và loại có nhiều căn cứ đồng thời, lưu chúng trong nhật ký và chỉ ghi đã giải quyết khi đã xử lý đủ căn cứ. Ngoại lệ tái phát sau khi giải quyết có bản ghi mới. Ghi nhật ký và cập nhật ngoại lệ cùng giao dịch với kết quả xử lý. Khóa lớp chịu tác động trong thao tác phát sinh hoặc giải quyết ngoại lệ và trong thao tác xác nhận ở mục 16.11 để phép kiểm tra ngoại lệ còn tồn tại và cập nhật trạng thái đọc cùng dữ liệu nhất quán.

### 14.5. Ràng buộc, giao dịch và chuẩn hóa

- **Tại CSDL.** Dùng PK, FK, CHECK theo miền và khóa duy nhất. UQ có điều kiện dành cho phụ trách, GVHD còn hiệu lực, lượt thành viên hiện hành, lời mời đang chờ và mốc cuối kỳ. Dùng FK ghép cho các quan hệ cần giữ cùng hồ sơ hoặc lớp, ví dụ bảng điểm và phiên bản cuối kỳ. Với liên kết gián tiếp, dịch vụ kiểm tra cùng lớp trong giao dịch. Giữ bằng chứng lịch sử bằng quan hệ và bản sao bất biến.
- **Tại dịch vụ.** Kiểm tra đúng người và phân công, điều kiện trạng thái, số mốc và thứ tự lịch có hiệu lực, định mức, điều kiện chia nhóm, ngưỡng điểm và đủ ma trận Sinh viên–tiêu chí. Ràng buộc tổng trọng số và điều kiện đúng ba tiêu chí kiểm tra trên toàn tập. Quyền tra cứu lịch sử dựa trên phân công kết thúc cùng hồ sơ, đối chiếu tài khoản và trạng thái lớp.
- **Trong giao dịch.** Đọc lại quyền, hạn có hiệu lực, trạng thái, phiên bản/lần chốt và các tập liên quan trước khi ghi. Dùng khóa theo cùng thứ tự ở các thao tác giao nhau và ràng buộc làm chốt bảo vệ. Phạm vi khóa theo mục 16, đặc biệt khi đối chiếu danh sách lớp, hạn mức, nộp–gia hạn–chấm, trả–công bố và kết thúc lớp.
- **Chuẩn hóa.** Thực thể và bảng nối tách theo phụ thuộc dữ liệu. Các bản sao lần gửi, trọng số/điểm đã chốt và lịch tại lúc nộp được lưu để diễn giải một sự kiện lịch sử. Rà lại các chỉ mục truy vấn theo lớp, trạng thái, hồ sơ, phiên bản và nhật ký khi triển khai. Tránh chỉ mục trùng PK/UQ.
- **Chuyển đổi từ nguồn cũ.** Khi có dữ liệu thật, lập ánh xạ và rà các bản ghi thiếu thời điểm đóng, hạn gửi lại, cấu hình đã khóa hoặc lịch sử điểm. Xác định dữ liệu có thể suy ra từ chứng cứ và yêu cầu xác nhận phần còn thiếu trước khi chuyển đổi. Phương án nạp dữ liệu demo có thể tạo dữ liệu mới theo đúng Rule và công bố rõ đó là dữ liệu mẫu.

## Căn cứ đối chiếu lược đồ

- **Mức chi tiết của thiết kế CSDL.** ERD khái niệm thể hiện đầy đủ thực thể thuộc phạm vi mô hình, định danh, thuộc tính nghiệp vụ chính, quan hệ và lực lượng số. Có thể lược thuộc tính kỹ thuật phụ nếu vẫn bảo toàn ý nghĩa nghiệp vụ và quan hệ dữ liệu. Lược đồ vật lý và phần đặc tả cấu trúc bảng bao quát toàn bộ bảng và cột của lược đồ đã xác nhận, kể cả bảng kỹ thuật như `request_deduplications`. Áp dụng mục 6.2 khi trình bày ràng buộc và cột dùng chung.

- **Bảng trình bày và bảng quan hệ.** Tổ chức bảng trong báo cáo theo nội dung và mục đích đối chiếu. Áp dụng chuẩn hóa đến 3NF cho thiết kế dữ liệu quan hệ và bảo đảm toàn vẹn dữ liệu theo quan hệ giữa các bảng.
- **Đối chiếu lược đồ.** DBML đối chiếu với báo cáo ver5 có 24 bảng. Số lượng áp dụng cho phiên bản tiếp theo căn cứ vào lược đồ được xác nhận. Lược đồ vật lý thể hiện toàn bộ bảng, cột, kiểu dữ liệu, khóa và quan hệ. Phần đặc tả bảng ghi đầy đủ kiểu dữ liệu, ý nghĩa, khóa và ràng buộc, kể cả khả năng nhận giá trị rỗng, giá trị mặc định và điều kiện kiểm tra khi áp dụng. Đọc nguồn DBML và SQL khi bản xuất hình lược bỏ chi tiết.
- **Vị trí áp dụng ràng buộc.** Nêu rõ ràng buộc được thực thi ở CSDL, ràng buộc do tầng xử lý nghiệp vụ kiểm tra và các thao tác cần kiểm soát trong giao dịch. Đối chiếu với nguồn trước khi khẳng định lược đồ đã thực thi một ràng buộc.
- **Ràng buộc cần truy vết.** Kiểm tra tối đa một Giảng viên phụ trách tại một thời điểm mỗi lớp, một phân công hướng dẫn còn hiệu lực mỗi đồ án, một hồ sơ mỗi nhóm, tối đa một bảng điểm mỗi hồ sơ và tối đa một điểm mỗi tổ hợp bảng điểm, Sinh viên, tiêu chí. Đối chiếu trạng thái lớp, danh sách Sinh viên, nhóm đang hoạt động và lời mời, lịch đăng ký và gia hạn, đề tài đã duyệt, định mức và lịch sử phân công, mốc nộp, lịch áp dụng khi nhận từng phiên bản, trọng số đã khóa, lịch sử bảng điểm, kết quả công bố và quyền tra cứu. Kiểm tra dữ liệu để tính cảnh báo lẻ nhóm và đối chiếu lần gửi, yêu cầu đã thông báo, hạn có hiệu lực và lý do khi xét duyệt cuối đợt. Đối chiếu quyền theo phạm vi gia hạn, xác nhận Sinh viên chưa tham gia hoặc kết thúc lớp. Vị trí lưu và số bảng được quyết định ở giai đoạn thiết kế.
- **Cột dùng chung.** Có thể mô tả tập trung các cột kỹ thuật dùng chung khi ghi rõ tên, kiểu dữ liệu, ý nghĩa, ràng buộc, phạm vi áp dụng và ngoại lệ. Trong DBML đối chiếu với báo cáo ver5, cả 24 bảng có `created_at` và 23 bảng có `updated_at`. Bảng `request_deduplications` chỉ có `created_at` trong hai cột dấu thời gian này.
