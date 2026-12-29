# Nghiệm thu · Trần Thảo Nhi

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §7.2, 18.2 · 40 ca do Trần Thảo Nhi chủ trì

Đọc [nhóm AT và cách đối chiếu](ACCEPTANCE_MATRIX.md), [hướng dẫn kiểm thử](TESTING_GUIDE.md) và [đặc tả UC](../business/modules/academic.md). Thực hiện từng nhánh trong mỗi tình huống, ghi kết quả riêng. Với ca ver12, các điều kiện khác hợp lệ trừ khi ca chỉ rõ.

## Tình huống gốc theo số thứ tự mục 7.2

| Ca | STT | Tình huống cần kiểm chứng | Kết quả mong đợi |
| --- | ---: | --- | --- |
| AT19.3 | 9 | Sinh viên rút học phần sau khi khóa nhóm | Giữ danh sách và dữ liệu liên quan để đối chiếu theo quy trình học vụ bên ngoài |
| AT18.1 | 16 | Chỉ định thêm Giảng viên phụ trách khi lớp đã có người phụ trách | Ngăn hai phân công phụ trách có hiệu lực đồng thời |
| AT10.1 | 28 | Cấu hình có trọng số bằng 0 hoặc tổng khác 100% | Từ chối cấu hình |
| AT18.2 | 29 | Đổi sĩ số hoặc trọng số sau khi lớp đã mở đăng ký | Từ chối, giữ cấu hình áp dụng cho lớp |
| AT12.1 | 37 | Giảng viên phụ trách kiêm nhiệm hoặc Giảng viên hướng dẫn yêu cầu công bố. Giảng viên hướng dẫn đề nghị tự hủy chốt | Từ chối cả công bố và tự hủy chốt |
| AT12.2 | 38 | Phòng Giáo vụ yêu cầu nhập, sửa hoặc xem chi tiết điểm nháp, kể cả nháp sau trả lại | Từ chối. Cho xem điểm đã chốt, đã công bố và lịch sử theo ma trận |
| AT13.2 | 46 | Sinh viên xem điểm trước công bố hoặc xem điểm người khác sau công bố | Từ chối. Sau công bố, mỗi Sinh viên xem kết quả của mình |
| AT12.10 | 47 | Phòng Giáo vụ muốn trả lại bảng điểm đã công bố, hoặc Sinh viên đề nghị xem xét kết quả | Từ chối trả lại hoặc sửa trong hệ thống. Giữ điểm và lịch sử để đối chiếu theo quy trình bên ngoài |
| AT18.3 | 54 | Thay Giảng viên phụ trách lớp khi nhiều phân công hướng dẫn đang hiệu lực | Phân công hướng dẫn vẫn giữ. Người phụ trách cũ mất quyền phụ trách và giữ quyền hướng dẫn từ các phân công còn hiệu lực |
| AT18.4 | 55 | Đưa lớp vào hoạt động khi thiếu Giảng viên phụ trách, chưa có danh sách Sinh viên hoặc bộ tiêu chí không hợp lệ | Chặn chuyển trạng thái và hiển thị mỗi điều kiện chưa đạt. |
| AT18.5 | 56 | Cấu hình 3–3 cho lớp 39 người, so với lớp 40 người | 39 người khả thi về sĩ số. Chặn hoạt động hoặc mở đăng ký ở lớp 40 người với cấu hình đó. |
| AT18.6 | 57 | Lớp đã được đưa vào hoạt động nhưng đến giờ mở đăng ký bị thiếu nguồn lực | Chặn mở và thông báo nguyên nhân. Chỉ mở sau khi đủ điều kiện trong lịch hợp lệ. |
| AT18.7 | 58 | Bổ sung hoặc rút một Sinh viên làm số Sinh viên còn lại không chia được sau khi khóa nhóm | Chặn thao tác thông thường và giữ nhóm đã khóa. Quyết định học vụ bắt buộc được xử lý theo ngoại lệ có ghi nhận. |
| AT18.8 | 59 | Lớp 60 người, nhóm 2–3 người, định mức còn 10, 20 hoặc 30 | Lần lượt chặn vì thiếu chắc chắn, cho phép kèm cảnh báo và đủ năng lực nếu các điều kiện còn lại thỏa mãn. |
| AT20.4 | 63 | Giảng viên phụ trách lớp muốn cấp hạn gửi lại riêng nhưng phải điều chỉnh hạn xét duyệt chung hoặc lịch nộp tiếp theo | Phòng Giáo vụ xử lý kế hoạch. Giữ hồ sơ thuộc diện ngoại lệ và quyền đã cấp hợp lệ. |
| AT22.4 | 64 | Lớp không còn hồ sơ chờ nhưng vẫn còn một ngoại lệ đăng ký chưa xử lý | Chặn kết thúc lớp cho tới khi đã xử lý ngoại lệ. |
| AT07.5 | 73 | Lớp không có mốc tiến độ, có hai mốc cuối kỳ hoặc đóng tiến độ sau khi đóng cuối kỳ | Từ chối lịch khi kiểm tra đưa lớp hoạt động hoặc mở đăng ký. |
| AT07.10 | 80 | Gia hạn mốc tiến độ vượt thời điểm đóng cuối kỳ có hiệu lực | Từ chối điều chỉnh vi phạm thứ tự mốc. |
| AT06.6 | 83 | GVHD đang chấm bị khóa tài khoản và chưa có người thay đủ định mức | Tài khoản bị khóa mất quyền truy cập. Giữ hồ sơ và bảng điểm Nháp để điều phối người thay đủ điều kiện. |
| AT21.1 | 84 | Đồ án Hoàn thành có GVHD cuối cùng và có GVHD từng bị thay | Kết thúc phân công khi công bố. GVHD cuối cùng được tra cứu và xuất CSV kết quả với tài khoản hợp lệ. Người từng bị thay không có quyền từ phân công cũ. |
| AT22.8 | 88 | Còn hồ sơ đã nộp cuối kỳ chưa chấm, bảng điểm đã chốt chưa công bố hoặc Sinh viên chưa được đối chiếu | Chặn kết thúc lớp. Khi đủ mọi điều kiện, Phòng Giáo vụ xác nhận kết thúc và lớp chuyển sang tra cứu theo quyền. |
| AT22.9 | 89 | Xác nhận kết thúc lớp xảy ra đồng thời với thao tác ghi nghiệp vụ của lớp | Kiểm tra trạng thái và điều kiện kết thúc trên cùng dữ liệu. Thao tác ghi không được thực hiện sau khi lớp đã kết thúc. |
| AT13.3 | 97 | Giảng viên có vai trò GVHD yêu cầu tự gia hạn gửi lại hoặc gia hạn nộp cho đồ án đang hướng dẫn | Từ chối nếu không có quyền phụ trách lớp tương ứng. Nếu kiêm nhiệm, kiểm tra đúng phạm vi và điều kiện gia hạn. |
| AT07.13 | 98 | Giảng viên phụ trách lớp yêu cầu kéo dài lịch nộp vượt kế hoạch hiện hành | Chuyển Phòng Giáo vụ xử lý điều chỉnh kế hoạch. Chỉ thực hiện gia hạn trong phạm vi hợp lệ. |

## Bổ sung ver11

| Ca bổ sung | Dữ liệu và thao tác | Kết quả mong đợi |
| --- | --- | --- |
| AT13.4 | Sinh viên yêu cầu xem tiêu chí lớp ngoài phạm vi và yêu cầu sửa trọng số lớp mình. | Từ chối cả hai thao tác. |
| AT18.9 | Sinh viên thuộc lớp xem tiêu chí khi chưa có nhóm, trước khi gửi đăng ký và sau khi trọng số đã khóa. | Đọc đúng ba tiêu chí và trọng số của lớp trong cả ba trường hợp, hiển thị đúng tình trạng khóa. |
| AT20.11 | Ghi lặp một ngoại lệ hiện hành do thiếu thời lượng. Điều chỉnh kế hoạch khi phản hồi và hạn có hiệu lực chưa cấp. Sau đó cấp cơ hội sửa hợp lệ và tạo biến cố mới cùng loại. | Chỉ một ngoại lệ chưa giải quyết cho cùng khóa phạm vi. Ngoại lệ thiếu thời lượng vẫn còn sau điều chỉnh kế hoạch nếu chưa khôi phục cơ hội. Ghi căn cứ khi giải quyết. Biến cố tái phát dùng bản ghi mới. |
| AT22.10 | Tạo ngoại lệ đăng ký chưa giải quyết khi hàng chờ xét duyệt rỗng. Thử kết thúc lớp trước và sau khi xử lý ngoại lệ. Thử song song ghi ngoại lệ với kết thúc lớp. | Chặn kết thúc khi còn ngoại lệ áp dụng. Kết thúc được sau khi ngoại lệ đã giải quyết và các điều kiện khác đạt. Thao tác cạnh tranh phải kiểm tra trạng thái nhất quán. |

## Ver12 · QĐ01

| Mã ca | Dữ liệu và thao tác | Kết quả mong đợi |
| --- | --- | --- |
| AT18.10 | Lớp Đang hoạt động thiếu GVHD khi đến lịch mở. Kiểm tra lại khi vẫn thiếu. | Chặn mở, báo nguyên nhân, chưa khóa cấu hình. Chỉ một ngoại lệ chưa mở của lớp. |
| AT18.11 | Bổ sung đủ người trước hạn lần đầu. Thử lại đúng thời điểm hạn. | Mở khi đủ điều kiện, ghi mốc thực tế, khóa cấu hình và giải quyết ngoại lệ cùng lúc. |
| AT18.12 | Hạn lần đầu 10/12, đủ người ngày 11/12, chưa có hồ sơ. Thử sửa bằng quyền Giảng viên rồi dùng quyền Phòng Giáo vụ. Thử mở theo lịch mới khi thiếu và khi đủ điều kiện. | Chỉ Phòng Giáo vụ điều chỉnh đợt chính. Ghi lịch trước/sau. Không cấp hạn gửi lại. Chỉ lần mở thành công mới giải quyết ngoại lệ. |
| AT18.13 | Đặt hạn lần đầu sau hạn hoàn tất gửi lại hoặc dời hạn xét duyệt đến đúng hạn tiến độ. Thử áp dụng nhánh chưa mở cho lớp đã mở. | Từ chối từng trường hợp, giữ lịch và mốc thực tế trước thao tác. |
| AT22.11 | Lịch cũ hết, lớp chưa từng mở, Sinh viên chưa có nhóm. Thử xác nhận chưa tham gia. | Chặn vì thiếu mốc mở thực tế, không lưu xác nhận. |
| AT22.12 | Lớp chưa từng mở, không còn hồ sơ chờ. Thử kết thúc đồng thời với điều chỉnh lịch. | Không kết thúc. Lịch thay đổi không thay thế mốc mở thực tế. |

## Ver12 · QĐ02

| Mã ca | Dữ liệu và thao tác | Kết quả mong đợi |
| --- | --- | --- |
| AT19.8 | Lớp 6 người, cấu hình 2–3. Đưa B là thành viên thường của nhóm nháp A, B, C ra khỏi lớp. | Còn 5 người chia được. Kết thúc lượt của B cùng cập nhật lớp, giữ A và C, đại diện và lịch sử. |
| AT19.9 | Đưa Trưởng nhóm A ra khỏi lớp khi nhóm nháp còn B, C. Chuyển cho B rồi thử lại. | Lần đầu chặn. Sau chuyển hợp lệ, cập nhật danh sách và giữ B làm đại diện duy nhất. |
| AT19.10 | Đưa Trưởng nhóm duy nhất ra khỏi lớp theo cách thông thường. Giải tán nhóm rồi thử lại. | Chặn trước giải tán. Sau giải tán hợp lệ, cho cập nhật khi đủ điều kiện, giữ lịch sử. |
| AT19.11 | Quyết định bắt buộc, Trưởng nhóm không thể thao tác. Thử chọn người ngoài, chọn người ở lại và trường hợp không còn ai. Thử thiếu căn cứ hoặc sai quyền. | Chỉ Phòng Giáo vụ có đủ căn cứ được chọn thành viên ở lại hoặc giải tán nếu không còn ai. Ghi lịch sử. Từ chối các nhánh sai, không tự chọn. |
| AT19.12 | Đưa người đang có lời mời chờ ra khỏi lớp, đồng thời thử chấp nhận lời mời. | Nếu cập nhật lớp trước, lời mời hết hiệu lực. Nếu đã chấp nhận trước, giữ lịch sử phản hồi và xử lý tư cách thành viên theo dữ liệu mới nhất. |
| AT18.14 | Cập nhật danh sách đồng thời với gửi lần đầu. Thử thêm trường hợp chuyển vai trò hoặc giải tán đồng thời. | Nếu gửi trước, bảo toàn thành viên khóa. Nếu cập nhật trước, xét lại quyền và sĩ số khi gửi. Không còn đại diện ngoài lớp hoặc thay đổi dở dang. |
