# Đề tài 33 · Hệ thống quản lý đồ án môn học

**Phân công đã chốt · Phương án 5.0**

| Module | Người phụ trách | Thư mục |
| --- | --- | --- |
| M1 · Quản lý thực hiện và đánh giá đồ án | Trần Huy | `assessment` |
| M2 · Quản lý nhóm, đăng ký và phân công đồ án | Nguyễn Đức Vinh | `registration` |
| M3 · Quản trị hệ thống, quản lý lớp học phần và báo cáo | Trần Thảo Nhi | `academic` |

[RULE_ver12](../RULE_ver12.md) mục 3 quy định nghiệp vụ và quyền của tác nhân. Mục 12 mô tả từng mã UC và liên kết đến BR, FR, biểu mẫu, màn hình và nhóm nghiệm thu. Mục 14–18 là căn cứ đối chiếu dữ liệu, giao diện, xử lý và kiểm thử. Tên người phụ trách trong tài liệu này chỉ trách nhiệm lập trình.

## M1 · Quản lý thực hiện và đánh giá đồ án

**Trần Huy**

Huy quản lý lịch nộp, tệp, phiên bản, phản hồi và bảng điểm. Khi bắt đầu chấm sau thời điểm đóng, GVHD khóa bản cuối kỳ hợp lệ mới nhất. GVHD chốt điểm. Phòng Giáo vụ kiểm tra, trả lại kèm lý do hoặc công bố toàn bảng. Huy cung cấp lịch hiệu lực, tình trạng bài nộp, trạng thái chấm và dữ liệu kết quả theo quyền. Xem mục 3.10–3.14 và 16.7–16.10.

| Nhóm | Mã UC | Chức năng |
| --- | --- | --- |
| Lịch nộp và gia hạn | UC-028 | Tạo và cấu hình mốc nộp |
| Lịch nộp và gia hạn | UC-029 | Cấu hình thời gian nhận bài trễ |
| Lịch nộp và gia hạn | UC-030 | Theo dõi tình trạng nộp theo mốc |
| Lịch nộp và gia hạn | UC-064 | Gia hạn nộp hoặc mở rộng nhận trễ |
| Lịch nộp và gia hạn | UC-069 | Xem mốc nộp của nhóm |
| Nộp bài và phiên bản | UC-031 | Xem danh sách phiên bản bài nộp |
| Nộp bài và phiên bản | UC-032 | Xem phiên bản báo cáo của nhóm |
| Nộp bài và phiên bản | UC-033 | Nộp phiên bản tiến độ |
| Nộp bài và phiên bản | UC-034 | Nộp phiên bản cuối kỳ |
| Nộp bài và phiên bản | UC-049 | Tải tệp của đồ án được hướng dẫn |
| Nộp bài và phiên bản | UC-050 | Tải tệp của nhóm |
| Nộp bài và phiên bản | UC-051 | Kiểm tra điều kiện nộp |
| Hướng dẫn và phản hồi | UC-035 | Phản hồi phiên bản bài nộp |
| Hướng dẫn và phản hồi | UC-036 | Xem phản hồi của GVHD |
| Hướng dẫn và phản hồi | UC-048 | Xem chi tiết nhóm và hồ sơ được hướng dẫn |
| Chấm điểm | UC-039 | Bắt đầu chấm |
| Chấm điểm | UC-040 | Nhập và lưu nháp điểm |
| Chấm điểm | UC-041 | Chốt hoặc chốt lại bảng điểm |
| Kiểm tra và công bố | UC-038 | Công bố kết quả đồ án |
| Kiểm tra và công bố | UC-055 | Kiểm tra bảng điểm đã chốt |
| Kiểm tra và công bố | UC-056 | Trả lại bảng điểm trước công bố |

**Bảng dữ liệu phụ trách**

`milestones`, `milestone_extensions`, `submissions`, `feedbacks`, `request_deduplications`, `grade_sheets`, `grade_items`, `grade_finalizations`, `grade_finalization_items`, `grade_returns`.

## M2 · Quản lý nhóm, đăng ký và phân công đồ án

**Nguyễn Đức Vinh**

Vinh quản lý danh sách Sinh viên, thành viên nhóm, lời mời, đề tài, các lần gửi, xét duyệt và phân công. Lần gửi đầu thành công khóa nhóm. Vinh cung cấp thông tin nhóm, đề tài, lịch sử đăng ký, định mức và phân công, đồng thời quản lý thao tác chuyển trạng thái hồ sơ và ghi nhận ngoại lệ. Xem mục 3.5–3.9, 3.13–3.15 và 16.3–16.6, 16.11.

| Nhóm | Mã UC | Chức năng |
| --- | --- | --- |
| Sinh viên và nhóm | UC-010 | Phân bổ Sinh viên |
| Sinh viên và nhóm | UC-012 | Tạo nhóm nháp |
| Sinh viên và nhóm | UC-013 | Phản hồi lời mời |
| Sinh viên và nhóm | UC-014 | Rời nhóm nháp |
| Sinh viên và nhóm | UC-015 | Gửi hoặc hủy lời mời |
| Sinh viên và nhóm | UC-016 | Chuyển quyền Trưởng nhóm |
| Sinh viên và nhóm | UC-017 | Giải tán nhóm nháp |
| Sinh viên và nhóm | UC-058 | Thay Trưởng nhóm đã khóa trong trường hợp đặc biệt |
| Sinh viên và nhóm | UC-067 | Loại thành viên nhóm nháp |
| Đề tài và đăng ký | UC-018 | Quản lý đề tài lớp |
| Đề tài và đăng ký | UC-022 | Lưu nháp hồ sơ hoặc đề tài tự đề xuất |
| Đề tài và đăng ký | UC-023 | Gửi lần đầu hoặc gửi lại |
| Xét duyệt | UC-024 | Xem hàng chờ và lịch sử xét duyệt |
| Xét duyệt | UC-025 | Xét duyệt hồ sơ |
| Xét duyệt | UC-063 | Gia hạn gửi lại riêng |
| Phân công GVHD | UC-026 | Phân công GVHD lần đầu |
| Phân công GVHD | UC-027 | Thay GVHD |
| Phân công GVHD | UC-052 | Kiểm tra tư cách và định mức GVHD |
| Kết thúc hồ sơ và đối chiếu Sinh viên | UC-065 | Xác nhận Không hoàn thành |
| Kết thúc hồ sơ và đối chiếu Sinh viên | UC-066 | Xác nhận Sinh viên chưa tham gia |

**Bảng dữ liệu phụ trách**

`class_students`, `student_groups`, `group_members`, `group_invitations`, `topics`, `projects`, `registrations`, `review_decisions`, `registration_extensions`, `topic_approvals`, `supervisor_assignments`, `project_closures`, `business_exceptions`.

## M3 · Quản trị hệ thống, quản lý lớp học phần và báo cáo

**Trần Thảo Nhi**

Nhi quản lý tài khoản, phiên, danh mục, cấu hình, kế hoạch và vòng đời lớp. Nhi xây dựng các trang tra cứu, thống kê và xuất CSV theo đúng phạm vi quyền. Sinh viên chỉ xem được điểm cá nhân sau công bố. Nhi cung cấp thông tin tài khoản, lớp, Giảng viên, lịch đăng ký, trọng số đã khóa và cơ chế ghi nhật ký. Xem mục 3.2–3.5, 3.11, 3.14–3.16 và 16.1–16.2, 16.11–16.12.

| Nhóm | Mã UC | Chức năng |
| --- | --- | --- |
| Tài khoản và xác thực | UC-001 | Đăng nhập |
| Tài khoản và xác thực | UC-002 | Đổi mật khẩu |
| Tài khoản và xác thực | UC-003 | Xem thông tin cá nhân |
| Tài khoản và xác thực | UC-004 | Đăng xuất |
| Tài khoản và xác thực | UC-005 | Quản lý tài khoản |
| Tài khoản và xác thực | UC-006 | Cấp lại mật khẩu tạm |
| Danh mục đào tạo | UC-007 | Quản lý học kỳ |
| Danh mục đào tạo | UC-008 | Quản lý môn học |
| Danh mục đào tạo | UC-009 | Quản lý lớp |
| Danh mục đào tạo | UC-011 | Phân bổ Giảng viên và chỉ định phụ trách |
| Danh mục đào tạo | UC-057 | Điều phối nguồn lực hướng dẫn |
| Cấu hình và vòng đời lớp | UC-037 | Cấu hình bộ tiêu chí |
| Cấu hình và vòng đời lớp | UC-059 | Điều chỉnh kế hoạch lớp theo ngoại lệ |
| Cấu hình và vòng đời lớp | UC-060 | Đối chiếu và kết thúc lớp |
| Cấu hình và vòng đời lớp | UC-061 | Cấu hình sĩ số và lịch đăng ký |
| Cấu hình và vòng đời lớp | UC-062 | Đưa lớp vào hoạt động |
| Cấu hình và vòng đời lớp | UC-070 | Xem bộ tiêu chí và trọng số đánh giá |
| Tra cứu đề tài và hồ sơ | UC-019 | Tra cứu đề tài lớp phụ trách |
| Tra cứu đề tài và hồ sơ | UC-020 | Tra cứu đề tài của lớp |
| Tra cứu đề tài và hồ sơ | UC-021 | Xem hồ sơ đăng ký và lịch sử |
| Tra cứu và xuất kết quả | UC-042 | Xem kết quả cá nhân |
| Tra cứu và xuất kết quả | UC-044 | Xuất CSV kết quả lớp |
| Tra cứu và xuất kết quả | UC-046 | Xuất CSV kết quả đồ án hướng dẫn |
| Tra cứu và xuất kết quả | UC-053 | Tra cứu kết quả lớp phụ trách |
| Tra cứu và xuất kết quả | UC-054 | Tra cứu kết quả đồ án đã công bố |
| Dashboard và thống kê | UC-043 | Theo dõi và thống kê lớp |
| Dashboard và thống kê | UC-045 | Lọc và thống kê tiến độ đồ án hướng dẫn |
| Dashboard và thống kê | UC-047 | Xem bảng điều khiển của nhóm |
| Dashboard và thống kê | UC-068 | Theo dõi tập trung lớp và lịch sử kết quả |

**Bảng dữ liệu phụ trách**

`users`, `accounts`, `student_profiles`, `semesters`, `courses`, `course_classes`, `class_lecturers`, `coordinator_assignments`, `rubric_criteria`, `audit_logs`.

## Ranh giới lập trình và kiểm thử riêng

Mỗi người quản lý giao diện, xử lý nghiệp vụ, Entity, Repository và thao tác ghi thuộc nhóm dữ liệu mình phụ trách. Module khác sử dụng chức năng do người phụ trách cung cấp. Các bên thống nhất dữ liệu vào, kết quả, quyền, lỗi và phạm vi giao dịch trước khi lập trình. Mỗi người có thể chạy thử trên PostgreSQL cục bộ với cùng lược đồ, dữ liệu mẫu và thành phần giả lập theo hợp đồng.

| Người phụ trách | Dữ liệu mẫu để chạy riêng | Luồng kiểm tra |
| --- | --- | --- |
| Huy | Lớp, nhóm đã khóa, GVHD, hồ sơ đang thực hiện và tiêu chí đã khóa | Gia hạn, nộp nhiều phiên bản, phản hồi, khóa bài, chốt, trả lại, chốt lại và công bố |
| Vinh | Tài khoản, lớp đã mở đăng ký, lịch và Giảng viên | Phân bổ Sinh viên, lập nhóm, gửi, yêu cầu sửa, gửi lại, duyệt và phân công |
| Nhi | Tài khoản các vai trò, lớp ở các trạng thái, hồ sơ, phân công, bài nộp và kết quả mẫu | Cấu hình lớp, kiểm tra mở đăng ký, tra cứu, thống kê, xuất CSV và đối chiếu kết thúc lớp |

### Quyền sở hữu trang giao diện

| Nhóm UI | Phân công trang và thao tác |
| --- | --- |
| UI01, UI02 | Nhi làm xác thực và Dashboard. Huy cung cấp số liệu nộp bài, chấm điểm. Vinh cung cấp số liệu nhóm, hồ sơ và phân công. |
| UI03 | Nhi quản lý tài khoản và lớp. Vinh phụ trách trang phân bổ Sinh viên. |
| UI04 | Vinh quản lý nhóm và lời mời. |
| UI05 | Vinh quản lý đề tài, đề xuất, đăng ký và gửi lại. Nhi phụ trách các trang tra cứu đề tài và lịch sử hồ sơ. Khi nhận yêu cầu đăng ký từ trang tra cứu, Vinh kiểm tra lại điều kiện gửi. |
| UI06 | Vinh phụ trách hàng chờ, xét duyệt và phân công. Nhi phụ trách điều phối nguồn lực của lớp. |
| UI07, UI09 | Huy phụ trách trang chi tiết đồ án, bài nộp, phản hồi và chấm điểm. |
| UI08 | Huy phụ trách lịch nộp và tình trạng nộp. Nhi phụ trách trang tiêu chí và trọng số. |
| UI10 | Huy phụ trách kiểm tra, trả lại và công bố. Nhi phụ trách tra cứu và xuất kết quả. |
| UI11 | Nhi phụ trách kế hoạch và kết thúc lớp. Vinh phụ trách xác nhận Không hoàn thành và Sinh viên chưa tham gia. |

### Giao dịch cần kiểm tra phối hợp

Áp dụng mục 3.18, 14.4–14.5 và 16 của Rule. Kiểm tra lại quyền, trạng thái, hạn và phiên bản trước khi ghi. Các thay đổi thuộc cùng giao dịch phải cùng thành công hoặc cùng hủy. Mỗi người ghi lịch sử cho nghiệp vụ của mình.

| Tình huống | Trách nhiệm và kết quả cần kiểm tra |
| --- | --- |
| Mở đăng ký hoặc dời lịch khi chưa từng mở | Nhi đối chiếu lịch nộp từ Huy, danh sách và năng lực từ Vinh. Chỉ khi mở thành công mới ghi mốc mở thực tế, khóa sĩ số, trọng số và giải quyết ngoại lệ chưa mở. |
| Đổi danh sách đồng thời với gửi lần đầu | Vinh đồng bộ danh sách, thành viên nhóm nháp, đại diện và lời mời. Bảo toàn nhóm đã khóa nếu lần gửi thành công trước. |
| Phân công muộn | Vinh phân biệt ngoại lệ điều phối và thời gian nộp. Huy xác định lịch hiệu lực, khôi phục cơ hội nộp đúng hạn khi cần. Nhi xử lý điều chỉnh vượt kế hoạch theo quyền Phòng Giáo vụ. |
| Nộp, gia hạn và bắt đầu chấm | Huy kiểm tra lịch và phiên bản, giữ phân loại cũ và khóa đúng bài. Vinh cung cấp thao tác chuyển trạng thái hồ sơ. |
| Thay GVHD đang chấm | Vinh thay phân công. Huy giữ bài khóa, bảng Nháp và nguồn gốc điểm, cập nhật trách nhiệm chấm và yêu cầu rà soát trong giao dịch thay. |
| Kết thúc hồ sơ và lớp | Huy xử lý công bố. Vinh quản lý chuyển trạng thái hồ sơ, kết thúc phân công và xác nhận Không hoàn thành theo căn cứ hợp lệ. Nhi đối chiếu đủ Sinh viên, hồ sơ, ngoại lệ và phân công trước khi đóng lớp. |

## Phân công nghiệm thu

Mỗi ca tại mục 18.2 có một người chủ trì chuẩn bị dữ liệu, chạy và ghi bằng chứng. Người phụ trách chức năng sửa lỗi thuộc phần mình. Khoảng AT06.2–3 gồm AT06.2 và AT06.3.

| Người chủ trì | Mã ca chi tiết |
| --- | --- |
| Huy | AT06.2–3, AT06.7–9, AT07.1–4, AT07.6–9, AT07.11–12, AT07.14–16, AT09.1–6, AT10.2–3, AT11.1–2, AT12.3–9, AT13.1, AT14.1–2, AT22.2–3, AT22.13–14, AT23.1 |
| Vinh | AT02.1–2, AT03.1–6, AT04.1–10, AT05.1–6, AT06.1, AT06.4–5, AT06.10, AT19.1–2, AT19.4–7, AT20.1–3, AT20.5–10, AT22.1, AT22.5–7 |
| Nhi | AT06.6, AT07.5, AT07.10, AT07.13, AT10.1, AT12.1–2, AT12.10, AT13.2–4, AT18.1–14, AT19.3, AT19.8–12, AT20.4, AT20.11, AT21.1, AT22.4, AT22.8–12 |

Trong các nhóm còn lại ở mục 18.1, Huy chủ trì AT08 về tệp, Nhi chủ trì AT15 về CSV và AT17 về tài khoản. AT01 về dựng ứng dụng và AT16 về sao lưu, khôi phục là kiểm tra chung của cả nhóm.

Áp dụng các yêu cầu chất lượng ở mục 11 và 17.2. Kiểm tra giao dịch, quyền theo đối tượng, lịch sử và hiển thị trên từng module. Dùng bản tích hợp để kiểm tra cạnh tranh ghi, lỗi phối hợp CSDL với kho tệp và các luồng xuyên module theo mục 18.3. Chỉ tiêu NFR04 và chiều rộng 390 px của NFR05 còn ở mức đề xuất.
