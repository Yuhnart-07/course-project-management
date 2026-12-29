# Nghiệm thu · Nguyễn Đức Vinh

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §7.2, 18.2 · 47 ca do Nguyễn Đức Vinh chủ trì

Đọc [nhóm AT và cách đối chiếu](ACCEPTANCE_MATRIX.md), [hướng dẫn kiểm thử](TESTING_GUIDE.md) và [đặc tả UC](../business/modules/registration.md). Thực hiện từng nhánh trong mỗi tình huống, ghi kết quả riêng. Với ca ver12, các điều kiện khác hợp lệ trừ khi ca chỉ rõ.

## Tình huống gốc theo số thứ tự mục 7.2

| Ca | STT | Tình huống cần kiểm chứng | Kết quả mong đợi |
| --- | ---: | --- | --- |
| AT03.1 | 1 | Nhóm hai người gửi đăng ký với cấu hình 2–3 và số Sinh viên còn lại vẫn chia nhóm được | Chấp nhận khi đủ điều kiện còn lại |
| AT03.2 | 2 | Nhóm đủ ba người và chưa từng gửi | Vẫn là nhóm nháp trong giai đoạn lập nhóm |
| AT03.3 | 3 | Nhóm một người gửi đăng ký với cấu hình 2–3 | Từ chối do chưa đủ sĩ số |
| AT03.4 | 4 | Lớp 40 người đã khóa 12 nhóm ba người. Ba trong bốn Sinh viên còn lại gửi lần đầu hợp lệ, Sinh viên còn lại không tham gia | Tiếp nhận và khóa nhóm. Hiển thị cảnh báo còn một Sinh viên chưa thể bố trí nhóm. Việc xác nhận chưa tham gia áp dụng theo mục 3.15. |
| AT03.5 | 5 | Lớp 41 người đã khóa 12 nhóm ba người. Một nhóm ba người trong năm Sinh viên còn lại gửi lần đầu hợp lệ | Tiếp nhận và khóa nhóm. Còn hai Sinh viên nên không phát cảnh báo lẻ nhóm. |
| AT03.6 | 6 | Trong bảy Sinh viên chưa khóa, hai nhóm ba người không trùng thành viên gửi lần đầu đồng thời với cấu hình 2–3 và đều đủ điều kiện | Tiếp nhận cả hai nhóm, mỗi Sinh viên được khóa vào đúng nhóm. Tính lại cảnh báo từ kết quả ghi nhận, còn một Sinh viên. |
| AT19.1 | 7 | Cố thay đổi thành viên sau khi hồ sơ bị yêu cầu sửa hoặc từ chối | Từ chối và giữ danh sách đã khóa |
| AT19.2 | 8 | Trưởng nhóm không thể tiếp tục đại diện, Phòng Giáo vụ chỉ định một thành viên hiện có trước giai đoạn chấm với lý do hợp lệ | Quyền đại diện chuyển sang người mới, giữ thành viên và lưu lịch sử. Thiếu lý do hoặc chọn người ngoài nhóm thì từ chối |
| AT20.1 | 10 | Trưởng nhóm gửi lần đầu ngay tại hạn chung, rồi xét trường hợp sau hạn | Tại hạn vẫn hợp lệ nếu đủ điều kiện. Sau hạn từ chối gửi lần đầu |
| AT04.1 | 11 | Giảng viên yêu cầu sửa sau hạn đăng ký lần đầu và nhóm còn đủ thời lượng gửi lại trước hạn hoàn tất gửi lại | Ghi lý do, thông báo yêu cầu, cấp hạn theo công thức, giữ đề tài và cho gửi lại đến hết hạn áp dụng. |
| AT04.2 | 12 | Quyết định yêu cầu sửa được ghi nhận sớm đến mức thời điểm quyết định cộng thời lượng gửi lại vẫn trước hạn lần đầu | Hạn gửi lại bằng hạn lần đầu |
| AT04.3 | 13 | Nhóm chọn hoặc đề xuất đề tài khác sau quyết định Từ chối có hạn gửi lại hợp lệ | Trong hạn, cho gửi lại và lưu bản sao mới. Sau hạn, từ chối nếu chưa có gia hạn hợp lệ. |
| AT05.1 | 14 | Hai yêu cầu duyệt đề tài được gửi đồng thời cho hai nhóm | Tối đa một nhóm được duyệt. Hồ sơ còn lại được xem xét từ chối khi có hạn gửi lại hợp lệ. Mất đề tài sát hạn và thiếu thời gian chọn lại thì xử lý ngoại lệ. |
| AT05.4 | 15 | Lớp thiếu đề tài có sẵn, nhóm nộp đề tài tự đề xuất hợp lệ | Hiển thị cảnh báo lớp, vẫn cho đăng ký nếu đáp ứng điều kiện |
| AT06.1 | 17 | Giảng viên đã có 10 đồ án tính định mức trong cùng lớp | Từ chối phân công thêm trong lớp đó, kiểm tra các lớp khác theo định mức riêng |
| AT06.4 | 36 | Yêu cầu thay người hướng dẫn khi bảng điểm đã chốt, hoặc sau khi đã công bố | Khi đã chốt, phải trả lại rồi mới xét điều kiện thay đặc biệt. Sau công bố từ chối |
| AT20.2 | 48 | Đã qua hạn đăng ký lần đầu hoặc hạn gửi lại có hiệu lực, hồ sơ có trạng thái nguồn phù hợp, chưa gửi và đã xử lý các ngoại lệ liên quan | Giảng viên phụ trách lớp có thể xác nhận Không hoàn thành với lý do. Đúng tại hạn, quyền gửi còn hiệu lực nếu đáp ứng các điều kiện tương ứng. |
| AT22.1 | 49 | Hồ sơ Đã duyệt không thể tiếp tục hoặc hồ sơ Đang thực hiện dừng triển khai | Cho xác nhận Không hoàn thành có lý do. Kết thúc phân công nếu có và giữ lịch sử |
| AT20.3 | 51 | Đã hết hạn chung nhưng hồ sơ Đã gửi đăng ký vẫn chưa được xét duyệt | Giữ hồ sơ chờ xét duyệt và cảnh báo quá hạn nếu đã qua hạn xét duyệt. Không tự kết thúc hồ sơ hoặc dùng riêng việc hết hạn để xác nhận Không hoàn thành. |
| AT06.5 | 60 | Nhóm đã duyệt nhưng chưa được phân công do tất cả GVHD hết định mức | Giữ hồ sơ Đã duyệt, cảnh báo và điều phối bổ sung. Thiếu GVHD không được dùng để xác nhận Không hoàn thành. |
| AT04.4 | 61 | Giảng viên yêu cầu sửa nhiều lần gần hết hạn hoàn tất gửi lại | Hạn thông thường chịu giới hạn chung và phải còn đủ thời lượng. Nếu thiếu, xử lý ngoại lệ hoặc xét duyệt cuối đợt theo điều kiện tương ứng. |
| AT04.5 | 62 | Giảng viên xét duyệt lần đầu sát hạn khiến nhóm chưa có đủ thời lượng sửa và đã có gia hạn riêng hợp lệ | Ghi cảnh báo, lý do và hạn riêng. Chỉ ghi yêu cầu sửa để gửi lại khi có đủ thời lượng. Hạn chung không dùng để kết thúc hồ sơ đang còn hạn riêng. |
| AT19.4 | 65 | Trưởng nhóm muốn rời nhóm nháp nhiều thành viên khi nhóm còn hoạt động | Chuyển vai trò cho thành viên hiện có trước khi rời. Nhóm vẫn có đúng một Trưởng nhóm. |
| AT19.5 | 66 | Trưởng nhóm duy nhất xác nhận giải tán nhóm nháp | Giải phóng tư cách thành viên, giữ lịch sử hồ sơ, lời mời đang chờ hết hiệu lực. |
| AT19.6 | 67 | Trưởng nhóm giải tán nhóm nháp có nhiều thành viên | Các thành viên có thể tham gia nhóm khác. Hồ sơ Nháp đã ngừng hoạt động không chặn kết thúc lớp. |
| AT02.1 | 68 | Sinh viên chấp nhận đồng thời hai lời mời trong cùng lớp | Tối đa một lần gia nhập thành công. Lời mời đang chờ không còn sử dụng được khi Sinh viên đã tham gia nhóm khác. |
| AT02.2 | 69 | Chấp nhận lời mời đồng thời với khóa, giải tán hoặc nhóm đạt sĩ số tối đa | Kiểm tra lại điều kiện trước khi ghi. Nếu nhóm đã khóa, ngừng hoạt động hoặc đã đầy, từ chối chấp nhận. |
| AT19.7 | 70 | Trưởng nhóm muốn tiếp tục mời người sau khi hồ sơ Nháp đã bị xác nhận Không hoàn thành | Từ chối và giữ lịch sử nhóm. |
| AT05.2 | 71 | Nhóm đang Yêu cầu sửa, đề tài được duyệt cho nhóm khác và còn đủ thời lượng để chọn lại | Giảng viên phụ trách lớp chuyển hồ sơ sang Từ chối với lý do hết chỗ và hạn gửi lại hợp lệ. Giữ khóa thành viên và lịch sử. |
| AT05.5 | 72 | Nhóm muốn đổi đề tài đã duyệt | Từ chối thay đổi trực tiếp. Đề tài và lịch sử xét duyệt được bảo toàn để xử lý học vụ nếu cần. |
| AT22.5 | 85 | Đồ án Đang thực hiện có phân công hướng dẫn còn hiệu lực được Giảng viên phụ trách lớp xác nhận Không hoàn thành theo đúng điều kiện nghiệp vụ | Chuyển hồ sơ, kết thúc phân công cùng thao tác, giải phóng định mức, giữ lịch sử và quyền tra cứu của GVHD cuối cùng. Không tạo bảng điểm. |
| AT22.6 | 86 | Sinh viên đã rời nhóm nháp và hiện chưa có nhóm sau khi hết đăng ký, không còn ngoại lệ | Giảng viên phụ trách được xác nhận chưa tham gia với lý do và lịch sử. Không tạo hồ sơ giả. |
| AT22.7 | 87 | Sinh viên đã được đối chiếu qua nhóm Không hoàn thành | Không ghi thêm xác nhận chưa tham gia cho Sinh viên đó. |
| AT20.5 | 90 | Giảng viên xét duyệt lần đầu sau hạn hoàn tất gửi lại và phát hiện hồ sơ cần sửa | Giữ hồ sơ thuộc diện ngoại lệ để bố trí hạn hợp lệ. Không cấp hạn trước thời điểm quyết định hoặc xác nhận Không hoàn thành vì đến hạn. |
| AT20.6 | 91 | Nhóm được thông báo lỗi và cấp đủ thời lượng, đã gửi lại, sau hạn hoàn tất gửi lại vẫn còn lỗi đã thông báo. Đủ điều kiện còn lại và có lý do | Giảng viên phụ trách lớp xác nhận Đã gửi đăng ký → Không hoàn thành. Lưu yêu cầu cũ, lần gửi hiện hành và căn cứ. Không tạo bảng điểm. |
| AT05.6 | 92 | Hồ sơ gửi lại cuối đợt đạt yêu cầu và đáp ứng hạn mức đề tài | Giảng viên phụ trách lớp duyệt hồ sơ và lưu quyết định. |
| AT04.6 | 93 | Quyết định yêu cầu sửa hoặc từ chối tạo ra hạn gửi lại bằng hoặc trước thời điểm nhóm được thông báo | Chặn ghi nhận quyết định có hạn vô hiệu. Xử lý ngoại lệ nếu nhóm cần thêm cơ hội hoặc xét duyệt cuối đợt khi đủ sáu điều kiện. |
| AT05.3 | 94 | Nhóm mất đề tài vào cuối đợt dù hồ sơ đã đáp ứng các yêu cầu sửa trước đó | Xử lý ngoại lệ để bố trí cơ hội chọn lại. Không dùng việc mất đề tài làm căn cứ xác nhận Không hoàn thành trực tiếp. |
| AT20.7 | 95 | Đã qua hạn hoàn tất gửi lại chung nhưng hồ sơ vẫn còn hạn riêng được cấp hợp lệ, kể cả đúng tại thời điểm hết hạn riêng | Từ chối xác nhận Không hoàn thành do hết hạn. Nhóm đang được quyền gửi lại vẫn có thể gửi đến hết hạn riêng. |
| AT20.8 | 99 | Gia hạn gửi lại và xác nhận Không hoàn thành cùng lúc trên một hồ sơ đăng ký | Kiểm tra trạng thái, hạn và ngoại lệ trước khi ghi. Nếu gia hạn hợp lệ ghi nhận trước, chặn xác nhận khi còn hạn. Nếu hồ sơ đã được kết thúc hợp lệ trước, gia hạn không mở lại hồ sơ. |
| AT20.9 | 100 | Hồ sơ gửi lại cuối đợt chưa đạt do yêu cầu mới chưa từng được thông báo | Chưa đủ căn cứ xác nhận Không hoàn thành trực tiếp. Xử lý cơ hội chỉnh sửa theo nhánh tương ứng. |
| AT20.10 | 101 | Giảng viên xét duyệt cuối đợt và xác nhận Không hoàn thành nhưng thiếu lý do | Từ chối ghi quyết định và giữ nguyên trạng thái hồ sơ. |
| AT04.7 | 102 | Giảng viên chuyển phản hồi đủ sớm để hạn tính theo công thức còn đúng 48 giờ kể từ khi nhóm được thông báo, với cấu hình mặc định | Cho ghi nhận hạn nếu đáp ứng các điều kiện còn lại. Nếu thời lượng ngắn hơn 48 giờ, không cấp hạn thường và xử lý theo nhánh tương ứng. |

## Bổ sung ver11

| Ca bổ sung | Dữ liệu và thao tác | Kết quả mong đợi |
| --- | --- | --- |
| AT04.8 | Quyết định lúc 08:00 ngày 10/12, hạn tính được 08:00 ngày 12/12. Thử phản hồi khả dụng lúc 08:00 và 08:01 ngày 10/12, thời lượng mặc định 48 giờ. | Ca đầu đủ 48 giờ. Ca sau còn 47 giờ 59 phút và chuyển nhánh theo Rule. Sinh viên đọc muộn không làm đổi kết quả. |
| AT04.9 | Quyết định và thông báo lúc 08:00 ngày 10/12. Hạn lần đầu 10:00 ngày 12/12 và hạn hoàn tất gửi lại không sớm hơn mốc này. | Hạn được tính là 10:00 ngày 12/12, còn 50 giờ. |
| AT04.10 | Giao dịch cung cấp quyết định và phản hồi thất bại. Thử lại sau khi thời lượng còn lại đã thiếu. | Lần lỗi giữ trạng thái và chưa ghi nhận thông báo thành công. Lần thử lại kiểm tra theo mốc phản hồi khả dụng thực tế. |

## Ver12 · QĐ03

| Mã ca | Dữ liệu và thao tác | Kết quả mong đợi |
| --- | --- | --- |
| AT06.10 | Phân công muộn do điều phối nhưng các mốc còn đủ thời gian thực hiện và nộp đúng hạn. | Giảng viên phụ trách ghi căn cứ, giữ lịch. Giải quyết riêng từng ngoại lệ có liên quan. |
