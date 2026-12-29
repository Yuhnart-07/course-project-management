# Migration PostgreSQL · Bước 3 v1.0

[Thiết kế](DATABASE.md) · [Từ điển](DATA_DICTIONARY.md) · [Lược đồ](schema.dbml) · [Dữ liệu mẫu](SEED_DATA.md)

Đặc tả thứ tự Flyway cho PostgreSQL 18.7, database `course_project_management`, schema `public`, UTF-8. Huy chuẩn bị bộ nền trong `src/main/resources/db/migration/`. Đây là thứ tự thiết kế cho database mới. Lịch sử Flyway là dữ liệu công cụ, nằm ngoài 33 bảng nghiệp vụ.

## Thứ tự tạo

| Tệp đích | Nội dung |
| --- | --- |
| V001__create_users_and_accounts.sql | users, accounts, student_profiles |
| V002__create_academic_catalog.sql | semesters, courses, course_classes |
| V003__create_class_assignments.sql | class_lecturers, coordinator_assignments |
| V004__create_rubric_and_audit.sql | rubric_criteria, audit_logs |
| V005__create_enrollments_and_groups.sql | class_students, student_groups, group_members, group_invitations |
| V006__create_topics_and_projects.sql | topics, projects |
| V007__create_registrations_and_reviews.sql | registrations, review_decisions, registration_extensions, topic_approvals |
| V008__create_supervisor_assignments.sql | supervisor_assignments |
| V009__create_closures_and_exceptions.sql | project_closures, business_exceptions |
| V010__create_milestones.sql | milestones, milestone_extensions |
| V011__create_submissions_and_feedbacks.sql | submissions, feedbacks, request_deduplications |
| V012__create_grade_sheets_and_items.sql | grade_sheets, grade_items |
| V013__create_grade_finalizations.sql | grade_finalizations, grade_finalization_items, grade_returns |
| V014__add_cross_table_constraints.sql | Hoàn tất FK ghép, FK vòng và kiểm tra khóa đích |
| V015__add_partial_unique_indexes.sql | Sáu ràng buộc duy nhất có điều kiện bên dưới |
| V016__add_query_indexes.sql | 14 chỉ mục truy vấn trong DBML, đối chiếu chi phí trên dữ liệu mẫu |

## Phụ thuộc và nguyên tắc ghi

- V001–V013 tạo PK, UQ, CHECK và FK đơn có đích sẵn. Dùng identity cho id riêng, giữ PK dùng chung của quan hệ một–một. Chuẩn tên `pk_<bảng>`, `fk_<bảng>_<quan_hệ>`, `uq_<bảng>_<mục_đích>`, `ck_<bảng>_<mục_đích>`, `ix_<bảng>_<mục_đích>`. FK dùng RESTRICT khi xóa.
- V014 đối chiếu đủ 78 quan hệ trong DBML. Khóa ghép cần PK hoặc UQ toàn phần ở đích. Tạo UQ (registration_id, id) cho chuỗi quyết định, (project_id, id) cho phân công và bài nộp, (grade_sheet_id, id) cho lần chốt. FK có thành phần tùy chọn dùng MATCH SIMPLE, kiểm tra điều kiện bắt buộc theo trạng thái.
- Tạo bảng điểm với hai tham chiếu lần chốt rỗng. Tạo lần chốt và chi tiết sau khi có bảng điểm rồi cập nhật trạng thái, mốc thời gian và tham chiếu cùng giao dịch. V014 chỉ nối FK ngược sau V013. Giữ bản chốt và chi tiết khi trả lại.
- Flyway dùng chung lịch sử phiên bản. Mỗi người thêm phiên bản mới cho thay đổi thuộc phạm vi của mình, Huy điều phối số và phụ thuộc trước khi tích hợp. Bảo toàn phiên bản đã áp dụng và chia sẻ. Khi lỗi, kiểm tra giao dịch, lịch sử và dữ liệu trước khi chạy lại. Hibernate dùng `ddl-auto=validate`.

## V015 · Điều kiện duy nhất

Các dòng cuối DBML là chú thích cần đưa vào V015 khi triển khai. Chỉ xuất các bảng và Ref từ công cụ vẽ sẽ thiếu các điều kiện này.

| Bảng | Khóa | Điều kiện |
| --- | --- | --- |
| coordinator_assignments | class_id | `ended_at IS NULL` |
| group_members | class_id, student_id | `ended_at IS NULL` |
| group_invitations | group_id, invited_student_id | `status = 'PENDING'` |
| supervisor_assignments | project_id | `ended_at IS NULL` |
| milestones | class_id | `type = 'FINAL'` |
| business_exceptions | class_id, project_id, student_id, exception_type · NULLS NOT DISTINCT | `resolved_at IS NULL` |

Khi cùng phạm vi và loại có nhiều căn cứ chưa giải quyết, giữ một ngoại lệ, bổ sung căn cứ vào nhật ký và chỉ đóng khi đủ bằng chứng. Tái phát sau khi đóng tạo bản ghi mới. Xem [CREATE INDEX](https://www.postgresql.org/docs/18/sql-createindex.html) và [khóa ngoại](https://www.postgresql.org/docs/18/ddl-constraints.html).

## Kiểm chứng khi có bản thực thi

Dựng sạch và chạy lại trên cùng database. Đối chiếu cột, NULL, mặc định, khóa, điều kiện và chỉ mục với từ điển. Thử sai lớp, sai hồ sơ, sai lần chốt, hai ngoại lệ cấp lớp trùng, hai lần tham gia nối tiếp và hai lượt hiện hành cạnh tranh. Chạy AT01, AT16 cùng các ca giao dịch trong [ma trận AT](../testing/ACCEPTANCE_MATRIX.md). Đo truy vấn trước khi tinh chỉnh V016.

Nếu có dữ liệu cũ, lập ánh xạ riêng theo §14.5. Cần bằng chứng cho giờ mở thực tế, giờ đóng, tư cách, lịch sử người chấm và hạn gửi lại. Không suy diễn giờ mở thực tế từ lịch dự kiến hay tạo lịch sử chốt từ dữ liệu thiếu căn cứ.
