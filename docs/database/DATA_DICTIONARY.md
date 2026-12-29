# Từ điển dữ liệu · 33 bảng

**Bước 3 · 1.0** · [Thiết kế](DATABASE.md) · [DBML](schema.dbml) · [Thứ tự migration](MIGRATION_GUIDE.md)

Căn cứ RULE_ver12 §3, §14, §16 và DBML ver5. Cột bắt buộc gồm mọi PK. Dấu — ở cột mặc định yêu cầu bên ghi cung cấp giá trị khi cột bắt buộc. Thời điểm dùng giờ máy chủ, hiển thị giờ Việt Nam. Mã trạng thái theo [mô hình nghiệp vụ](../business/05-STATE_MACHINES.md). FK ghép được liệt kê nguyên bộ theo thứ tự tham chiếu. Tất cả FK dùng ON DELETE RESTRICT.


## academic

### users

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `email` | varchar(100) | Không | — | Email cá nhân · UQ |
| `full_name` | varchar(100) | Không | — | Họ và tên |
| `user_type` | varchar(20) | Không | — | Loại tài khoản, ADMIN ánh xạ Phòng Giáo vụ |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

- CHECK `user_type IN ('ADMIN','LECTURER','STUDENT')`

### accounts

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `user_id` | bigint | Không | — | Người dùng tương ứng · PK |
| `username` | varchar(50) | Không | — | Tên đăng nhập · UQ |
| `password_hash` | varchar(255) | Không | — | Giá trị băm BCrypt |
| `must_change_password` | boolean | Không | true | Buộc đổi mật khẩu tạm |
| `credentials_version` | integer | Không | 1 | Phiên bản thông tin xác thực |
| `enabled` | boolean | Không | true | Tài khoản còn được phép đăng nhập |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

FK · `user_id → users.id`

### student_profiles

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `user_id` | bigint | Không | — | Người dùng tương ứng · PK |
| `student_code` | varchar(30) | Không | — | Mã Sinh viên · UQ |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

FK · `user_id → users.id`

### semesters

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `code` | varchar(30) | Không | — | Mã đối tượng · UQ |
| `name` | varchar(100) | Không | — | Tên hiển thị |
| `starts_on` | date | Không | — | Ngày bắt đầu |
| `ends_on` | date | Không | — | Ngày kết thúc |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

- CHECK `starts_on < ends_on`

### courses

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `code` | varchar(30) | Không | — | Mã đối tượng · UQ |
| `name` | varchar(150) | Không | — | Tên hiển thị |
| `active` | boolean | Không | true | Còn sử dụng |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |



### course_classes

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `course_id` | bigint | Không | — | Môn học |
| `semester_id` | bigint | Không | — | Học kỳ |
| `code` | varchar(50) | Không | — | Mã đối tượng · UQ |
| `min_members` | integer | Không | 2 | Sĩ số nhóm tối thiểu |
| `max_members` | integer | Không | 3 | Sĩ số nhóm tối đa |
| `registration_opens_at` | timestamptz | Có | — | Giờ mở dự kiến |
| `registration_due_at` | timestamptz | Có | — | Hạn lần đầu |
| `rubric_locked_at` | timestamptz | Có | — | Mốc khóa trọng số |
| `status` | varchar(20) | Không | 'PREPARING' | Trạng thái hiện tại |
| `resend_duration` | interval | Không | interval '48 hours' | Thời lượng dành cho gửi lại |
| `active_at` | timestamptz | Có | — | Lúc lớp hoạt động |
| `registration_actual_open_at` | timestamptz | Có | — | Mở đăng ký thực tế thành công |
| `closed_at` | timestamptz | Có | — | Lúc kết thúc lớp |
| `resubmission_due_at` | timestamptz | Có | — | Hạn hoàn tất gửi lại chung |
| `review_due_at` | timestamptz | Có | — | Hạn xét duyệt |
| `plan_starts_at` | timestamptz | Có | — | Đầu kế hoạch lớp |
| `plan_ends_at` | timestamptz | Có | — | Cuối kế hoạch lớp |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

Chỉ mục `(semester_id, status)`

FK · `course_id → courses.id`, `semester_id → semesters.id`

- CHECK `status IN ('PREPARING','ACTIVE','CLOSED')`
- CHECK `min_members > 0 AND min_members <= max_members`
- CHECK `resend_duration > interval '0 seconds'`
- CHECK `plan_starts_at <= plan_ends_at`
- CHECK `status = 'PREPARING' OR (active_at IS NOT NULL AND registration_opens_at IS NOT NULL AND registration_due_at IS NOT NULL AND resubmission_due_at IS NOT NULL AND review_due_at IS NOT NULL)`
- CHECK `status <> 'CLOSED' OR (registration_actual_open_at IS NOT NULL AND closed_at IS NOT NULL)`
- CHECK `(registration_actual_open_at IS NULL) = (rubric_locked_at IS NULL)`
- CHECK `registration_opens_at < registration_due_at`
- CHECK `registration_opens_at < resubmission_due_at`
- CHECK `registration_opens_at < review_due_at`
- CHECK `registration_due_at <= resubmission_due_at`
- CHECK `registration_due_at <= review_due_at`
- CHECK `resubmission_due_at <= review_due_at`

### class_lecturers

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `class_id` | bigint | Không | — | Lớp học phần |
| `lecturer_id` | bigint | Không | — | Giảng viên liên quan |
| `max_supervised_groups` | integer | Không | 10 | Định mức trong lớp |
| `is_active` | boolean | Không | true | Còn trong danh sách hiện hành |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

PK `(class_id, lecturer_id)`

FK · `class_id → course_classes.id`, `lecturer_id → users.id`

- CHECK `max_supervised_groups = 10`

### coordinator_assignments

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `class_id` | bigint | Không | — | Lớp học phần |
| `lecturer_id` | bigint | Không | — | Giảng viên liên quan |
| `assigned_by` | bigint | Không | — | Người thực hiện phân công |
| `started_at` | timestamptz | Không | — | Hiệu lực từ |
| `ended_at` | timestamptz | Có | — | Lúc kết thúc lượt |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

V015 · `UNIQUE (class_id) WHERE ended_at IS NULL`

FK · `(class_id, lecturer_id) → class_lecturers.(class_id, lecturer_id)`, `assigned_by → users.id`

- CHECK `ended_at >= started_at`

### rubric_criteria

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `class_id` | bigint | Không | — | Lớp học phần |
| `code` | varchar(30) | Không | — | Mã đối tượng |
| `name` | varchar(100) | Không | — | Tên hiển thị |
| `weight_percent` | numeric | Không | — | Trọng số phần trăm |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

UQ `(class_id, code)`

FK · `class_id → course_classes.id`

- CHECK `code IN ('PROGRESS','PRODUCT','REPORT')`
- CHECK `weight_percent > 0 AND weight_percent <= 100`

### audit_logs

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `actor_id` | bigint | Có | — | Tài khoản thao tác |
| `action` | varchar(50) | Không | — | Hành động nghiệp vụ |
| `entity_type` | varchar(50) | Không | — | Loại đối tượng |
| `entity_id` | bigint | Không | — | Đối tượng được ghi lịch sử |
| `from_status` | varchar(30) | Có | — | Trạng thái nguồn |
| `to_status` | varchar(30) | Có | — | Trạng thái đích |
| `reason` | text | Có | — | Lý do nghiệp vụ |
| `occurred_at` | timestamptz | Không | — | Lúc sự kiện xảy ra |
| `details` | jsonb | Có | — | Giá trị trước, sau và tham chiếu |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

Chỉ mục `(entity_type, entity_id, occurred_at)`

FK · `actor_id → users.id`

## registration

### class_students

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `class_id` | bigint | Không | — | Lớp học phần |
| `student_id` | bigint | Không | — | Sinh viên liên quan |
| `in_scope` | boolean | Không | true | Còn thuộc diện thực hiện đồ án |
| `non_participation_at` | timestamptz | Có | — | Lúc xác nhận chưa tham gia |
| `non_participation_by` | bigint | Có | — | Người xác nhận chưa tham gia |
| `non_participation_reason` | varchar(2000) | Có | — | Căn cứ chưa tham gia |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

PK `(class_id, student_id)` · Chỉ mục `(student_id, in_scope)`

FK · `class_id → course_classes.id`, `student_id → student_profiles.user_id`, `non_participation_by → users.id`

- CHECK `num_nonnulls(non_participation_at,non_participation_by,non_participation_reason) IN (0,3)`

### student_groups

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `class_id` | bigint | Không | — | Lớp học phần |
| `name` | varchar(100) | Không | — | Tên hiển thị |
| `leader_id` | bigint | Không | — | Trưởng nhóm |
| `membership_locked_at` | timestamptz | Có | — | Lúc khóa thành viên |
| `dissolved_at` | timestamptz | Có | — | Lúc giải tán |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

UQ `(class_id, name)` · UQ `(id, class_id)` · Chỉ mục `(class_id, dissolved_at)`

FK · `class_id → course_classes.id`, `leader_id → student_profiles.user_id`

### group_members

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `group_id` | bigint | Không | — | Nhóm Sinh viên |
| `student_id` | bigint | Không | — | Sinh viên liên quan |
| `class_id` | bigint | Không | — | Lớp học phần |
| `joined_at` | timestamptz | Không | — | Lúc bắt đầu lượt tham gia |
| `ended_at` | timestamptz | Có | — | Lúc kết thúc lượt |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

V015 · `UNIQUE (class_id, student_id) WHERE ended_at IS NULL`

FK · `(group_id, class_id) → student_groups.(id, class_id)`, `(class_id, student_id) → class_students.(class_id, student_id)`

- CHECK `ended_at >= joined_at`

### group_invitations

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `group_id` | bigint | Không | — | Nhóm Sinh viên |
| `invited_student_id` | bigint | Không | — | Người nhận lời mời |
| `invited_by` | bigint | Không | — | Người mời |
| `status` | varchar(20) | Không | — | Trạng thái hiện tại |
| `responded_at` | timestamptz | Có | — | Thời điểm phản hồi |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

Chỉ mục `(invited_student_id, status)` · V015 · `UNIQUE (group_id, invited_student_id) WHERE status = 'PENDING'`

FK · `group_id → student_groups.id`, `invited_student_id → student_profiles.user_id`, `invited_by → student_profiles.user_id`

- CHECK `status IN ('PENDING','ACCEPTED','DECLINED','CANCELLED','EXPIRED')`

### topics

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `class_id` | bigint | Không | — | Lớp học phần |
| `title` | varchar(200) | Không | — | Tên đề tài |
| `description` | text | Không | — | Mô tả |
| `max_groups` | integer | Không | 1 | Hạn mức nhóm được duyệt |
| `source` | varchar(20) | Không | — | Nguồn đề tài |
| `owner_group_id` | bigint | Có | — | Nhóm sở hữu đề xuất riêng |
| `active` | boolean | Không | true | Còn sử dụng |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

Chỉ mục `(class_id, active)`

FK · `class_id → course_classes.id`, `owner_group_id → student_groups.id`

- CHECK `max_groups = 1`
- CHECK `source IN ('CATALOG','PROPOSED')`
- CHECK `source <> 'PROPOSED' OR owner_group_id IS NOT NULL`
- CHECK `char_length(description) <= 5000`

### projects

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `group_id` | bigint | Không | — | Nhóm Sinh viên · UQ |
| `topic_id` | bigint | Có | — | Đề tài |
| `status` | varchar(30) | Không | 'DRAFT' | Trạng thái hiện tại |
| `version` | integer | Không | 0 | Phiên bản kiểm soát ghi |
| `draft_title` | varchar(200) | Có | — | Tên đề tài nháp |
| `draft_description` | text | Có | — | Mô tả nháp |
| `draft_objectives` | text | Có | — | Mục tiêu nháp |
| `draft_scope` | text | Có | — | Phạm vi nháp |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

Chỉ mục `status`

FK · `group_id → student_groups.id`, `topic_id → topics.id`

- CHECK `status IN ('DRAFT','SUBMITTED','REVISION_REQUIRED','REJECTED','APPROVED','IN_PROGRESS','FINAL_SUBMITTED','GRADING','GRADED','COMPLETED','NOT_COMPLETED')`
- CHECK `status IN ('DRAFT','NOT_COMPLETED') OR topic_id IS NOT NULL`
- CHECK `version >= 0`
- CHECK `char_length(draft_description) <= 5000`
- CHECK `char_length(draft_objectives) <= 5000`
- CHECK `char_length(draft_scope) <= 5000`

### registrations

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `project_id` | bigint | Không | — | Hồ sơ đồ án |
| `revision_no` | integer | Không | — | Số thứ tự lần gửi |
| `topic_id` | bigint | Không | — | Đề tài |
| `title_snapshot` | varchar(200) | Không | — | Tên khi gửi |
| `description_snapshot` | text | Không | — | Mô tả khi gửi |
| `objectives_snapshot` | text | Không | — | Mục tiêu khi gửi |
| `scope_snapshot` | text | Không | — | Phạm vi khi gửi |
| `submitted_by` | bigint | Không | — | Người gửi |
| `submitted_at` | timestamptz | Không | — | Thời điểm gửi |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

UQ `(project_id, revision_no)`

FK · `project_id → projects.id`, `topic_id → topics.id`, `submitted_by → student_profiles.user_id`

- CHECK `revision_no > 0`
- CHECK `char_length(description_snapshot) <= 5000`
- CHECK `char_length(objectives_snapshot) <= 5000`
- CHECK `char_length(scope_snapshot) <= 5000`

### review_decisions

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `registration_id` | bigint | Không | — | Lần đăng ký |
| `reviewer_id` | bigint | Không | — | Người xét duyệt |
| `decision` | varchar(30) | Không | — | Kết quả xét duyệt |
| `reason` | text | Có | — | Lý do nghiệp vụ |
| `decided_at` | timestamptz | Không | — | Lúc quyết định |
| `previous_decision_id` | bigint | Có | — | Quyết định trước trên cùng lần gửi |
| `notified_at` | timestamptz | Có | — | Lúc phản hồi đã khả dụng cho nhóm |
| `resubmit_due_at` | timestamptz | Có | — | Hạn gửi lại đi kèm quyết định |
| `required_resend_duration` | interval | Có | — | Thời lượng phải bảo đảm khi thông báo |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

UQ `(registration_id, id)` · Chỉ mục `(registration_id, decided_at, id)`

FK · `registration_id → registrations.id`, `reviewer_id → users.id`, `(registration_id, previous_decision_id) → review_decisions.(registration_id, id)`

- CHECK `decision IN ('APPROVED','REVISION_REQUIRED','REJECTED')`
- CHECK `previous_decision_id <> id`
- CHECK `char_length(reason) <= 2000`
- CHECK `decision = 'APPROVED' OR (nullif(btrim(reason),'') IS NOT NULL AND notified_at IS NOT NULL AND resubmit_due_at IS NOT NULL AND required_resend_duration IS NOT NULL AND required_resend_duration > interval '0 seconds' AND notified_at >= decided_at AND resubmit_due_at >= notified_at + required_resend_duration)`

### registration_extensions

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `project_id` | bigint | Không | — | Hồ sơ đồ án |
| `decision_id` | bigint | Có | — | Quyết định liên quan |
| `due_before` | timestamptz | Có | — | Hạn trước điều chỉnh |
| `due_after` | timestamptz | Không | — | Hạn sau điều chỉnh |
| `changed_by` | bigint | Không | — | Người điều chỉnh |
| `changed_at` | timestamptz | Không | — | Lúc điều chỉnh |
| `reason` | varchar(2000) | Không | — | Lý do nghiệp vụ |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

FK · `project_id → projects.id`, `decision_id → review_decisions.id`, `changed_by → users.id`

- CHECK `due_after > due_before`

### topic_approvals

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `topic_id` | bigint | Không | — | Đề tài · PK |
| `project_id` | bigint | Không | — | Hồ sơ đồ án |
| `decision_id` | bigint | Không | — | Quyết định liên quan |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

UQ `project_id` · UQ `decision_id`

FK · `topic_id → topics.id`, `project_id → projects.id`, `decision_id → review_decisions.id`

### supervisor_assignments

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `project_id` | bigint | Không | — | Hồ sơ đồ án |
| `lecturer_id` | bigint | Không | — | Giảng viên liên quan |
| `assigned_by` | bigint | Không | — | Người thực hiện phân công |
| `started_at` | timestamptz | Không | — | Hiệu lực từ |
| `ended_at` | timestamptz | Có | — | Lúc kết thúc lượt |
| `reason` | text | Có | — | Lý do nghiệp vụ |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

UQ `(project_id, id)` · Chỉ mục `(lecturer_id, ended_at)` · V015 · `UNIQUE (project_id) WHERE ended_at IS NULL`

FK · `project_id → projects.id`, `lecturer_id → users.id`, `assigned_by → users.id`

- CHECK `ended_at >= started_at`
- CHECK `char_length(reason) <= 2000`

### project_closures

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `project_id` | bigint | Không | — | Hồ sơ đồ án · PK |
| `from_status` | varchar(30) | Không | — | Trạng thái nguồn |
| `confirmed_by` | bigint | Không | — | Người xác nhận kết thúc |
| `confirmed_at` | timestamptz | Không | — | Lúc xác nhận |
| `reason` | varchar(2000) | Không | — | Lý do nghiệp vụ |
| `evaluated_registration_id` | bigint | Có | — | Lần gửi đang xét |
| `prior_requirement_id` | bigint | Có | — | Yêu cầu đã thông báo trước đó |
| `notified_at` | timestamptz | Có | — | Lúc phản hồi đã khả dụng cho nhóm |
| `applied_resubmit_due_at` | timestamptz | Có | — | Hạn hiệu lực khi xét |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

FK · `project_id → projects.id`, `confirmed_by → users.id`, `evaluated_registration_id → registrations.id`, `prior_requirement_id → review_decisions.id`

- CHECK `from_status IN ('DRAFT','SUBMITTED','REVISION_REQUIRED','REJECTED','APPROVED','IN_PROGRESS')`
- CHECK `btrim(reason) <> ''`
- CHECK `from_status <> 'SUBMITTED' OR num_nonnulls(evaluated_registration_id,prior_requirement_id,notified_at,applied_resubmit_due_at) = 4`

### business_exceptions

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `class_id` | bigint | Không | — | Lớp học phần |
| `project_id` | bigint | Có | — | Hồ sơ đồ án |
| `student_id` | bigint | Có | — | Sinh viên liên quan |
| `exception_type` | varchar(40) | Không | — | Loại ngoại lệ |
| `reason` | text | Không | — | Lý do nghiệp vụ |
| `recorded_by` | bigint | Có | — | Người ghi nhận |
| `recorded_at` | timestamptz | Không | — | Lúc ghi nhận |
| `resolved_by` | bigint | Có | — | Người giải quyết |
| `resolved_at` | timestamptz | Có | — | Lúc giải quyết |
| `resolution_note` | text | Có | — | Căn cứ giải quyết |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

Chỉ mục `(class_id, resolved_at)` · V015 · `UNIQUE (class_id, project_id, student_id, exception_type) NULLS NOT DISTINCT WHERE resolved_at IS NULL`

FK · `class_id → course_classes.id`, `project_id → projects.id`, `(class_id, student_id) → class_students.(class_id, student_id)`, `recorded_by → users.id`, `resolved_by → users.id`

- CHECK `exception_type IN ('RESUBMISSION_OPPORTUNITY','ACADEMIC_ROSTER_CHANGE','SUPERVISOR_CAPACITY','PLAN_ADJUSTMENT','REGISTRATION_NOT_OPENED','LATE_ASSIGNMENT_SUBMISSION')`
- CHECK `(resolved_at IS NULL AND resolved_by IS NULL AND resolution_note IS NULL) OR (resolved_at IS NOT NULL AND resolved_at >= recorded_at AND nullif(btrim(resolution_note),'') IS NOT NULL)`
- CHECK `exception_type <> 'REGISTRATION_NOT_OPENED' OR (project_id IS NULL AND student_id IS NULL)`

## assessment

### milestones

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `class_id` | bigint | Không | — | Lớp học phần |
| `name` | varchar(150) | Không | — | Tên hiển thị |
| `type` | varchar(20) | Không | — | Loại mốc |
| `opens_at` | timestamptz | Không | — | Mở nhận bài |
| `due_at` | timestamptz | Không | — | Hạn đúng hạn |
| `closes_at` | timestamptz | Không | — | Đóng nhận bài |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

Chỉ mục `(class_id, type)` · V015 · `UNIQUE (class_id) WHERE type = 'FINAL'`

FK · `class_id → course_classes.id`

- CHECK `type IN ('PROGRESS','FINAL')`
- CHECK `opens_at <= due_at AND due_at <= closes_at`

### milestone_extensions

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `milestone_id` | bigint | Không | — | Mốc nộp |
| `project_id` | bigint | Có | — | Hồ sơ đồ án |
| `kind` | varchar(20) | Không | — | Loại kéo dài |
| `due_before` | timestamptz | Không | — | Hạn trước điều chỉnh |
| `due_after` | timestamptz | Không | — | Hạn sau điều chỉnh |
| `closes_before` | timestamptz | Không | — | Giờ đóng trước |
| `closes_after` | timestamptz | Không | — | Giờ đóng sau |
| `changed_by` | bigint | Không | — | Người điều chỉnh |
| `changed_at` | timestamptz | Không | — | Lúc điều chỉnh |
| `reason` | varchar(2000) | Không | — | Lý do nghiệp vụ |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

Chỉ mục `(milestone_id, project_id, changed_at)`

FK · `milestone_id → milestones.id`, `project_id → projects.id`, `changed_by → users.id`

- CHECK `due_before <= closes_before AND due_after <= closes_after`
- CHECK `(kind = 'ON_TIME' AND due_after > due_before AND closes_after >= closes_before) OR (kind = 'LATE_WINDOW' AND due_after = due_before AND closes_after > closes_before)`

### submissions

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `project_id` | bigint | Không | — | Hồ sơ đồ án |
| `milestone_id` | bigint | Không | — | Mốc nộp |
| `version_no` | integer | Không | — | Số phiên bản bài nộp |
| `submitted_by` | bigint | Không | — | Người gửi |
| `submitted_at` | timestamptz | Không | — | Thời điểm gửi |
| `is_late` | boolean | Không | false | Phân loại trễ tại lúc nộp |
| `description` | text | Không | — | Mô tả |
| `repository_url` | varchar(2048) | Có | — | Đường dẫn kho mã |
| `original_filename` | varchar(255) | Không | — | Tên tệp ban đầu |
| `storage_key` | varchar(255) | Không | — | Khóa tệp do máy chủ sinh · UQ |
| `media_type` | varchar(100) | Không | — | Định dạng tệp đã kiểm tra |
| `size_bytes` | bigint | Không | — | Dung lượng byte |
| `checksum_sha256` | varchar(64) | Không | — | Dấu kiểm tra toàn vẹn tệp |
| `effective_opens_at` | timestamptz | Không | — | Giờ mở áp dụng khi nộp |
| `effective_due_at` | timestamptz | Không | — | Hạn áp dụng khi nộp |
| `effective_closes_at` | timestamptz | Không | — | Giờ đóng áp dụng khi nộp |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

UQ `(project_id, milestone_id, version_no)` · UQ `(project_id, id)` · Chỉ mục `(milestone_id, submitted_at)`

FK · `project_id → projects.id`, `milestone_id → milestones.id`, `submitted_by → student_profiles.user_id`

- CHECK `version_no > 0`
- CHECK `media_type IN ('application/pdf','application/zip')`
- CHECK `size_bytes BETWEEN 1 AND 20971520`
- CHECK `effective_opens_at <= effective_due_at AND effective_due_at <= effective_closes_at`
- CHECK `submitted_at BETWEEN effective_opens_at AND effective_closes_at`
- CHECK `is_late = (submitted_at > effective_due_at)`
- CHECK `char_length(description) <= 5000`

### feedbacks

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `submission_id` | bigint | Không | — | Phiên bản bài nộp |
| `lecturer_id` | bigint | Không | — | Giảng viên liên quan |
| `content` | text | Không | — | Nội dung phản hồi |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

FK · `submission_id → submissions.id`, `lecturer_id → users.id`

- CHECK `char_length(content) <= 2000 AND btrim(content) <> ''`

### request_deduplications

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `actor_id` | bigint | Không | — | Tài khoản thao tác |
| `operation` | varchar(50) | Không | — | Loại yêu cầu |
| `idempotency_key` | varchar(100) | Không | — | Khóa chống gửi lặp |
| `request_hash` | varchar(64) | Không | — | Dấu đối chiếu nội dung yêu cầu |
| `resource_id` | bigint | Có | — | Định danh kết quả theo thao tác |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

UQ `(actor_id, operation, idempotency_key)`

FK · `actor_id → users.id`

### grade_sheets

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `project_id` | bigint | Không | — | Hồ sơ đồ án · UQ |
| `final_submission_id` | bigint | Không | — | Phiên bản cuối kỳ đã khóa |
| `status` | varchar(20) | Không | 'DRAFT' | Trạng thái hiện tại |
| `version` | integer | Không | 0 | Phiên bản kiểm soát ghi |
| `finalized_at` | timestamptz | Có | — | Lúc chốt |
| `published_at` | timestamptz | Có | — | Lúc công bố |
| `published_by` | bigint | Có | — | Người công bố |
| `final_effective_closes_at` | timestamptz | Không | — | Giờ đóng làm căn cứ chấm |
| `grading_started_at` | timestamptz | Không | — | Lúc bắt đầu chấm |
| `current_finalization_id` | bigint | Có | — | Lần chốt hiện hành |
| `published_finalization_id` | bigint | Có | — | Lần chốt được công bố |
| `grading_assignment_id` | bigint | Không | — | Phân công chịu trách nhiệm chấm |
| `review_required` | boolean | Không | false | Cần rà soát từng cặp điểm |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

Chỉ mục `status`

FK · `project_id → projects.id`, `(project_id, final_submission_id) → submissions.(project_id, id)`, `(project_id, grading_assignment_id) → supervisor_assignments.(project_id, id)`, `(id, current_finalization_id) → grade_finalizations.(grade_sheet_id, id)`, `(id, published_finalization_id) → grade_finalizations.(grade_sheet_id, id)`, `published_by → users.id`

- CHECK `status IN ('DRAFT','FINALIZED','PUBLISHED')`
- CHECK `version >= 0`
- CHECK `grading_started_at > final_effective_closes_at`
- CHECK `(status = 'DRAFT' AND current_finalization_id IS NULL AND finalized_at IS NULL) OR (status <> 'DRAFT' AND current_finalization_id IS NOT NULL AND finalized_at IS NOT NULL AND NOT review_required)`
- CHECK `(status = 'PUBLISHED' AND published_finalization_id IS NOT NULL AND published_finalization_id = current_finalization_id AND published_at IS NOT NULL AND published_by IS NOT NULL) OR (status <> 'PUBLISHED' AND published_finalization_id IS NULL AND published_at IS NULL AND published_by IS NULL)`

### grade_items

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `grade_sheet_id` | bigint | Không | — | Bảng điểm đồ án |
| `student_id` | bigint | Không | — | Sinh viên liên quan |
| `criterion_id` | bigint | Không | — | Tiêu chí |
| `score` | numeric(4,2) | Không | — | Điểm thành phần cá nhân |
| `comment` | text | Có | — | Ghi chú của điểm |
| `entered_by` | bigint | Không | — | Người nhập giá trị điểm |
| `reviewed_assignment_id` | bigint | Có | — | Phân công đã rà soát |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |
| `updated_at` | timestamptz | Không | — | Lần cập nhật gần nhất |

PK `(grade_sheet_id, student_id, criterion_id)`

FK · `grade_sheet_id → grade_sheets.id`, `student_id → student_profiles.user_id`, `criterion_id → rubric_criteria.id`, `entered_by → users.id`, `reviewed_assignment_id → supervisor_assignments.id`

- CHECK `score BETWEEN 0 AND 10`

### grade_finalizations

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `id` | bigint | Không | Identity | Định danh tự sinh · PK |
| `grade_sheet_id` | bigint | Không | — | Bảng điểm đồ án |
| `sequence_no` | integer | Không | — | Thứ tự chốt |
| `finalized_by` | bigint | Không | — | Người chốt |
| `assignment_id` | bigint | Không | — | Phân công tại lần chốt |
| `finalized_at` | timestamptz | Không | — | Lúc chốt |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

UQ `(grade_sheet_id, sequence_no)` · UQ `(grade_sheet_id, id)`

FK · `grade_sheet_id → grade_sheets.id`, `finalized_by → users.id`, `assignment_id → supervisor_assignments.id`

- CHECK `sequence_no > 0`

### grade_finalization_items

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `finalization_id` | bigint | Không | — | Lần chốt |
| `student_id` | bigint | Không | — | Sinh viên liên quan |
| `criterion_id` | bigint | Không | — | Tiêu chí |
| `score` | numeric(4,2) | Không | — | Điểm thành phần cá nhân |
| `weight_percent` | numeric | Không | — | Trọng số phần trăm |
| `entered_by` | bigint | Không | — | Người nhập giá trị điểm |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

PK `(finalization_id, student_id, criterion_id)`

FK · `finalization_id → grade_finalizations.id`, `student_id → student_profiles.user_id`, `criterion_id → rubric_criteria.id`, `entered_by → users.id`

- CHECK `score BETWEEN 0 AND 10`
- CHECK `weight_percent > 0 AND weight_percent <= 100`

### grade_returns

| Cột | Kiểu | NULL | Mặc định | Ý nghĩa và khóa đơn |
| --- | --- | --- | --- | --- |
| `finalization_id` | bigint | Không | — | Lần chốt · PK |
| `returned_by` | bigint | Không | — | Người trả lại |
| `returned_at` | timestamptz | Không | — | Lúc trả lại |
| `reason` | varchar(2000) | Không | — | Lý do nghiệp vụ |
| `created_at` | timestamptz | Không | — | Thời điểm tạo |

FK · `finalization_id → grade_finalizations.id`, `returned_by → users.id`

- CHECK `btrim(reason) <> ''`
