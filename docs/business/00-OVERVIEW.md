# Đề tài 33 · Tra cứu nghiệp vụ và thiết kế

[Quy tắc nền tảng](../rules/00-CORE_PRINCIPLES.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §1–3, 5.2, 8, 20 · Phân công 5.0 · Kiến trúc 1.1

Phòng Giáo vụ quản lý đào tạo và tài khoản. Giảng viên phụ trách lớp tổ chức đăng ký và phân công. Giảng viên hướng dẫn chấm và chốt điểm. Phòng Giáo vụ kiểm tra, trả lại khi cần và công bố theo đồ án. Tra [ma trận quyền](01-ACTORS_AND_PERMISSIONS.md) trước khi xác định ai được thao tác trên từng đối tượng.

## Chọn tài liệu theo công việc

| Cần tra | Tài liệu trong repository | Mục gốc |
| --- | --- | --- |
| Tác nhân, quyền kiêm nhiệm, gia hạn, điểm và quyền lịch sử | [Quyền theo đối tượng](01-ACTORS_AND_PERMISSIONS.md) | 3.3, 3.14 |
| Giới hạn, mặc định và 25 BR | [Quy tắc nghiệp vụ](02-BUSINESS_RULES.md) | 3.2, 9 |
| 15 FR, 13 biểu mẫu và 22 biểu mẫu con | [Chức năng và biểu mẫu](03-FUNCTIONAL_REQUIREMENTS.md) | 10 |
| 8 NFR và điều kiện đo | [Yêu cầu chất lượng](04-NON_FUNCTIONAL_REQUIREMENTS.md) | 11, 18.3 |
| Trạng thái, sự kiện, danh mục UML | [Trạng thái](05-STATE_MACHINES.md) | 3.13, 13 |
| Điều kiện và kết quả từng bước | [Luồng nghiệp vụ](06-BUSINESS_FLOWS.md) | 3.4–3.12, 3.15–3.16 |
| Ngoại lệ, phạm vi phiên bản đầu | [Xử lý ngoại lệ](07-BUSINESS_EXCEPTIONS.md) | 3.17, 14.4 |
| Truy vết theo tác nhân, FR, UC, UML, NFR và AT | [Ma trận và quan hệ UC](08-TRACEABILITY_MATRIX.md) | 12.1–12.3, 17 |
| 70 Use Case theo người phụ trách | [Trần Huy](modules/assessment.md) · [Nguyễn Đức Vinh](modules/registration.md) · [Trần Thảo Nhi](modules/academic.md) | 12.2 |
| 33 bảng, khóa, dữ liệu ngoại lệ | [Thiết kế CSDL](../database/DATABASE.md) | 6.2, 14 |
| 11 nhóm màn hình | [Đặc tả giao diện](../guides/FRONTEND_GUIDE.md) | 15 |
| Xử lý đồng thời, lịch sử và 12 nhóm xử lý | [Giao dịch và xử lý](../contracts/CROSS_MODULE_TRANSACTIONS.md) | 3.18, 16 |
| 102 tình huống, 23 nhóm AT và 130 ca chi tiết | [Ma trận nghiệm thu](../testing/ACCEPTANCE_MATRIX.md) · [Cách kiểm thử](../testing/TESTING_GUIDE.md) | 7.2, 18, 19 |
| Quy tắc phát triển và bộ công cụ | [Quy tắc kỹ thuật](../rules/00-CORE_PRINCIPLES.md) · [Phiên bản](../../TECHNOLOGY_PROFILE.md) | 1, 7.1, 8.2, 20 |

## Phạm vi và nguồn

- **Đề tài.** Đề tài 33 — Hệ thống quản lý đồ án môn học
- **Môn học.** Phân tích và thiết kế hệ thống thông tin
- **Giảng viên hướng dẫn.** Nguyễn Thị Bích Nguyên
- **Nhóm thực hiện.** Nguyễn Đức Vinh (`N23DCCN136`), Trần Huy (`N23DCCN095`), Trần Thảo Nhi (`N23DCCN180`)
- **Phiên bản.** RULE_ver12

- **Căn cứ cập nhật.** Kế hoạch 1.0 và ba quyết định QĐ01–QĐ03 đã duyệt về mở đăng ký, thay đổi danh sách lớp khi có nhóm nháp và phân công hướng dẫn muộn. Mục 20 ghi phạm vi áp dụng.

- **Nghiệp vụ.** Áp dụng yêu cầu đã xác nhận của đề tài 33 và góp ý của giảng viên khi thuyết trình. Phòng Giáo vụ là tác nhân quản lý tập trung. Giảng viên hướng dẫn chấm và chốt bảng điểm đồ án. Phòng Giáo vụ kiểm tra, trả lại khi cần và công bố kết quả từng đồ án.

- **Xử lý nội dung khác nhau giữa các nguồn.** Áp dụng quyết định đã xác nhận cho phần việc được điều chỉnh. Với phần còn lại, đối chiếu các quy định hiện hành và đặc tả đã được xác nhận. Khi chưa đủ căn cứ để phân xử, ghi rõ điểm khác biệt và xin xác nhận nghiệp vụ trước khi áp dụng.
- **Phạm vi tham khảo.** Quy trình quản lý thực tập và đồ án tốt nghiệp của PTIT gợi ý cách tách thời gian đăng ký, sửa và nộp. UCA dùng thời lượng sửa sau phản hồi và hạn kết thúc chung. Edinburgh tham chiếu định mức khi điều phối hướng dẫn. Moodle phân biệt hạn đúng hạn, thời điểm đóng và gia hạn theo nhóm. Canvas cung cấp mô hình tra cứu lịch sử sau khi kết thúc. Cơ cấu tác nhân và điều kiện áp dụng cho đề tài 33 căn cứ vào kế hoạch đã duyệt. Đề SQL Server môn khác tiếp tục là tài liệu tham khảo về tổ chức đào tạo.

- **Bối cảnh khảo sát.** Chương I và Chương II dùng bối cảnh giả định của một lớp học phần có đồ án. Ghi rõ phần nào là tham khảo quy chế hoặc mô hình vận hành thực tế. Chỉ ghi dữ liệu phỏng vấn, lịch thực tế và kết quả khảo sát khi có căn cứ. Hệ thống quản lý điểm đánh giá đồ án môn học. Điểm học phần chính thức, quy đổi điểm chữ hoặc GPA và kết luận Đạt hoặc Trượt nằm ngoài phạm vi đề tài.

## 3. Phân tích và đặc tả nghiệp vụ

### 3.1. Nguyên tắc và trình tự phân tích nghiệp vụ

1. **Xác định quy trình.** Tách ba luồng chính. Luồng thứ nhất gồm lập nhóm, đăng ký và xét duyệt. Luồng thứ hai gồm phân công, hướng dẫn và nộp tiến độ. Luồng thứ ba gồm nộp cuối kỳ, chấm, chốt, kiểm tra, trả lại khi cần và công bố. Đặt ba luồng trong vòng đời lớp theo mục 3.4 và mục 3.15. Mô tả cả nhánh kết thúc không hoàn thành theo mục 3.13.
2. **Lập bảng yêu cầu.** Ghi từng công việc theo vai trò, điều kiện, kết quả và biểu mẫu liên quan. Dẫn mã BR tương ứng theo mục 1.2.
3. **Kiểm tra logic trước khi thiết kế.** Đối chiếu điều kiện, phân quyền, trạng thái, khóa cấu hình, thời hạn và trường hợp thao tác đồng thời trước khi chốt sơ đồ và CSDL.
4. **Diễn giải theo nghiệp vụ.** Mô tả rõ ai được thực hiện, vào thời điểm nào, trên dữ liệu nào và với kết quả gì. Trình bày thông số ở bảng đặc tả phù hợp với mục 1.2 và mục 2.

### 8.1. Mục tiêu sản phẩm và căn cứ

Ứng dụng chạy cục bộ để trình diễn ba luồng tại mục 3.1, đặt trong vòng đời lớp. Dữ liệu mẫu có tài khoản cá nhân cho từng vai trò, lớp, hồ sơ và dữ liệu lịch sử đủ để trình diễn các nhánh chính và ngoại lệ. Phạm vi nghiệp vụ và giới hạn phiên bản đầu áp dụng mục 2 và mục 3.17. Cấu hình demo dùng mặc định của mục 3.2, với ca riêng cho cấu hình khác và giá trị biên. Danh mục đầu ra nằm ở mục 19.

## Quyết định đang áp dụng

- **Phê duyệt ver12.** Người dùng duyệt kế hoạch 1.0 và cả ba quyết định. QĐ01 điều chỉnh đợt chính chưa từng mở (3.4, 3.7, 3.15). QĐ02 đồng bộ danh sách lớp với nhóm nháp và giới hạn can thiệp học vụ trước khóa (3.5–3.6). QĐ03 bảo đảm cơ hội nộp sau chậm phân công do tổ chức (3.9–3.10, 3.13). Các quyết định trước tiếp tục áp dụng ngoài ba nội dung này.
- **Phê duyệt ver11.** Người dùng duyệt kế hoạch sửa tám vấn đề của RULE_ver10 phiên bản 1.0 và QĐ01–QĐ08. Mục 3 tiếp tục là căn cứ nghiệp vụ, với định nghĩa thời điểm thông báo được làm rõ tại mục 3.7. Mục 8–18 ghi thiết kế và truy vết để đối chiếu khi đồng bộ các tài liệu.
- **Quyết định trong thiết kế.** Dùng FR12 cho UC-048 vì mục tiêu của UC là xem chi tiết, còn FR07 quy định nguồn phạm vi quyền. Kế thừa UC-017 cho giải tán nhóm nháp mở rộng theo phạm vi Rule. Giữ UC-029 cho cấu hình thời gian nhận bài trễ bằng mốc đóng, tách nghiệp vụ kéo dài lịch vào UC-064. Thêm mã cho nghiệp vụ độc lập đã duyệt. Thiết kế CSDL gồm 33 bảng. Bảng business_exceptions lưu ngoại lệ đã có. Thiết kế điểm dùng phân công chấm và lịch sử điểm để thay vai trò của grader_id. UC-070 thể hiện quyền xem tiêu chí của Sinh viên. Các mã AT và BM gốc có trường hợp con hoặc biểu mẫu con để truy vết.

Mục 8.2 được đối chiếu tại [quy tắc nền tảng](../rules/00-CORE_PRINCIPLES.md). Các lựa chọn công nghệ còn mở ở §8.2 và §20 của bản gốc đã được cụ thể hóa trong [hồ sơ công nghệ](../../TECHNOLOGY_PROFILE.md). Nhóm dùng Spring Boot, Spring MVC, Thymeleaf, Tailwind CSS và PostgreSQL. Các ngưỡng NFR04 và chiều rộng 390 px của NFR05 vẫn là đề xuất. Nếu có chuyển đổi dữ liệu lịch sử, xác nhận các giá trị thiếu bằng chứng theo §14.5.

## Thuật ngữ dùng trong hệ thống

### 5.2. Từ điển thuật ngữ chuẩn (Cố định 1 tên gọi duy nhất)

Các thành viên tuyệt đối không tự ý dùng từ đồng nghĩa thay thế cho các khái niệm đã chuẩn hóa dưới đây:

| Khái niệm / Đối tượng | Tên gọi chuẩn bắt buộc dùng trong báo cáo | Từ ngữ KHÔNG được tự ý đổi sang |
| ----- | ----- | ----- |
| **Tác nhân quản lý tài khoản và đào tạo** | **Phòng Giáo vụ** (viết tắt **PGV**) | Quản trị viên, Admin, Cán bộ Phòng Giáo vụ khi dùng làm nhãn tác nhân |
| **Tác nhân phụ trách chuyên môn lớp học phần** | **Giảng viên phụ trách lớp** là Giảng viên được Phòng Giáo vụ chỉ định phụ trách nghiệp vụ chuyên môn trong một lớp. Mỗi lớp có tối đa một Giảng viên phụ trách ở cùng thời điểm. | Phòng Giáo vụ, Giáo vụ, Giảng viên điều phối, Chủ nhiệm lớp |
| **Tác nhân hướng dẫn & chấm đồ án** | **Giảng viên hướng dẫn** (viết tắt **GVHD**) | Giáo viên hướng dẫn, Người hướng dẫn, Giảng viên chấm |
| **Tác nhân người học** | **Sinh viên** | Học viên, Người học, Thành viên lớp |
| **Vai trò đại diện nhóm** | **Trưởng nhóm** *(vai trò của Sinh viên trong nhóm)* | Nhóm trưởng, Đại diện nhóm, Leader |
| **Chỉ dùng từ "Người dùng"** | **Chỉ dùng từ "Người dùng"** khi nói về chức năng/quy định áp dụng chung cho **tất cả** đối tượng (ví dụ: *Đăng nhập, Đăng xuất, Đổi mật khẩu*). | Không dùng "Người dùng" thay cho Sinh viên hay GVHD ở các chức năng riêng biệt. |
| **Giai đoạn hình thành nhóm** | **Nhóm nháp** đang hoạt động, có từ 1 đến sĩ số tối đa và chưa gửi đăng ký lần đầu. **Nhóm đã giải tán** giữ dữ liệu lịch sử và ngừng hoạt động. | Hồ sơ Nháp và nhóm nháp là hai cách gọi theo hai đối tượng khác nhau. |
| **Các mốc nộp báo cáo** | Văn xuôi dùng **Mốc nộp tiến độ** và **Mốc nộp cuối kỳ** *(mã CSDL tương ứng `PROGRESS`, `FINAL`)*. | Đợt nộp giữa kỳ, Hạn chót tổng kết hoặc mã tiếng Anh trong văn xuôi |
| **Trạng thái hồ sơ đồ án** | Dùng tên tiếng Việt của 11 trạng thái tại mục 3.13. **Không hoàn thành** là quyết định kết thúc hồ sơ theo điều kiện nghiệp vụ. Dùng mã trạng thái ở phần CSDL và bảng đối chiếu. | Trượt môn, điểm 0 hoặc dùng mã tiếng Anh trong văn xuôi. |
| **Phân công hướng dẫn** | **Phân công hướng dẫn còn hiệu lực** là phân công đang cấp quyền hướng dẫn trên đồ án cho Giảng viên được chỉ định. | Phân công trong quá khứ đã kết thúc |
| **Đơn vị chốt và công bố** | **Bảng điểm đồ án** gắn với một hồ sơ đồ án, chứa điểm riêng của các Sinh viên theo từng tiêu chí. Mỗi hồ sơ có tối đa một bảng điểm. | Một bảng điểm độc lập cho từng Sinh viên |
| **Điểm theo tiêu chí** | **Điểm thành phần cá nhân** là điểm của một Sinh viên ở một tiêu chí trong bảng điểm đồ án. | Điểm chung của cả nhóm |
| **Điểm tính theo trọng số** | **Điểm tổng kết cá nhân** là kết quả áp dụng trọng số và quy tắc làm tròn cho các điểm thành phần của một Sinh viên. | Điểm tổng kết chung của nhóm |
| **Kết quả mở quyền tra cứu** | **Kết quả cá nhân đã công bố** là phần kết quả Sinh viên được xem cho chính mình sau khi Phòng Giáo vụ công bố bảng điểm đồ án. | Bảng điểm đồ án hiển thị đầy đủ cho Sinh viên |
| **Chốt và chốt lại** | **Chốt bảng điểm** là thao tác Giảng viên hướng dẫn xác nhận đủ điểm hợp lệ và khóa sửa điểm. **Chốt lại bảng điểm** thực hiện sau lần trả lại theo cùng điều kiện. | Công bố kết quả |
| **Trả lại và điều chỉnh** | **Trả lại bảng điểm** là thao tác Phòng Giáo vụ đưa bảng điểm đã chốt về Nháp trước công bố, kèm lý do. **Điều chỉnh điểm** là thao tác của Giảng viên hướng dẫn còn phân công hiệu lực trên bảng điểm đã trả lại. | Phòng Giáo vụ sửa điểm, Giảng viên hướng dẫn tự hủy chốt |
| **Công bố** | **Công bố kết quả** là thao tác Phòng Giáo vụ công bố toàn bộ bảng điểm đồ án đã chốt và mở quyền xem kết quả cá nhân. | Chốt bảng điểm |
| **Ba trạng thái bảng điểm** | **Nháp**, **Đã chốt**, **Đã công bố**. Đối chiếu tên và mã lưu trữ ở mục 3.13. | Đã chốt điểm, Hoàn thành khi gọi trạng thái bảng điểm. |
| **Danh sách thành viên sau lần gửi đầu** | **Thành viên đã khóa** là các Sinh viên thuộc danh sách được khóa khi gửi đăng ký lần đầu thành công. | Thành viên nhóm nháp. |
| **Thời hạn đăng ký** | **Thời điểm mở đăng ký**, **hạn đăng ký lần đầu**, **hạn hoàn tất gửi lại** và **hạn hoàn tất xét duyệt** là bốn mốc của lớp. **Hạn gửi lại có hiệu lực** của hồ sơ xác định theo mục 3.7. **Gia hạn đăng ký theo nhóm** là gia hạn gửi lại riêng cho hồ sơ cụ thể. | Dùng hạn lần đầu thay cho hạn gửi lại hoặc hạn xét duyệt. |
| **Thời điểm thông báo quyết định** | Mốc máy chủ ghi nhận việc cung cấp thành công quyết định và phản hồi cho nhóm có quyền truy cập. Dùng để kiểm tra thời lượng gửi lại tại mục 3.7. | Thời điểm ra quyết định hoặc thời điểm thành viên đọc phản hồi. |
| **Sĩ số và khả năng chia nhóm** | **Điều kiện sĩ số bắt buộc** áp dụng cho chính nhóm gửi đăng ký. **Cảnh báo nguy cơ lẻ nhóm** phản ánh việc số Sinh viên còn lại chưa chia được nhóm sau một lần gửi hợp lệ theo mục 3.5. | Dùng cảnh báo thay cho điều kiện chặn khi xét sĩ số của nhóm gửi. |
| **Xét duyệt hồ sơ** | **Xét duyệt thông thường** áp dụng các quyết định tại mục 3.7 khi hồ sơ đáp ứng điều kiện tương ứng. **Xét duyệt cuối đợt** có thể dẫn đến xác nhận Không hoàn thành với đủ điều kiện tại mục 3.7. **Cơ hội chỉnh sửa hợp lệ** gồm yêu cầu đã thông báo và đủ thời lượng gửi lại. | Gọi hồ sơ chưa được xem xét là hồ sơ đã xét duyệt cuối đợt. |
| **Thời gian nộp báo cáo** | **Thời điểm mở nộp**, **hạn nộp**, **thời điểm đóng nhận bài**, **gia hạn nộp đúng hạn** và **mở rộng thời gian nhận bài trễ** theo mục 3.10. | Dùng hạn nộp thay cho thời điểm đóng khi còn khoảng nộp trễ. |
| **Bài nộp và căn cứ chấm** | **Phiên bản bài nộp** là bản được lưu ở một lần nộp hợp lệ. **Phiên bản cuối kỳ được dùng để chấm** là bản hợp lệ mới nhất được khóa lúc bắt đầu chấm. | Gọi mọi bài đã nộp là bản được chấm. |
| **Cấu hình điểm** | **Trọng số đánh giá** là tỷ lệ phần trăm của một tiêu chí trong lớp. **Điểm đánh giá đồ án** là điểm trong phạm vi đề tài. | Điểm học phần chính thức, GPA. |
| **Thay người hướng dẫn khi đang chấm** | **Thay Giảng viên hướng dẫn trong trường hợp đặc biệt** theo mục 3.9, giữ bảng điểm hiện có và lịch sử. | Phân công thêm người chấm trên cùng đồ án. |
| **Lớp học phần** | **Chuẩn bị**, **Đang hoạt động**, **Đã kết thúc** theo mục 3.4. **Đưa lớp vào hoạt động** là xác nhận của Giảng viên phụ trách lớp. **Mở đăng ký** là sự kiện hệ thống áp dụng lịch cho lớp đủ điều kiện. **Kết thúc lớp học phần** là xác nhận của Phòng Giáo vụ. | Dùng Hoàn thành đồ án để gọi trạng thái lớp. |
| **Khả năng bố trí người hướng dẫn** | **Năng lực hướng dẫn** được đối chiếu với số nhóm dự kiến hoặc cần phân công. **Định mức hướng dẫn khả dụng** là số phân công có thể nhận thêm theo mục 3.9. | Dùng tổng số Giảng viên thay cho số suất còn khả dụng. |
| **Lời mời hết hiệu lực** | **Hết hiệu lực** ghi nhận lời mời đang chờ đã mất điều kiện sử dụng theo mục 3.6. | Đã hủy, vốn là thao tác của Trưởng nhóm. |
| **Quyền lịch sử của GVHD** | **Giảng viên hướng dẫn cuối cùng** của hồ sơ đã kết thúc được xác định từ phân công kết thúc cùng hồ sơ. **Phân công hướng dẫn đã kết thúc** giữ lịch sử và thôi cấp quyền xử lý. **Quyền tra cứu lịch sử** áp dụng riêng theo mục 3.14. | Gọi quyền tra cứu lịch sử là phân công còn hiệu lực. |
| **Tình trạng tham gia của Sinh viên** | **Sinh viên chưa tham gia thực hiện đồ án** là trường hợp được Giảng viên phụ trách lớp xác nhận theo mục 3.15. | Dùng Không hoàn thành như trạng thái trực tiếp của Sinh viên. |

Dùng **Phòng Giáo vụ** làm tên tác nhân trong bảng, tiêu đề, sơ đồ và giao diện. Trong câu mô tả người thao tác cụ thể, dùng **cán bộ Phòng Giáo vụ**. Ví dụ khi truy vết công bố, hệ thống lưu tài khoản của cán bộ đã thực hiện thao tác.

## Đối chiếu phiên bản nguồn

Bộ tài liệu dùng số mục của `RULE_ver12.md` trong workspace báo cáo. SHA-256 của nguồn khi tách là `4FE92B3809664CBB75FF8016F07F4428E0B4C450AECF3F4BDC0A7816933D8AA2`. Các đường dẫn sơ đồ và DBML của workspace báo cáo được ghi như tên tệp để đối chiếu lịch sử. Quy định trình bày Word, bố cục chương và màu sơ đồ lưu tại workspace báo cáo. Những điều kiện nghiệp vụ trong phần thuật ngữ, thiết kế dữ liệu và checklist được giữ tại các tài liệu liên quan.

Các nguồn tham khảo ở phần mở đầu Rule giải thích xuất xứ của một số quy định. Khi đối chiếu, dùng quyết định đã xác nhận và đặc tả mục 3. Các số mục của Rule giữ nguyên để tra chéo giữa các tệp.
