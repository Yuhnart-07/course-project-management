# Dữ liệu mẫu và kịch bản độc lập · Bước 3 v1.0

[Migration](MIGRATION_GUIDE.md) · [Phân công](../../REQUIREMENTS.md) · [Nghiệm thu](../testing/ACCEPTANCE_MATRIX.md)

Dữ liệu giả lập cho phát triển và demo. Nguồn dự kiến `src/dev/resources/db/seed/`. Nạp sau Flyway, chỉ khi chọn môi trường phát triển hoặc bật demo. Với bản Full Docker demo, chỉ lấy tài nguyên seed và kho mẫu cần thiết. Dùng cùng định danh mẫu và thời điểm tham chiếu T cho cả nhóm.

| Thứ tự | Dữ liệu và điều kiện |
| --- | --- |
| 01_accounts.sql | 2 tài khoản Phòng Giáo vụ, 10 Giảng viên, 90 Sinh viên với hồ sơ tương ứng. Trưởng nhóm và Giảng viên phụ trách xác định theo quan hệ. Dùng BCrypt, có trường hợp đổi mật khẩu tạm và tài khoản khóa. |
| 02_semesters_and_courses.sql | 2 học kỳ, 3 môn, ngày bắt đầu trước ngày kết thúc. |
| 03_classes_and_lecturers.sql | 6 lớp, danh sách Giảng viên và lịch sử phụ trách. Bố trí đủ năng lực cho lớp được mở. |
| 04_students_and_enrollments.sql | Phân bổ theo lớp. Có Sinh viên chưa lập nhóm, đã rời nhóm và đã được đối chiếu ở các lớp thích hợp. |
| 05_rubric_criteria.sql | Ba tiêu chí 20/50/30 và một lớp 30/40/30, đồng bộ dấu khóa với mở thực tế. |
| 06_groups_and_invitations.sql | 25 nhóm kèm lượt tham gia và lời mời, gồm nháp và đã khóa. |
| 07_topics_and_registrations.sql | 40 đề tài, 25 hồ sơ. Mỗi nhóm một hồ sơ. Có đề xuất riêng, gửi lại, quyết định và khóa phê duyệt đúng đề tài. |
| 08_supervisor_assignments.sql | Phân công còn hiệu lực, đã thay và kết thúc. Kiểm tra tải theo lớp và trạng thái. |
| 09_milestones.sql | Mốc tiến độ, cuối kỳ, lịch nhận trễ và hạn riêng trước hoặc sau T theo tình huống. |
| 10_submissions_and_feedbacks.sql | Tệp PDF và ZIP mẫu trong kho riêng, đối chiếu khóa, kích thước, checksum, lịch tại lần nộp, phiên bản và phản hồi. |
| 11_grades_and_publications.sql | Bảng Nháp, Đã chốt, lần trả, chốt lại và Đã công bố. Nạp bảng trước, sau đó bản chốt và chi tiết, cuối cùng cập nhật tham chiếu. |
| 12_business_exceptions.sql | Ngoại lệ đang mở và đã giải quyết đúng phạm vi. Dùng các bộ dữ liệu độc lập cho các nhánh xung đột của QĐ01–QĐ03. |
| 13_audit_logs.sql | Đối chiếu người thực hiện, lịch cũ và mới, phân công, thay đại diện, căn cứ ngoại lệ, lần chốt và công bố. |

## Phân bổ 25 nhóm và hồ sơ

| Lớp | Trạng thái lưu | Nhóm | Tình huống |
| --- | --- | ---: | --- |
| 01 | PREPARING | 0 | Nhi hoàn thiện cấu hình và thử chặn khi thiếu điều kiện. |
| 02 | ACTIVE | 0 | Chưa mở thực tế. Nhi thử chặn mở, dời lịch sau quá hạn và kiểm tra lại điều kiện. |
| 03 | ACTIVE | 5 | Đã mở. Vinh thử nhóm nháp, lời mời, thay danh sách và gửi lần đầu. |
| 04 | ACTIVE | 6 | Vinh thử sửa, từ chối, duyệt, phân công và thiếu nguồn lực bằng biến thể riêng. |
| 05 | ACTIVE | 8 | Huy thử nộp, phản hồi, gia hạn, chấm, thay GVHD, trả lại và chốt lại với lịch phù hợp từng hồ sơ. |
| 06 | CLOSED | 6 | Cả nhóm kiểm tra tra cứu, công bố, Không hoàn thành, đối chiếu đủ Sinh viên và quyền chỉ đọc. |

Chọn số thành viên và số lượt học phù hợp sĩ số từng lớp. Khi lớp 05 có cả nhóm đang nhận bài và đang chấm, dùng gia hạn riêng hợp lệ cho nhóm đang nhận bài. Mỗi hồ sơ đã chấm phải có bản cuối kỳ hợp lệ và giờ đóng đã qua.

## Nạp lại và đối chiếu

Dùng khóa mẫu ổn định, giữ cùng T khi nạp lại cùng bộ. Kiểm tra trước các tệp, nạp dữ liệu liên quan trong giao dịch, đối chiếu tổng và FK, tránh ghi đè dữ liệu cá nhân. Khi giao dịch chưa rõ kết quả, kiểm tra tham chiếu trước khi dọn kho. Dùng database riêng cho fixture kiểm thử. Bộ đo NFR04 tách riêng 500 Sinh viên trong 10 lớp, chỉ tiêu còn ở mức đề xuất. Kiểm tra khôi phục đồng bộ bằng AT16.

### Quy ước tệp mẫu dùng từ Công việc 05

Bộ mẫu riêng có danh mục ánh xạ mã mẫu và phiên bản nộp tới UUID do bộ chuẩn bị dữ liệu sinh một lần. Cố định danh mục khi nạp lại cùng bộ. Ghi kèm tên gốc, loại nội dung đã xác minh, số byte và SHA-256 chữ thường 64 ký tự. Không dùng tên gốc làm đường dẫn và không cho Form DTO truyền storage_key.

Trước khi ghi, so sánh tệp trong submissions/, danh mục và metadata V011. Nếu đã khớp thì dùng lại. Khi thiếu hoặc khác nội dung, dừng lượt nạp để đối chiếu, không ghi đè. Tách kho mẫu và CSDL mẫu khỏi dữ liệu cá nhân. Không gọi trực tiếp hạ tầng nội bộ Assessment từ module khác. Dữ liệu, mã nạp và controller thử nằm ngoài gói chính thức. Xem [hướng dẫn kho và phục hồi](../guides/BACKEND_GUIDE.md#kho-cục-bộ).

## Bộ CPM01 · Công việc 05

Nguồn [manifest](../../src/dev/resources/db/seed/manifest.json) liệt kê đúng 13 SQL, 14 PDF tiến độ và 12 ZIP cuối kỳ. Mốc kiểm thử dùng chung `2026-12-29T10:00:00+07:00`. Mốc này là dữ liệu tham chiếu. Thời gian hệ thống vẫn chạy bình thường. Chọn T phù hợp khi dựng mới môi trường demo và giữ nguyên T cho những lần đối chiếu sau.

| Mã | Lượt học | Mã sinh viên | Đề tài | Điểm đối chiếu |
| --- | ---: | --- | ---: | --- |
| L01 | 10 | sv01–10 | 2 | PREPARING |
| L02 | 32 | sv11–42 | 4 | Cần ít nhất 11 nhóm, còn 10 suất, chưa mở thực tế |
| L03 | 14 | sv43–56 | 7 | Nhóm 1 và 2 nháp, sv55 có lời mời, sv56 đã rời |
| L04 | 15 | sv57–71 | 9 | Nhóm 1 gửi lại, 2 cần sửa, 3 từ chối, 4 tự đề xuất, 6 đã phân công |
| L05 | 20 | sv71–90 | 10 | Nhóm 1–2 hạn riêng, 3 có hai bản cuối kỳ, 4–5 chấm, 6–7 chốt, 8 công bố. Nhóm 5 đã trả và 7 đã chốt lại |
| L06 | 19 | sv01–19 | 8 | Nhóm 1–5 hoàn thành, 6 không hoàn thành, sv19 chưa tham gia |

Tài khoản admin01–02, gv01–10 và sv01–90. sv09 cần đổi mật khẩu tạm, sv10 bị khóa. Tra vai trò phụ trách và hướng dẫn theo quan hệ. L05 dùng trọng số 30/40/30, các lớp còn lại 20/50/30. Tổng 110 lượt học thuộc 90 người. Bộ riêng QĐ01–03 trong src/test/resources/seed/variants chỉ phục vụ đối chiếu tiền điều kiện.

Xem [hướng dẫn kích hoạt](../guides/BACKEND_GUIDE.md#nạp-cpm01). Không dùng khóa vật lý cố định trong consumer. Định vị theo mã lớp, tên nhóm và phiên bản. Không chỉnh sửa tệp nguồn đã có trong bộ để làm một biến thể.
