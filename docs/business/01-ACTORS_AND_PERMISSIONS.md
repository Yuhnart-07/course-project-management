# Tác nhân, phạm vi quyền và lịch sử

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.3, 3.14

Đọc cùng [giới hạn và cấu hình](02-BUSINESS_RULES.md), [trạng thái hồ sơ](05-STATE_MACHINES.md) và [kiểm tra trên máy chủ](../rules/domains/security-and-auth.md).

### 3.3. Tác nhân, trách nhiệm và phạm vi phân quyền

| Tác nhân hoặc vai trò | Trách nhiệm | Phạm vi |
| --- | --- | --- |
| **Phòng Giáo vụ** | Cấp, cập nhật, khóa tài khoản và cấp lại mật khẩu tạm. Quản lý học kỳ, môn học và lớp học phần. Phân bổ Sinh viên và Giảng viên vào lớp. Chỉ định hoặc thay Giảng viên phụ trách lớp, điều phối bổ sung nguồn lực, xử lý ngoại lệ cần điều chỉnh kế hoạch và xác nhận kết thúc lớp. Xử lý thay Trưởng nhóm trong trường hợp đặc biệt. Theo dõi tình hình lớp và trạng thái chấm. Kiểm tra, trả lại trước công bố, công bố và tra cứu bảng điểm cùng lịch sử liên quan. Chỉ can thiệp vào nhóm nháp theo ngoại lệ học vụ tại mục 3.6. | Quản lý tập trung toàn bộ lớp học phần trong hệ thống. |
| **Giảng viên phụ trách lớp** | Cấu hình sĩ số, lịch đăng ký và gửi lại, tiêu chí, trọng số và mốc nộp. Quản lý đề tài, xét duyệt hồ sơ, xác nhận Không hoàn thành, kể cả kết quả xét duyệt cuối đợt khi đủ điều kiện. Phân công hoặc thay Giảng viên hướng dẫn. Gia hạn gửi lại hồ sơ riêng, gia hạn nộp đúng hạn và mở rộng nhận bài trễ cho cả lớp hoặc từng nhóm theo thẩm quyền. Xác nhận đưa lớp vào hoạt động và ghi nhận Sinh viên chưa tham gia. Theo dõi tình hình lớp, tra cứu và xuất CSV kết quả đã công bố. Xác minh và ghi căn cứ về cơ hội nộp khi phân công muộn. | Lớp học phần đang được phân công phụ trách. |
| **Giảng viên hướng dẫn** | Theo dõi tiến độ, xem và phản hồi báo cáo. Nhập, sửa và chốt điểm. Xem lý do trả lại, điều chỉnh và chốt lại. Rà soát điểm khi tiếp nhận đồ án đang chấm. Tra cứu và xuất CSV kết quả đã công bố. | Đồ án có phân công hướng dẫn còn hiệu lực và quyền tra cứu lịch sử theo mục 3.14. |
| **Sinh viên** | Tham gia hoặc rời nhóm nháp, phản hồi lời mời, xem đề tài, theo dõi đồ án, xem bài nộp và phản hồi của nhóm. Với tư cách thành viên chính thức, nộp báo cáo tiến độ và cuối kỳ, nộp phiên bản mới và xem lịch sử. Tra cứu kết quả cá nhân đã công bố. | Lớp tham gia, nhóm của mình và kết quả cá nhân. |
| **Trưởng nhóm** | Có các quyền của Sinh viên. Đại diện nhóm quản lý lời mời, chuyển vai trò, loại thành viên hoặc giải tán nhóm nháp, gửi đăng ký và gửi lại hồ sơ đề tài. | Nhóm do Sinh viên đang làm Trưởng nhóm. |

- **Phân công trong lớp.** Mỗi lớp có thể có nhiều Giảng viên và có tối đa một Giảng viên phụ trách lớp tại một thời điểm. Phòng Giáo vụ chỉ định người phụ trách trước khi lớp thực hiện nghiệp vụ cần vai trò này. Một Giảng viên có thể phụ trách nhiều lớp và đồng thời hướng dẫn đồ án.
- **Thay Giảng viên phụ trách lớp.** Phòng Giáo vụ thay người phụ trách và bảo toàn các phân công hướng dẫn hiện có. Người cũ mất quyền phụ trách lớp. Các quyền phát sinh từ phân công hướng dẫn còn hiệu lực tiếp tục áp dụng.
- **Kiểm tra quyền.** Máy chủ kiểm tra vai trò, phân công hiện hành, phạm vi dữ liệu và trạng thái. Giao diện phản ánh quyền được cấp. Cán bộ Phòng Giáo vụ dùng tài khoản cá nhân. Nhật ký ghi tài khoản và thời điểm thực hiện.

#### Quyền gia hạn và điều chỉnh kế hoạch

| Nghiệp vụ | Chủ thể | Điều kiện áp dụng |
| --- | --- | --- |
| Gia hạn gửi lại hồ sơ đăng ký riêng | Giảng viên phụ trách lớp | Hồ sơ cụ thể trong phạm vi kế hoạch theo mục 3.7 |
| Gia hạn nộp đúng hạn | Giảng viên phụ trách lớp | Cả lớp hoặc từng nhóm theo mục 3.10 |
| Mở rộng thời gian nhận bài trễ | Giảng viên phụ trách lớp | Cả lớp hoặc từng nhóm theo mục 3.10 |
| Điều chỉnh kế hoạch vượt thẩm quyền của Giảng viên phụ trách lớp | Phòng Giáo vụ | Ngoại lệ liên quan đến lịch gửi lại, xét duyệt hoặc mốc nộp theo mục 3.7 và mục 3.10 |
| Điều chỉnh đợt chính chưa từng mở khi đã qua hạn lần đầu | Phòng Giáo vụ | Theo mục 3.7, áp dụng cho lớp kể cả khi chưa có hồ sơ |

Kiểm tra quyền theo phạm vi phụ trách lớp hiện hành, kể cả khi Giảng viên đồng thời hướng dẫn đồ án. Vai trò hướng dẫn, Sinh viên và Trưởng nhóm không cấp quyền gia hạn.

#### Quyền thao tác và tra cứu điểm

| Thao tác hoặc thông tin | Phòng Giáo vụ | Giảng viên phụ trách lớp | Giảng viên hướng dẫn | Sinh viên |
| --- | --- | --- | --- | --- |
| Theo dõi trạng thái chấm | Có | Có | Có | Theo hồ sơ nhóm |
| Xem điểm nháp chi tiết | — | — | Có | — |
| Xem chi tiết bảng điểm đã chốt, chưa công bố | Có | — | Có | — |
| Nhập hoặc sửa điểm nháp | — | — | Có | — |
| Chốt, điều chỉnh sau trả lại và chốt lại | — | — | Có | — |
| Trả lại bảng điểm đã chốt trước công bố | Có | — | — | — |
| Xem lý do trả lại | Có | — | Có | — |
| Công bố kết quả | Có | — | — | — |
| Xem kết quả đã công bố | Có | Có | Có | Chỉ kết quả cá nhân |
| Tra cứu lịch sử công bố và trả lại trên toàn hệ thống | Có | — | — | — |
| Xuất CSV kết quả đã công bố | — | Có | Có | — |
| Chỉnh sửa điểm đã công bố | — | — | — | — |

Mỗi quyền áp dụng theo phạm vi ở bảng trách nhiệm và điều kiện tại mục 3.12. Giảng viên kiêm nhiệm thực hiện quyền của từng phân công còn hiệu lực. Quyền tra cứu của GVHD cuối cùng sau khi hồ sơ kết thúc áp dụng theo mục 3.14. Phòng Giáo vụ xem được các lần chốt và lịch sử liên quan nhưng không được xem chi tiết điểm nháp đang nhập hoặc điều chỉnh.

### 3.14. Kết thúc phân công và quyền tra cứu lịch sử

Phân công còn hiệu lực cấp quyền hướng dẫn theo trạng thái hồ sơ. Định mức sử dụng được tính riêng theo mục 3.9. Khi hồ sơ chuyển sang Hoàn thành hoặc Không hoàn thành, kết thúc phân công đang hiệu lực nếu có trong cùng thao tác chuyển trạng thái. Giữ lịch sử phân công và giải phóng định mức tương ứng. Việc trả lại bảng điểm trước công bố vẫn giữ phân công hiện hành, trừ khi đã thực hiện thao tác thay đặc biệt theo mục 3.9.

| Quyền phát sinh từ việc từng hướng dẫn | GVHD cuối cùng của hồ sơ đã kết thúc | GVHD đã bị thay trước đó |
| --- | --- | --- |
| Xem hồ sơ, phiên bản bài nộp và lịch sử liên quan | Có | — |
| Xem hoặc xuất CSV kết quả đã công bố của hồ sơ Hoàn thành | Có | — |
| Phản hồi, tiếp tục hướng dẫn, nhập, sửa hoặc chốt điểm | — | — |

Quyền chỉ đọc căn cứ vào phân công cuối cùng của đồ án tại thời điểm kết thúc hồ sơ và phạm vi dữ liệu của chính đồ án đó. Hồ sơ Không hoàn thành có thể có dữ liệu bài nộp và lịch sử. Hồ sơ này không có bảng điểm hoặc kết quả công bố. Tài khoản bị khóa không được truy cập dù từng được phân công. Các quyền khác do kiêm nhiệm tiếp tục được kiểm tra theo phạm vi đi kèm và trạng thái lớp. Hệ thống giữ tài khoản đã thực hiện thao tác trong lịch sử.
