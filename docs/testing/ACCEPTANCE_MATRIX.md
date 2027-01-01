# Ma trận nghiệm thu

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §7.2, 18 · Phân công 5.0

## Tìm ca theo người chủ trì

| Phụ trách | Danh mục ca nghiệm thu |
| --- | --- |
| Trần Huy | [assessment.md](assessment.md) |
| Nguyễn Đức Vinh | [registration.md](registration.md) |
| Trần Thảo Nhi | [academic.md](academic.md) |

Trong các nhóm còn lại ở mục 18.1, Huy chủ trì AT08 về tệp, Nhi chủ trì AT15 về CSV và AT17 về tài khoản. AT01 về dựng ứng dụng và AT16 về sao lưu, khôi phục là kiểm tra chung của cả nhóm.

## 18. Kiểm thử và nghiệm thu

### 18.1. Danh mục AT

Các tình huống mục 7.2 dùng để kiểm chứng đặc tả. Các AT dưới đây là kịch bản nghiệm thu dự kiến. Mỗi nhóm AT có thể triển khai thành nhiều phép thử. Ghi cấu hình, đầu vào, bước chạy, kết quả thực tế và bằng chứng khi có bản thực thi.

| Mã | Dữ liệu và thao tác | Kết quả mong đợi |
| --- | --- | --- |
| AT01 | Từ bộ bàn giao sạch, dựng PostgreSQL rỗng, nạp migration, seed và mở trang đăng nhập theo README. | Chạy được với dữ liệu demo và đăng nhập theo quyền mẫu. |
| AT02 | Một Sinh viên chấp nhận hai lời mời cùng lớp đồng thời. Lặp với thao tác khóa, đầy hoặc giải tán nhóm. | Tối đa một lượt gia nhập thành công. Lời mời chờ mất điều kiện chuyển đúng trạng thái, toàn vẹn nhóm được giữ. |
| AT03 | Nhóm một người gửi trong lớp mặc định 2–3, sau đó nhóm đủ người gửi. Tạo tình huống 40 người với 12 nhóm ba người đã khóa, nhóm ba trong bốn người còn lại gửi hợp lệ. | Nhóm sai sĩ số bị chặn. Nhóm hợp lệ khóa khi gửi. Tình huống lẻ vẫn nhận và cảnh báo một Sinh viên còn lại. |
| AT04 | Yêu cầu sửa có lý do, thông báo, hạn hợp lệ rồi gửi lại và duyệt. Thử thông báo trễ khiến thời lượng còn thiếu. Thử lưu nháp đề xuất riêng và xem lịch sử trước khi gửi lại. | Giữ bản sao và lịch sử. Thời lượng được kiểm tra từ thông báo. Hạn thiếu thời lượng vào nhánh phù hợp. Giữ bản nháp, bản sao và phản hồi đúng nhóm. |
| AT05 | Hai nhóm được duyệt đồng thời cho cùng đề tài. Thử hồ sơ Yêu cầu sửa bị mất đề tài, một ca còn đủ thời gian và một ca cuối đợt thiếu thời gian. Thử thiếu đề tài có sẵn và cố đổi đề tài đã duyệt. | Duyệt tối đa một nhóm. Hồ sơ bị mất chỗ chuyển Từ chối khi có hạn hợp lệ hoặc được xử lý ngoại lệ. Lưu đủ các quyết định. Tiếp nhận đề xuất riêng hợp lệ và giữ khóa đề tài đã duyệt. |
| AT06 | Phân công sai lớp, hết định mức, cạnh tranh phân công, thay thường sát lúc bắt đầu chấm, thay đặc biệt khi đang chấm. Thử thiếu GVHD đủ định mức, thay nhiều lần, giữ hoặc điều chỉnh điểm và chốt lại. Thử phân công muộn do tổ chức, xác minh riêng thời gian nộp. | Từ chối thao tác sai điều kiện. Chỉ một phân công hiệu lực. Thay đặc biệt giữ bảng và bài khóa, quyền người cũ hết hiệu lực, người mới rà đủ điểm trước chốt. Giữ hồ sơ Đã duyệt khi thiếu người. Rà soát và chốt theo đúng phân công và giữ nguồn gốc điểm. Giữ ngoại lệ thời gian nếu chưa có căn cứ giải quyết. |
| AT07 | Thử trước mở, đúng mở/hạn/đóng và sau đóng. So sánh gia hạn đúng hạn và kéo dài nhận trễ theo lớp/nhóm, kể cả khi nhóm đã chấm. Thử thiếu mốc tiến độ, nhiều mốc cuối kỳ, sai thứ tự đóng và xóa hoặc đổi loại mốc đã có bài. Thử khôi phục cơ hội đúng hạn sau phân công muộn. | Phân loại theo lịch hiệu lực. Bảo toàn lịch riêng muộn hơn, phân loại phiên bản cũ và khóa của hồ sơ đã chấm. Từ chối lịch không hợp lệ và thao tác xóa hoặc đổi loại mốc đã có bài. Lịch mới phải cho phép nộp đúng hạn khi nhóm mất cơ hội do tổ chức. |
| AT08 | Tệp vượt 20 MiB, sai định dạng, tên tệp bất thường và yêu cầu tải tệp nhóm khác. | Từ chối tệp sai hoặc truy cập sai quyền. Tên lưu lấy từ hệ thống. |
| AT09 | Nộp cuối kỳ v1/v2, vẫn còn mốc tiến độ, thử chấm khi chưa qua thời điểm đóng, nộp sát thời điểm đóng và thử nộp sau khóa. | Cho nộp tiến độ nếu đủ điều kiện. Chấm sau đóng, chọn bản hợp lệ mới nhất, mở lại dùng cùng bảng và khóa nộp. |
| AT10 | Điểm 8, 9, 7 với trọng số 20/50/30. Thử thêm trọng số 30/40/30 và cấu hình trọng số sai. | Lần lượt 8,20 và 8,10. Từ chối trọng số không hợp lệ. |
| AT11 | Thử nhóm hai/ba người với đủ hoặc thiếu cặp, 10,01 và đủ số bản ghi nhưng có cặp sai. | Chốt được nếu đủ đúng 6/9 cặp và các điều kiện còn lại. Từ chối ca sai. Giữ kín điểm cá nhân trước công bố. |
| AT12 | PGV xem bảng đã chốt, trả lại có lý do, GVHD chốt lại rồi PGV công bố. Kiểm tra sai quyền, công bố từng người, gửi lặp, lần chốt cũ và trả–công bố đồng thời. Đối chiếu tra cứu theo từng vai trò trước và sau công bố. | Giữ lịch sử từng lần chốt và khóa bài. Chỉ một chuyển trạng thái thành công cho lần chốt tương ứng. Kết quả chính thức lấy từ lần chốt công bố. Hiển thị trạng thái và kết quả theo đúng quyền và lần chốt. |
| AT13 | Đổi đối tượng truy cập sang lớp, nhóm, đồ án, tệp hoặc điểm cá nhân ngoài phạm vi. Thử quyền kiêm nhiệm, GVHD cũ và GVHD cuối cùng. Thử tra cứu tình trạng nộp hoặc tiêu chí của lớp ngoài phạm vi và sửa trọng số bằng quyền Sinh viên. | Từ chối ngoài phạm vi trên cả đọc, ghi và tải. Áp đúng quyền lịch sử và quyền phát sinh từ phân công hợp lệ. Chặn yêu cầu ngoài phạm vi và yêu cầu sửa của Sinh viên. |
| AT14 | Nộp đồng thời từ cùng phiên bản, gửi lại sau đứt kết nối, lỗi kho tệp, lỗi giao dịch. | Báo xung đột phiên bản khi phù hợp. Gửi lặp giữ một lượt. Thất bại một phần không có bản ghi hợp lệ giả, tệp mồ côi xử lý an toàn. |
| AT15 | Xuất kết quả có giá trị ô bắt đầu bằng dấu có thể bị diễn giải thành công thức. Thử vai trò ngoài quyền xuất. | CSV chứa dữ liệu công bố đúng phạm vi và ô dữ liệu không bị thực thi như công thức. Từ chối sai quyền. |
| AT16 | Sao lưu và phục hồi PostgreSQL và kho tệp mẫu sang môi trường sạch. | Đăng nhập, xem lịch sử, tải đúng bài và xem đúng kết quả công bố. |
| AT17 | Cấp lại mật khẩu tạm, thử dùng chức năng trước khi đổi, thử biên 10/15 ký tự có chữ số và giá trị ngoài biên (9/16 ký tự, thiếu chữ số, > 72 byte UTF-8), hết phiên không hoạt động, khóa tài khoản đang dùng. | Chỉ người có quyền thực hiện. Áp giới hạn 10–15 ký tự có ít nhất 1 chữ số (tối đa 72 byte UTF-8) và hạn phiên. Chặn tác nghiệp nếu chưa đổi mật khẩu tạm hoặc tài khoản bị khóa. |
| AT18 | Tạo/sửa danh mục và lớp. Thử 39/40 Sinh viên với sĩ số 3–3, thiếu người phụ trách, năng lực 10/20/30 với lớp 60 người nhóm 2–3, thay phụ trách, thay đổi danh sách sau khóa và kiểm tra lại khi mở. Thử Sinh viên xem tiêu chí khi chưa có nhóm và sau khi đã khóa. Thử đợt chưa mở quá hạn và cập nhật danh sách có thành viên nhóm nháp. | Chặn hoặc cảnh báo đúng điều kiện. Khóa cấu hình khi mở, giữ phân công hướng dẫn khi thay phụ trách và bảo toàn thành viên đã khóa. Cho xem đúng cấu hình trong phạm vi lớp. Không ghi mở khi chỉ đổi lịch. Đồng bộ tư cách nhóm nháp và danh sách. |
| AT19 | Tạo, chuyển đại diện, rời/loại, giải tán nhóm nháp một và nhiều thành viên. Thử đổi thành viên sau khóa, thay đại diện trong trường hợp đặc biệt và tham gia lại nhóm khác sau giải tán. Thử mất tư cách trong lớp và ngoại lệ đại diện trước khóa. | Giữ đúng tư cách, khóa, lịch sử và trạng thái lời mời. Giải phóng lượt hiện hành khi rời/giải tán hợp lệ. |
| AT20 | Thử đúng hạn và sau hạn, gửi đồng thời dẫn đến lẻ nhóm, thông báo đủ đúng thời lượng hoặc thiếu, gia hạn cạnh tranh với xác nhận Không hoàn thành, xét cuối đợt đủ và thiếu từng điều kiện. Kiểm tra cảnh báo lẻ nhóm, hồ sơ chưa xét và ngoại lệ trên màn hình theo dõi. | Áp hạn có hiệu lực. Cảnh báo lẻ nhóm khi nhận hồ sơ hợp lệ. Chỉ xác nhận xét cuối đợt khi đủ sáu điều kiện, giữ căn cứ liên quan. Hệ thống tiếp tục theo dõi hồ sơ chưa xét hoặc còn ngoại lệ. Hiển thị đúng tình trạng, giữ căn cứ xử lý ngoại lệ và phân biệt cảnh báo. |
| AT21 | Phản hồi phiên bản, thử sai phạm vi hoặc hết hiệu lực phân công. Tra cứu GVHD cuối cùng, theo dõi lớp, cảnh báo và trạng thái chấm theo từng tác nhân. | Phản hồi đúng phiên bản và thời gian. Thống kê đúng phạm vi, giữ quyền đọc lịch sử và không lộ dữ liệu điểm ngoài quyền. |
| AT22 | Kết thúc nhóm thiếu bài hoặc không thể tiếp tục theo nguồn hợp lệ. Thử Sinh viên chưa tham gia, hồ sơ Nháp giải tán, hồ sơ Đã chốt chưa công bố, ngoại lệ chưa xử lý và kết thúc lớp cạnh tranh thao tác ghi. Thử kết thúc khi hàng chờ đã rỗng nhưng ngoại lệ còn tồn tại, rồi xử lý và thử lại. Thử thiếu mốc mở thực tế và thiếu cơ hội nộp do chậm phân công. | Chỉ đóng các hồ sơ đủ điều kiện. Kết thúc phân công, không sinh điểm 0. Đối chiếu đủ từng Sinh viên, từ chối kết thúc nếu còn việc, lớp đã kết thúc chỉ tra cứu theo quyền. Đối chiếu căn cứ giải quyết trước khi kết thúc lớp. Chặn đúng từng căn cứ ở mục 3.13 và 3.15. |
| AT23 | Trọng số 20/50/30, điểm 8,00, 8,01 và 8,00. | Tổng trước làm tròn 8,005, làm tròn nửa lên được 8,01. |

### 18.2. Ca nghiệm thu chi tiết và đối chiếu tình huống gốc

Trong bản gốc, ba bảng của §18.2 lần lượt ghi ánh xạ 102 tình huống, 10 ca bổ sung ver11 và 18 ca bổ sung ver12. Mỗi mã con là một ca độc lập thuộc nhóm AT cùng mã gốc. Thực hiện mọi nhánh của từng tình huống và ghi kết quả riêng.

Bảng ánh xạ sau bảng phân công giữ thứ tự tình huống của §7.2. Tại mỗi tệp người chủ trì, cột Ca ghép mã từ §18.2 với nguyên văn dữ liệu và kết quả mong đợi của §7.2. Các bảng bổ sung ver11 và ver12 nằm sau các ca gốc trong cùng tệp.

| Nhóm AT | [Trần Huy](assessment.md) | [Nguyễn Đức Vinh](registration.md) | [Trần Thảo Nhi](academic.md) |
| --- | --- | --- | --- |
| AT01 | Chung | Chung | Chung |
| AT02 | — | AT02.1, AT02.2 | — |
| AT03 | — | AT03.1, AT03.2, AT03.3, AT03.4, AT03.5, AT03.6 | — |
| AT04 | — | AT04.1, AT04.2, AT04.3, AT04.4, AT04.5, AT04.6, AT04.7, AT04.8, AT04.9, AT04.10 | — |
| AT05 | — | AT05.1, AT05.2, AT05.3, AT05.4, AT05.5, AT05.6 | — |
| AT06 | AT06.2, AT06.3, AT06.7, AT06.8, AT06.9 | AT06.1, AT06.4, AT06.5, AT06.10 | AT06.6 |
| AT07 | AT07.1, AT07.2, AT07.3, AT07.4, AT07.6, AT07.7, AT07.8, AT07.9, AT07.11, AT07.12, AT07.14, AT07.15, AT07.16 | — | AT07.5, AT07.10, AT07.13 |
| AT08 | Toàn nhóm AT | — | — |
| AT09 | AT09.1, AT09.2, AT09.3, AT09.4, AT09.5, AT09.6 | — | — |
| AT10 | AT10.2, AT10.3 | — | AT10.1 |
| AT11 | AT11.1, AT11.2 | — | — |
| AT12 | AT12.3, AT12.4, AT12.5, AT12.6, AT12.7, AT12.8, AT12.9 | — | AT12.1, AT12.2, AT12.10 |
| AT13 | AT13.1 | — | AT13.2, AT13.3, AT13.4 |
| AT14 | AT14.1, AT14.2 | — | — |
| AT15 | — | — | Toàn nhóm AT |
| AT16 | Chung | Chung | Chung |
| AT17 | — | — | Toàn nhóm AT |
| AT18 | — | — | AT18.1, AT18.2, AT18.3, AT18.4, AT18.5, AT18.6, AT18.7, AT18.8, AT18.9, AT18.10, AT18.11, AT18.12, AT18.13, AT18.14 |
| AT19 | — | AT19.1, AT19.2, AT19.4, AT19.5, AT19.6, AT19.7 | AT19.3, AT19.8, AT19.9, AT19.10, AT19.11, AT19.12 |
| AT20 | — | AT20.1, AT20.2, AT20.3, AT20.5, AT20.6, AT20.7, AT20.8, AT20.9, AT20.10 | AT20.4, AT20.11 |
| AT21 | — | — | AT21.1 |
| AT22 | AT22.2, AT22.3, AT22.13, AT22.14 | AT22.1, AT22.5, AT22.6, AT22.7 | AT22.4, AT22.8, AT22.9, AT22.10, AT22.11, AT22.12 |
| AT23 | AT23.1 | — | — |

## Ánh xạ 102 tình huống gốc

| Tình huống mục 7.2 | Ca nghiệm thu | Cách đối chiếu |
| ---: | --- | --- |
| 1 | AT03.1 | Nhóm hai người gửi đăng ký với cấu hình 2–3 và số Sinh viên còn lại vẫn chia nhóm được. |
| 2 | AT03.2 | Nhóm đủ ba người và chưa từng gửi. |
| 3 | AT03.3 | Nhóm một người gửi đăng ký với cấu hình 2–3. |
| 4 | AT03.4 | Lớp 40 người đã khóa 12 nhóm ba người. Ba trong bốn Sinh viên còn lại gửi lần đầu hợp lệ, Sinh viên còn lại không tham gia. |
| 5 | AT03.5 | Lớp 41 người đã khóa 12 nhóm ba người. Một nhóm ba người trong năm Sinh viên còn lại gửi lần đầu hợp lệ. |
| 6 | AT03.6 | Trong bảy Sinh viên chưa khóa, hai nhóm ba người không trùng thành viên gửi lần đầu đồng thời với cấu hình 2–3 và đều đủ điều kiện. |
| 7 | AT19.1 | Cố thay đổi thành viên sau khi hồ sơ bị yêu cầu sửa hoặc từ chối. |
| 8 | AT19.2 | Trưởng nhóm không thể tiếp tục đại diện, Phòng Giáo vụ chỉ định một thành viên hiện có trước giai đoạn chấm với lý do hợp lệ. |
| 9 | AT19.3 | Sinh viên rút học phần sau khi khóa nhóm. |
| 10 | AT20.1 | Trưởng nhóm gửi lần đầu ngay tại hạn chung, rồi xét trường hợp sau hạn. |
| 11 | AT04.1 | Giảng viên yêu cầu sửa sau hạn đăng ký lần đầu và nhóm còn đủ thời lượng gửi lại trước hạn hoàn tất gửi lại. |
| 12 | AT04.2 | Quyết định yêu cầu sửa được ghi nhận sớm đến mức thời điểm quyết định cộng thời lượng gửi lại vẫn trước hạn lần đầu. |
| 13 | AT04.3 | Nhóm chọn hoặc đề xuất đề tài khác sau quyết định Từ chối có hạn gửi lại hợp lệ. |
| 14 | AT05.1 | Hai yêu cầu duyệt đề tài được gửi đồng thời cho hai nhóm. |
| 15 | AT05.4 | Tạo lớp thiếu đề tài có sẵn và nhóm đủ điều kiện, gửi đề xuất riêng. Hệ thống cảnh báo thiếu đề tài và vẫn tiếp nhận đề xuất hợp lệ. |
| 16 | AT18.1 | Chỉ định thêm Giảng viên phụ trách khi lớp đã có người phụ trách. |
| 17 | AT06.1 | Giảng viên đã có 10 đồ án tính định mức trong cùng lớp. |
| 18 | AT09.1 | Sinh viên là thành viên chính thức, giữ vai trò thành viên thường, nộp tệp hợp lệ trong thời hạn. |
| 19 | AT13.1 | Sinh viên ngoài nhóm nộp thay hoặc thành viên thường gửi đăng ký thay Trưởng nhóm. |
| 20 | AT07.1 | Nộp đúng thời điểm mở, đúng hạn, đúng thời điểm đóng và sau đóng. |
| 21 | AT07.2 | Lớp không nhận bài trễ. |
| 22 | AT07.3 | Gia hạn hợp lệ cho một nhóm. |
| 23 | AT09.2 | Nộp lại phiên bản cuối kỳ sau lần nộp đầu. |
| 24 | AT14.1 | Hai thành viên nộp đồng thời dựa trên cùng phiên bản hiện hành. |
| 25 | AT14.2 | Gửi lại cùng yêu cầu sau lỗi mạng hoặc lưu tệp thất bại. |
| 26 | AT09.3 | Đã có bài cuối kỳ nhưng chưa qua thời điểm đóng có hiệu lực hoặc đã đóng mà thiếu bài hợp lệ. |
| 27 | AT09.4 | Bài cuối kỳ hợp lệ được ghi nhận đúng thời điểm đóng, kể cả mốc đã gia hạn. |
| 28 | AT10.1 | Cấu hình có trọng số bằng 0 hoặc tổng khác 100%. |
| 29 | AT18.2 | Đổi sĩ số hoặc trọng số sau khi lớp đã mở đăng ký. |
| 30 | AT11.1 | Nhóm hai người có đủ 6 điểm hợp lệ, so với trường hợp thiếu 1 điểm. |
| 31 | AT11.2 | Nhóm ba người có 8 trên 9 điểm, hoặc đủ 9 bản ghi nhưng có cặp không hợp lệ. |
| 32 | AT10.2 | Điểm Tiến độ 8, Sản phẩm 9, Báo cáo 7 với trọng số mặc định. |
| 33 | AT23.1 | Trọng số mặc định, điểm Tiến độ 8,00, Sản phẩm 8,01 và Báo cáo 8,00. |
| 34 | AT06.2 | Thay người hướng dẫn thông thường đồng thời với yêu cầu bắt đầu chấm của người cũ. |
| 35 | AT06.3 | Thay người hướng dẫn khi đang chấm và người cũ không thể tiếp tục. |
| 36 | AT06.4 | Yêu cầu thay người hướng dẫn khi bảng điểm đã chốt, hoặc sau khi đã công bố. |
| 37 | AT12.1 | Giảng viên phụ trách kiêm nhiệm hoặc Giảng viên hướng dẫn yêu cầu công bố. Giảng viên hướng dẫn đề nghị tự hủy chốt. |
| 38 | AT12.2 | Phòng Giáo vụ yêu cầu nhập, sửa hoặc xem chi tiết điểm nháp, kể cả nháp sau trả lại. |
| 39 | AT12.3 | Phòng Giáo vụ trả bảng điểm đã chốt mà thiếu lý do, hoặc trả với lý do hợp lệ. |
| 40 | AT12.4 | Nhóm muốn nộp lại hoặc Giảng viên phụ trách muốn gia hạn sau khi bảng điểm bị trả. |
| 41 | AT12.5 | Giảng viên hướng dẫn điều chỉnh và chốt lại sau khi bảng điểm được trả. |
| 42 | AT12.6 | Công bố bảng điểm chưa chốt hoặc chỉ công bố một Sinh viên trong nhóm. |
| 43 | AT12.7 | Công bố một bảng điểm hợp lệ khi các nhóm khác chưa chấm xong. |
| 44 | AT12.8 | Hai yêu cầu công bố hoặc yêu cầu công bố và trả lại cùng nhắm một lần chốt. |
| 45 | AT12.9 | Yêu cầu trả lại hoặc công bố cũ đến sau khi có lần chốt mới. |
| 46 | AT13.2 | Sinh viên xem điểm trước công bố hoặc xem điểm người khác sau công bố. |
| 47 | AT12.10 | Phòng Giáo vụ muốn trả lại bảng điểm đã công bố, hoặc Sinh viên đề nghị xem xét kết quả. |
| 48 | AT20.2 | Đã qua hạn đăng ký lần đầu hoặc hạn gửi lại có hiệu lực, hồ sơ có trạng thái nguồn phù hợp, chưa gửi và đã xử lý các ngoại lệ liên quan. |
| 49 | AT22.1 | Hồ sơ Đã duyệt không thể tiếp tục hoặc hồ sơ Đang thực hiện dừng triển khai. |
| 50 | AT22.2 | Thiếu bài cuối kỳ sau khi đã hết thời gian nhận bài có hiệu lực, không còn ngoại lệ và Giảng viên hướng dẫn đã đủ định mức. |
| 51 | AT20.3 | Đã hết hạn chung nhưng hồ sơ Đã gửi đăng ký vẫn chưa được xét duyệt. |
| 52 | AT22.3 | Cố xác nhận Không hoàn thành cho hồ sơ đã nộp cuối kỳ hợp lệ, đang chấm, đã chốt hoặc đã công bố. |
| 53 | AT07.4 | Gia hạn và xác nhận Không hoàn thành do thiếu bài cuối kỳ xảy ra gần như đồng thời. |
| 54 | AT18.3 | Thay Giảng viên phụ trách lớp khi nhiều phân công hướng dẫn đang hiệu lực. |
| 55 | AT18.4 | Đưa lớp vào hoạt động khi thiếu Giảng viên phụ trách, chưa có danh sách Sinh viên hoặc bộ tiêu chí không hợp lệ. |
| 56 | AT18.5 | Cấu hình 3–3 cho lớp 39 người, so với lớp 40 người. |
| 57 | AT18.6 | Lớp đã được đưa vào hoạt động nhưng đến giờ mở đăng ký bị thiếu nguồn lực. |
| 58 | AT18.7 | Bổ sung hoặc rút một Sinh viên làm số Sinh viên còn lại không chia được sau khi khóa nhóm. |
| 59 | AT18.8 | Lớp 60 người, nhóm 2–3 người, định mức còn 10, 20 hoặc 30. |
| 60 | AT06.5 | Dùng hồ sơ Đã duyệt khi mọi GVHD trong lớp đã hết định mức. Thử phân công và thử xác nhận Không hoàn thành chỉ vì thiếu người. Giữ hồ sơ Đã duyệt, cảnh báo và theo dõi điều phối. |
| 61 | AT04.4 | Giảng viên yêu cầu sửa nhiều lần gần hết hạn hoàn tất gửi lại. |
| 62 | AT04.5 | Giảng viên xét duyệt lần đầu sát hạn khiến nhóm chưa có đủ thời lượng sửa và đã có gia hạn riêng hợp lệ. |
| 63 | AT20.4 | Giảng viên phụ trách lớp muốn cấp hạn gửi lại riêng nhưng phải điều chỉnh hạn xét duyệt chung hoặc lịch nộp tiếp theo. |
| 64 | AT22.4 | Lớp không còn hồ sơ chờ nhưng vẫn còn một ngoại lệ đăng ký chưa xử lý. |
| 65 | AT19.4 | Trưởng nhóm muốn rời nhóm nháp nhiều thành viên khi nhóm còn hoạt động. |
| 66 | AT19.5 | Trưởng nhóm duy nhất xác nhận giải tán nhóm nháp. |
| 67 | AT19.6 | Trưởng nhóm giải tán nhóm nháp có nhiều thành viên. |
| 68 | AT02.1 | Sinh viên chấp nhận đồng thời hai lời mời trong cùng lớp. |
| 69 | AT02.2 | Chấp nhận lời mời đồng thời với khóa, giải tán hoặc nhóm đạt sĩ số tối đa. |
| 70 | AT19.7 | Trưởng nhóm muốn tiếp tục mời người sau khi hồ sơ Nháp đã bị xác nhận Không hoàn thành. |
| 71 | AT05.2 | Nhóm đang Yêu cầu sửa, đề tài được duyệt cho nhóm khác và còn đủ thời lượng để chọn lại. |
| 72 | AT05.5 | Thử đổi trực tiếp đề tài của hồ sơ đã duyệt. Từ chối và giữ đề tài, quyết định và lịch sử. |
| 73 | AT07.5 | Thử riêng khi thiếu mốc tiến độ, có hai mốc cuối kỳ hoặc mốc tiến độ đóng sau mốc cuối kỳ. Chặn đưa vào hoạt động hoặc mở đăng ký do lịch không hợp lệ. |
| 74 | AT09.5 | Nhóm đã nộp cuối kỳ, mốc tiến độ còn mở và chưa bắt đầu chấm. |
| 75 | AT09.6 | Nhóm thiếu một báo cáo tiến độ và nộp cuối kỳ đúng điều kiện. |
| 76 | AT07.6 | Thử xóa hoặc đổi loại mốc đã có bài, rồi thử kéo dài đúng nghiệp vụ. Chặn xóa và đổi loại. Cho kéo dài hợp lệ, giữ mốc và dữ liệu bài đã nộp. |
| 77 | AT07.7 | Gia hạn đúng hạn đến 15/12 hoặc chỉ mở rộng tiếp nhận trễ đến 15/12, hạn cũ 10/12, nhóm nộp ngày 14/12 sau quyết định. |
| 78 | AT07.8 | Nhóm đã có đóng nhận bài 17/12, lịch chung mới chỉ kéo dài đến 15/12. |
| 79 | AT07.9 | Gia hạn chung khi một nhóm đã bắt đầu chấm và nhóm khác chưa chấm. |
| 80 | AT07.10 | Gia hạn mốc tiến độ vượt thời điểm đóng cuối kỳ có hiệu lực. |
| 81 | AT07.11 | Bài đã được ghi nhận nộp trễ, nhóm được gia hạn đúng hạn sau đó. |
| 82 | AT10.3 | Lớp dùng trọng số 30%, 40%, 30%, điểm tương ứng 8, 9, 7. |
| 83 | AT06.6 | Khóa tài khoản GVHD đang chấm khi chưa có người thay đủ điều kiện. Chặn truy cập tài khoản bị khóa. Giữ hồ sơ, bảng Nháp và bài đã khóa để tiếp tục điều phối. |
| 84 | AT21.1 | Đồ án Hoàn thành có GVHD cuối cùng và có GVHD từng bị thay. |
| 85 | AT22.5 | Đồ án Đang thực hiện có phân công hướng dẫn còn hiệu lực được Giảng viên phụ trách lớp xác nhận Không hoàn thành theo đúng điều kiện nghiệp vụ. |
| 86 | AT22.6 | Sinh viên đã rời nhóm nháp và hiện chưa có nhóm sau khi hết đăng ký, không còn ngoại lệ. |
| 87 | AT22.7 | Sinh viên đã được đối chiếu qua nhóm Không hoàn thành. |
| 88 | AT22.8 | Còn hồ sơ đã nộp cuối kỳ chưa chấm, bảng điểm đã chốt chưa công bố hoặc Sinh viên chưa được đối chiếu. |
| 89 | AT22.9 | Xác nhận kết thúc lớp xảy ra đồng thời với thao tác ghi nghiệp vụ của lớp. |
| 90 | AT20.5 | Giảng viên xét duyệt lần đầu sau hạn hoàn tất gửi lại và phát hiện hồ sơ cần sửa. |
| 91 | AT20.6 | Nhóm được thông báo lỗi và cấp đủ thời lượng, đã gửi lại, sau hạn hoàn tất gửi lại vẫn còn lỗi đã thông báo. Đủ điều kiện còn lại và có lý do. |
| 92 | AT05.6 | Hồ sơ gửi lại cuối đợt đạt yêu cầu và đáp ứng hạn mức đề tài. |
| 93 | AT04.6 | Quyết định yêu cầu sửa hoặc từ chối tạo ra hạn gửi lại bằng hoặc trước thời điểm nhóm được thông báo. |
| 94 | AT05.3 | Nhóm mất đề tài vào cuối đợt dù hồ sơ đã đáp ứng các yêu cầu sửa trước đó. |
| 95 | AT20.7 | Đã qua hạn hoàn tất gửi lại chung nhưng hồ sơ vẫn còn hạn riêng được cấp hợp lệ, kể cả đúng tại thời điểm hết hạn riêng. |
| 96 | AT07.12 | Giảng viên phụ trách lớp gia hạn nộp đúng hạn hoặc mở rộng nhận bài trễ cho cả lớp trong phạm vi kế hoạch. |
| 97 | AT13.3 | Giảng viên có vai trò GVHD yêu cầu tự gia hạn gửi lại hoặc gia hạn nộp cho đồ án đang hướng dẫn. |
| 98 | AT07.13 | Giảng viên phụ trách lớp yêu cầu kéo dài lịch nộp vượt kế hoạch hiện hành. |
| 99 | AT20.8 | Gia hạn gửi lại và xác nhận Không hoàn thành cùng lúc trên một hồ sơ đăng ký. |
| 100 | AT20.9 | Hồ sơ gửi lại cuối đợt chưa đạt do yêu cầu mới chưa từng được thông báo. |
| 101 | AT20.10 | Giảng viên xét duyệt cuối đợt và xác nhận Không hoàn thành nhưng thiếu lý do. |
| 102 | AT04.7 | Giảng viên chuyển phản hồi đủ sớm để hạn tính theo công thức còn đúng 48 giờ kể từ khi nhóm được thông báo, với cấu hình mặc định. |

## Các ca bổ sung ver11

| Mã ca | Dữ liệu và kết quả |
| --- | --- |
| AT04.8 | [Nguyễn Đức Vinh](registration.md) |
| AT04.9 | [Nguyễn Đức Vinh](registration.md) |
| AT04.10 | [Nguyễn Đức Vinh](registration.md) |
| AT06.7 | [Trần Huy](assessment.md) |
| AT06.8 | [Trần Huy](assessment.md) |
| AT06.9 | [Trần Huy](assessment.md) |
| AT13.4 | [Trần Thảo Nhi](academic.md) |
| AT18.9 | [Trần Thảo Nhi](academic.md) |
| AT20.11 | [Trần Thảo Nhi](academic.md) |
| AT22.10 | [Trần Thảo Nhi](academic.md) |

<a id="ver12"></a>

## Các quyết định ver12

**18 ca bổ sung của ver12.** Sáu dòng đầu đối chiếu QĐ01 (UC-059, UC-061, UC-062, UC-066, UC-060), sáu dòng tiếp đối chiếu QĐ02 (UC-010, UC-014, UC-016, UC-017, UC-023), sáu dòng cuối đối chiếu QĐ03 (UC-026, UC-057, UC-059, UC-064, UC-065). Các điều kiện khác hợp lệ trừ khi ca kiểm thử chỉ rõ.

| Mã ca theo thứ tự nguồn | Quyết định | Dữ liệu và kết quả |
| --- | --- | --- |
| AT18.10 | QĐ01 | [Trần Thảo Nhi](academic.md) |
| AT18.11 | QĐ01 | [Trần Thảo Nhi](academic.md) |
| AT18.12 | QĐ01 | [Trần Thảo Nhi](academic.md) |
| AT18.13 | QĐ01 | [Trần Thảo Nhi](academic.md) |
| AT22.11 | QĐ01 | [Trần Thảo Nhi](academic.md) |
| AT22.12 | QĐ01 | [Trần Thảo Nhi](academic.md) |
| AT19.8 | QĐ02 | [Trần Thảo Nhi](academic.md) |
| AT19.9 | QĐ02 | [Trần Thảo Nhi](academic.md) |
| AT19.10 | QĐ02 | [Trần Thảo Nhi](academic.md) |
| AT19.11 | QĐ02 | [Trần Thảo Nhi](academic.md) |
| AT19.12 | QĐ02 | [Trần Thảo Nhi](academic.md) |
| AT18.14 | QĐ02 | [Trần Thảo Nhi](academic.md) |
| AT06.10 | QĐ03 | [Nguyễn Đức Vinh](registration.md) |
| AT07.14 | QĐ03 | [Trần Huy](assessment.md) |
| AT22.13 | QĐ03 | [Trần Huy](assessment.md) |
| AT07.15 | QĐ03 | [Trần Huy](assessment.md) |
| AT22.14 | QĐ03 | [Trần Huy](assessment.md) |
| AT07.16 | QĐ03 | [Trần Huy](assessment.md) |
