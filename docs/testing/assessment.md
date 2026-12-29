# Nghiệm thu · Trần Huy

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §7.2, 18.2 · 43 ca do Trần Huy chủ trì

Đọc [nhóm AT và cách đối chiếu](ACCEPTANCE_MATRIX.md), [hướng dẫn kiểm thử](TESTING_GUIDE.md) và [đặc tả UC](../business/modules/assessment.md). Thực hiện từng nhánh trong mỗi tình huống, ghi kết quả riêng. Với ca ver12, các điều kiện khác hợp lệ trừ khi ca chỉ rõ.

## Tình huống gốc theo số thứ tự mục 7.2

| Ca | STT | Tình huống cần kiểm chứng | Kết quả mong đợi |
| --- | ---: | --- | --- |
| AT09.1 | 18 | Sinh viên là thành viên chính thức, giữ vai trò thành viên thường, nộp tệp hợp lệ trong thời hạn | Nhận bài nếu đáp ứng trạng thái và điều kiện của mốc, lưu đúng người nộp và phiên bản |
| AT13.1 | 19 | Sinh viên ngoài nhóm nộp thay hoặc thành viên thường gửi đăng ký thay Trưởng nhóm | Từ chối theo phạm vi hoặc quyền thao tác |
| AT07.1 | 20 | Nộp đúng thời điểm mở, đúng hạn, đúng thời điểm đóng và sau đóng | Tại mở và hạn ghi đúng hạn. Tại đóng ghi trễ nếu đóng sau hạn. Sau đóng từ chối |
| AT07.2 | 21 | Lớp không nhận bài trễ | Hạn nộp bằng thời điểm đóng, bài tại thời điểm đó vẫn đúng hạn |
| AT07.3 | 22 | Gia hạn hợp lệ cho một nhóm | Ghi lịch sử, áp dụng lịch hiệu lực cho đúng nhóm. Lịch và kết quả phân loại của nhóm khác giữ nguyên |
| AT09.2 | 23 | Nộp lại phiên bản cuối kỳ sau lần nộp đầu | Tạo phiên bản mới trong thời gian nhận bài, giữ phiên bản trước. Sau khi khóa chấm thì từ chối |
| AT14.1 | 24 | Hai thành viên nộp đồng thời dựa trên cùng phiên bản hiện hành | Một thao tác được ghi nhận. Yêu cầu dựa trên phiên bản đã lỗi thời được báo xung đột |
| AT14.2 | 25 | Gửi lại cùng yêu cầu sau lỗi mạng hoặc lưu tệp thất bại | Gửi lặp không tạo bản ghi trùng. Lỗi lưu không sinh phiên bản hợp lệ hoặc chuyển trạng thái |
| AT09.3 | 26 | Đã có bài cuối kỳ nhưng chưa qua thời điểm đóng có hiệu lực hoặc đã đóng mà thiếu bài hợp lệ | Từ chối bắt đầu chấm |
| AT09.4 | 27 | Bài cuối kỳ hợp lệ được ghi nhận đúng thời điểm đóng, kể cả mốc đã gia hạn | Bài được xét khi chọn bản hợp lệ mới nhất. Chỉ bắt đầu chấm sau thời điểm đóng của nhóm |
| AT11.1 | 30 | Nhóm hai người có đủ 6 điểm hợp lệ, so với trường hợp thiếu 1 điểm | Chốt khi đủ 6 điểm đúng cặp Sinh viên và tiêu chí, nếu đáp ứng điều kiện còn lại. Từ chối khi thiếu |
| AT11.2 | 31 | Nhóm ba người có 8 trên 9 điểm, hoặc đủ 9 bản ghi nhưng có cặp không hợp lệ | Từ chối chốt. Chỉ chốt khi đủ cả 9 cặp với điểm hợp lệ và điều kiện còn lại được đáp ứng |
| AT10.2 | 32 | Điểm Tiến độ 8, Sản phẩm 9, Báo cáo 7 với trọng số mặc định | Điểm tổng kết 8,20 |
| AT23.1 | 33 | Trọng số mặc định, điểm Tiến độ 8,00, Sản phẩm 8,01 và Báo cáo 8,00 | Tổng trước làm tròn là 8,005. Điểm hiển thị là 8,01 |
| AT06.2 | 34 | Thay người hướng dẫn thông thường đồng thời với yêu cầu bắt đầu chấm của người cũ | Chỉ một thao tác trong cặp yêu cầu đáp ứng điều kiện trên trạng thái đã ghi nhận |
| AT06.3 | 35 | Thay người hướng dẫn khi đang chấm và người cũ không thể tiếp tục | Giữ bảng điểm và lịch sử, thu hồi quyền của người cũ. Người mới phải rà đủ điểm trước khi chốt. Từ chối chốt nếu chưa rà đủ |
| AT12.3 | 39 | Phòng Giáo vụ trả bảng điểm đã chốt mà thiếu lý do, hoặc trả với lý do hợp lệ | Thiếu lý do thì từ chối. Nếu hợp lệ, cùng lúc cập nhật hai trạng thái và ghi lịch sử |
| AT12.4 | 40 | Nhóm muốn nộp lại hoặc Giảng viên phụ trách muốn gia hạn sau khi bảng điểm bị trả | Từ chối, giữ phiên bản dùng để chấm và khóa nộp bài |
| AT12.5 | 41 | Giảng viên hướng dẫn điều chỉnh và chốt lại sau khi bảng điểm được trả | Giữ dữ liệu lần chốt trước, ghi lần chốt mới và đối chiếu được điểm thay đổi |
| AT12.6 | 42 | Công bố bảng điểm chưa chốt hoặc chỉ công bố một Sinh viên trong nhóm | Từ chối |
| AT12.7 | 43 | Công bố một bảng điểm hợp lệ khi các nhóm khác chưa chấm xong | Công bố được toàn bộ bảng điểm của đồ án đủ điều kiện |
| AT12.8 | 44 | Hai yêu cầu công bố hoặc yêu cầu công bố và trả lại cùng nhắm một lần chốt | Tối đa một chuyển trạng thái thành công, hai trạng thái và lịch sử khớp |
| AT12.9 | 45 | Yêu cầu trả lại hoặc công bố cũ đến sau khi có lần chốt mới | Từ chối áp dụng yêu cầu cũ vào lần chốt mới |
| AT22.2 | 50 | Thiếu bài cuối kỳ sau khi đã hết thời gian nhận bài có hiệu lực, không còn ngoại lệ và Giảng viên hướng dẫn đã đủ định mức | Khi xác nhận Không hoàn thành, giải phóng phân công khỏi định mức. Không sinh điểm 0 hay kết quả Trượt |
| AT22.3 | 52 | Cố xác nhận Không hoàn thành cho hồ sơ đã nộp cuối kỳ hợp lệ, đang chấm, đã chốt hoặc đã công bố | Từ chối và giữ trạng thái, bảng điểm và lịch sử tương ứng |
| AT07.4 | 53 | Gia hạn và xác nhận Không hoàn thành do thiếu bài cuối kỳ xảy ra gần như đồng thời | Kiểm tra lại lịch có hiệu lực và trạng thái. Nếu gia hạn đã có hiệu lực, không xác nhận do thiếu bài khi thời điểm đóng mới chưa qua. Nếu hồ sơ đã kết thúc, từ chối gia hạn |
| AT09.5 | 74 | Nhóm đã nộp cuối kỳ, mốc tiến độ còn mở và chưa bắt đầu chấm | Cho nộp tiến độ nếu đáp ứng quyền, hạn và điều kiện phiên bản. Hồ sơ vẫn Đã nộp cuối kỳ. |
| AT09.6 | 75 | Nhóm thiếu một báo cáo tiến độ và nộp cuối kỳ đúng điều kiện | Tiếp nhận bài cuối kỳ. GVHD có lịch sử bài tiến độ để đánh giá. |
| AT07.6 | 76 | Mốc đã có bài nộp, người phụ trách muốn xóa hoặc đổi loại mốc | Từ chối. Kéo dài đúng nghiệp vụ vẫn có thể thực hiện khi đủ điều kiện. |
| AT07.7 | 77 | Gia hạn đúng hạn đến 15/12 hoặc chỉ mở rộng tiếp nhận trễ đến 15/12, hạn cũ 10/12, nhóm nộp ngày 14/12 sau quyết định | Trường hợp thứ nhất ghi đúng hạn. Trường hợp thứ hai ghi trễ. |
| AT07.8 | 78 | Nhóm đã có đóng nhận bài 17/12, lịch chung mới chỉ kéo dài đến 15/12 | Duy trì quyền nộp của nhóm đến 17/12 nếu lịch có hiệu lực vẫn đáp ứng thứ tự mốc. |
| AT07.9 | 79 | Gia hạn chung khi một nhóm đã bắt đầu chấm và nhóm khác chưa chấm | Áp dụng cho nhóm đủ điều kiện. Không thay phiên bản, căn cứ chấm hoặc quyền nộp của nhóm đã khóa. |
| AT07.11 | 81 | Bài đã được ghi nhận nộp trễ, nhóm được gia hạn đúng hạn sau đó | Giữ phân loại phiên bản cũ. Lần nộp mới dùng lịch có hiệu lực mới. |
| AT10.3 | 82 | Lớp dùng trọng số 30%, 40%, 30%, điểm tương ứng 8, 9, 7 | Điểm tổng kết là 8,10. |
| AT07.12 | 96 | Giảng viên phụ trách lớp gia hạn nộp đúng hạn hoặc mở rộng nhận bài trễ cho cả lớp trong phạm vi kế hoạch | Cho phép khi đủ điều kiện và lưu phạm vi, lý do, người thực hiện, thời điểm, mốc trước và sau. Bảo toàn quyền và khóa hiện có. |

## Bổ sung ver11

| Ca bổ sung | Dữ liệu và thao tác | Kết quả mong đợi |
| --- | --- | --- |
| AT06.7 | Thay GVHD khi đã nhập một phần điểm. Thử chốt trước khi nhập đủ cặp và trước khi rà soát đủ. | Giữ điểm cũ, người nhập và bài được khóa. Chỉ chốt khi đủ cặp và đủ căn cứ rà soát của phân công hiện hành. |
| AT06.8 | Thay khi đã đủ điểm. Người mới xác nhận giữ một điểm và điều chỉnh một điểm khác. Thay thêm lần nữa và gửi yêu cầu ghi trễ từ phân công cũ. | Giữ người nhập của điểm được xác nhận, cập nhật người nhập ở điểm điều chỉnh. Rà soát theo đúng phân công mới nhất. Chặn yêu cầu ghi từ phân công cũ. |
| AT06.9 | Chốt, trả lại, thay GVHD đặc biệt và thử chốt lại trước và sau khi rà đủ cặp. | Giữ bản chốt trước, bài chấm và khóa. Bản chốt mới truy đúng người chốt, phân công và người nhập. |

## Ver12 · QĐ03

| Mã ca | Dữ liệu và thao tác | Kết quả mong đợi |
| --- | --- | --- |
| AT07.14 | Đóng cuối kỳ 10/12, phân công lần đầu 12/12. Thử chỉ mở rộng nhận trễ, sau đó cấp hạn đúng hạn mới và điều chỉnh các mốc bị ảnh hưởng. | Chỉ mở rộng nhận trễ chưa giải quyết ngoại lệ. Bắt buộc có lịch hợp lệ. Vượt kế hoạch phải qua Phòng Giáo vụ. |
| AT22.13 | Đã phân công sau đóng, chưa khôi phục cơ hội nộp. Thử xác nhận thiếu bài, kể cả lúc đang điều chỉnh lịch. | Chặn xác nhận Không hoàn thành do thiếu bài. Đóng ngoại lệ điều phối không xóa ngoại lệ thời gian. Kiểm tra lại lịch khi ghi. |
| AT07.15 | Hạn riêng mới 26/12 lúc 18 giờ, đóng 28/12 lúc 18 giờ. Thử nộp đúng hạn và sau hạn một phút. | Đúng 18 giờ ngày 26/12 ghi đúng hạn. Sau một phút ghi trễ. Giữ phân loại bản cũ. |
| AT22.14 | Đã bảo đảm cơ hội nộp, hết ngoại lệ, nhóm Đang thực hiện chưa có bài cuối kỳ. Xác nhận thiếu bài đúng lúc đóng rồi sau đó. | Đúng lúc đóng còn được nộp. Sau đóng, cho Giảng viên phụ trách xác nhận khi đủ điều kiện và có lý do. Không tự kết thúc hoặc gán điểm. |
| AT07.16 | Điều chỉnh riêng nhóm A sau phân công muộn. Đối chiếu nhóm B cùng lớp và hồ sơ đã bắt đầu chấm hoặc kết thúc. | Chỉ thay lịch hiệu lực của A. B giữ lịch. Không mở lại quyền nộp hoặc thay phiên bản đã khóa. |
