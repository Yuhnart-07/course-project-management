# Chức năng và biểu mẫu theo thao tác

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §10

Tra [giới hạn trường](02-BUSINESS_RULES.md), [quyền](01-ACTORS_AND_PERMISSIONS.md), [nhóm giao diện](../guides/FRONTEND_GUIDE.md) và [ma trận nghiệm thu theo FR](08-TRACEABILITY_MATRIX.md).

## 10. Yêu cầu chức năng và biểu mẫu

### 10.1. Yêu cầu chức năng

Danh mục FR xác định chức năng từ góc nhìn sử dụng. Mục 12 phân rã thành từng công việc theo tác nhân. Mục 17 nối yêu cầu với thiết kế và kiểm thử.

| Mã | Chức năng và kết quả sử dụng | Tác nhân và nhóm UC | Biểu mẫu | Căn cứ |
| --- | --- | --- | --- | --- |
| FR01 | Đăng nhập, đổi mật khẩu, xem thông tin cá nhân và đăng xuất. Khi dùng mật khẩu tạm, hoàn tất đổi mật khẩu trước khi sử dụng chức năng nghiệp vụ. Phiên hết hạn theo mục 3.2. | Người dùng · UC1 | BM01 | 3.2–3.3 |
| FR02 | Cấp, cập nhật, khóa tài khoản, cấp lại mật khẩu tạm. Quản lý học kỳ, môn, lớp, danh sách lớp và Giảng viên phụ trách. Lưu tác nhân thực hiện và giữ dữ liệu tham chiếu. Cập nhật đồng thời nhóm nháp và lời mời bị ảnh hưởng. | Phòng Giáo vụ · UC2 | BM02, BM03 | BR01, BR04, BR23, BR20, BR22 |
| FR03 | Tạo nhóm, phản hồi lời mời, rời nhóm, quản lý lời mời, loại thành viên, chuyển Trưởng nhóm và giải tán khi nhóm nháp còn đủ điều kiện. Thay Trưởng nhóm đã khóa theo nhánh đặc biệt. Xử lý ngoại lệ học vụ trước khóa trong UC-010 theo mục 3.6. | Phòng Giáo vụ, Sinh viên, Trưởng nhóm · UC2, UC5–UC6 | BM02, BM03 | BR01–BR04, BR23 |
| FR04 | Quản lý và tra cứu đề tài theo lớp, hiển thị tính khả dụng, lưu đề xuất riêng của nhóm. | Giảng viên phụ trách, Sinh viên, Trưởng nhóm · UC3, UC5–UC6 | BM04, BM05 | BR06–BR08 |
| FR05 | Lưu nháp, gửi lần đầu hoặc gửi lại. Hiển thị hồ sơ, bản sao và lịch sử theo nhóm. Khi gửi hợp lệ, lưu đúng phiên bản và khóa danh sách theo quy định. | Sinh viên, Trưởng nhóm · UC5–UC6 | BM05 | BR02, BR04–BR08, BR19–BR20 |
| FR06 | Xem hàng chờ, quyết định xét duyệt, cấp hạn gửi lại riêng và xử lý hồ sơ cuối đợt. Lưu lý do, thông báo, hạn và căn cứ. Hiển thị ngoại lệ cần xử lý. | Giảng viên phụ trách · UC3 | BM06 | BR05–BR08, BR18–BR20 |
| FR07 | Phân công hoặc thay GVHD có kiểm tra tư cách, định mức và trạng thái. Bảo toàn lịch sử và quyền theo phân công, hỗ trợ điều phối nguồn lực. Khi phân công muộn, lưu căn cứ đánh giá hoặc theo dõi ngoại lệ thời gian riêng. | Giảng viên phụ trách, Phòng Giáo vụ · UC2–UC3 | BM07 | BR09–BR10, BR20, BR24 |
| FR08 | Cấu hình mốc nộp, kéo dài hạn đúng hạn hoặc thời điểm đóng cho lớp/nhóm, theo dõi lượt nộp theo mốc và hiển thị lịch hiệu lực cho nhóm. Bảo đảm cơ hội nộp đúng hạn khi chậm phân công do tổ chức. | Giảng viên phụ trách, Sinh viên · UC3, UC5 | BM08 | BR11, BR19–BR20 |
| FR09 | Thành viên chính thức nộp tiến độ hoặc cuối kỳ. Sinh viên và GVHD tra cứu hoặc tải phiên bản đúng phạm vi. Ghi phiên bản, lịch áp dụng và phân loại. | Sinh viên, GVHD · UC4–UC5 | BM09 | BR12–BR14, BR19–BR20, BR24 |
| FR10 | GVHD phản hồi trên từng phiên bản, Sinh viên xem nhận xét của nhóm. | GVHD, Sinh viên · UC4–UC5 | BM10 | 3.3, 3.10, BR24 |
| FR11 | Cấu hình tiêu chí, bắt đầu chấm, nhập điểm, chốt, kiểm tra, trả lại, chốt lại và công bố. Cho Sinh viên xem tiêu chí và trọng số trước khi đăng ký và tra cứu kết quả cá nhân sau công bố. | Phòng Giáo vụ, Giảng viên phụ trách, GVHD, Sinh viên · UC2–UC5 | BM11 | BR14–BR17, BR19–BR20 |
| FR12 | Theo dõi lớp, nhóm và đồ án, lọc cảnh báo, xem chi tiết và lịch sử theo quyền. Tra cứu kết quả đã công bố và xuất CSV theo đúng ma trận quyền. | Phòng Giáo vụ, Giảng viên phụ trách, GVHD, Sinh viên · UC2–UC5 | BM12 | 3.3, 3.16, BR17, BR24–BR25 |
| FR13 | Cấu hình sĩ số và lịch đăng ký, xác nhận đưa lớp vào hoạt động. Hệ thống mở đăng ký khi tới lịch và đủ điều kiện, hiển thị nguyên nhân nếu bị chặn. Giữ ngoại lệ chưa mở đến khi ghi mốc thực tế. | Giảng viên phụ trách, hệ thống · UC3 | BM03, BM06 | BR02, BR08, BR10, BR15, BR21 |
| FR14 | Xem ngoại lệ của lớp và điều chỉnh kế hoạch khi vượt thẩm quyền Giảng viên phụ trách. Lưu lý do, người thực hiện, thời điểm, mốc trước–sau và lớp hoặc hồ sơ bị ảnh hưởng. | Phòng Giáo vụ · UC2 | BM02, BM06, BM08 | BR01, BR08, BR11, BR20 |
| FR15 | Xác nhận Không hoàn thành ở các trạng thái nguồn có căn cứ, xác nhận Sinh viên chưa tham gia, đối chiếu và kết thúc lớp. Lưu lý do, thời điểm và lịch sử tương ứng. Kiểm tra mở thực tế theo mục 3.15 và cơ hội nộp theo mục 3.13. | Giảng viên phụ trách, Phòng Giáo vụ · UC2–UC3 | BM13 | BR18, BR20, BR25 |

### 10.2. Đặc tả biểu mẫu

ID lớp, nhóm, hồ sơ, lần gửi, mốc, phiên bản hoặc lần chốt là tham chiếu tới dữ liệu hiện có. Máy chủ kiểm tra đối tượng, quyền, thời gian và tính hiện hành trước khi ghi. Những thông tin như người thao tác và thời điểm ghi được lấy từ phiên và đồng hồ máy chủ. Trường có giới hạn dùng mục 3.2.

| Mã | Người sử dụng và nội dung | Kiểm tra và kết quả |
| --- | --- | --- |
| BM01 | Người dùng nhập tên đăng nhập và mật khẩu. Đổi mật khẩu thu mật khẩu hiện tại, mật khẩu mới và xác nhận. | Trường đăng nhập bắt buộc. Kiểm tra tài khoản, độ dài mật khẩu mới và khớp xác nhận. Mở phiên, chuyển đến đổi mật khẩu tạm hoặc trả lỗi chung. |
| BM02 | Phòng Giáo vụ chọn nghiệp vụ tài khoản, học kỳ, môn hoặc lớp. Nhập mã, tên và dữ liệu tương ứng, thời gian học kỳ, liên kết môn–học kỳ, danh sách người và phân công. | Bắt buộc khóa tham chiếu và trường định danh theo mục 14. Kiểm tra mã, loại người, lịch, lớp và danh sách đã khóa. Lưu danh mục, thay đổi phân bổ hoặc phân công. |
| BM03 | Sinh viên/Trưởng nhóm dùng tên nhóm, người được mời hoặc thành viên mục tiêu, hành động xác nhận. Phòng Giáo vụ ghi lý do khi thay đại diện hoặc xử lý ngoại lệ nhóm nháp qua BM02.5. Giảng viên phụ trách cấu hình sĩ số nguyên tối thiểu/tối đa. | Áp giới hạn tên nhóm, cửa sổ nhóm nháp, điều kiện thành viên, quyền sau khóa và kiểm tra chia nhóm. Trả trạng thái, danh sách hoặc lỗi theo thao tác. |
| BM04 | Giảng viên phụ trách quản lý đề tài của lớp. Tên, mô tả, lựa chọn cập nhật/ngừng sử dụng. Sinh viên tra cứu trong lớp. | Kiểm tra tên/mô tả, chủ sở hữu đề tài tự đề xuất, khả dụng và khóa đề tài. |
| BM05 | Trưởng nhóm chọn ID đề tài hoặc nhập đề xuất, tên, mô tả, mục tiêu, phạm vi khi gửi. Sinh viên xem hồ sơ và lịch sử nhóm. | Phiên bản gửi có đủ dữ liệu của mục 14. Kiểm tra hạn, sĩ số, đề tài và phiên bản hồ sơ. Tạo bản sao, cập nhật trạng thái, trả cảnh báo lẻ nhóm nếu có. |
| BM06 | Giảng viên phụ trách cấu hình bốn mốc và thời lượng gửi lại, chọn hồ sơ/lần gửi, quyết định và lý do, hoặc đề nghị gia hạn riêng. Phòng Giáo vụ xử lý lịch vượt thẩm quyền. | Kiểm tra thứ tự mốc, hạn có hiệu lực, đủ thời lượng khi thông báo, đối chiếu phiên bản đang xét. Lưu quyết định, hạn và căn cứ hoặc hiển thị ngoại lệ. |
| BM07 | Giảng viên phụ trách chọn hồ sơ và GVHD, lý do bắt buộc khi thay. Phòng Giáo vụ điều phối danh sách Giảng viên lớp khi cần. | Kiểm tra lớp, định mức, phân công hiện hành, trạng thái và điều kiện thay. Trả phân công mới hoặc cảnh báo thiếu nguồn lực. Nếu muộn, ghi căn cứ lịch còn phù hợp hoặc chỉ rõ mốc cần xử lý. |
| BM08 | Giảng viên phụ trách chọn loại mốc, tên, thời điểm mở/hạn/đóng. Gia hạn chọn mốc, lớp hoặc nhóm, loại kéo dài, hạn mới và lý do. Sinh viên xem lịch hiệu lực. | Kiểm tra kiểu thời điểm, thứ tự và kế hoạch, bảo toàn lịch đã cấp và khóa chấm. Trả lịch hiệu lực và lịch sử thay đổi. Đối chiếu cơ hội nộp đúng hạn theo mục 3.10. |
| BM09 | Thành viên chọn hồ sơ, mốc, phiên bản làm căn cứ thao tác, tệp, mô tả và đường dẫn tùy chọn. | Kiểm tra thành viên, thời điểm, tệp, khóa và phiên bản. Trả phiên bản mới hoặc kết quả đã lưu khi gửi lặp cùng yêu cầu. |
| BM10 | GVHD chọn phiên bản và nhập nhận xét. Sinh viên xem phản hồi của nhóm. | Nhận xét bắt buộc khi ghi, tối đa 2.000 ký tự. Kiểm tra phân công, phạm vi và điều kiện phản hồi theo mục 3.10. |
| BM11 | Giảng viên phụ trách nhập ba trọng số. GVHD nhập điểm theo cặp Sinh viên–tiêu chí và xác nhận chốt. Phòng Giáo vụ chọn lần chốt để trả lại hoặc công bố, lý do bắt buộc khi trả. | Kiểm tra cấu hình/khóa, bài dùng chấm, độ đầy đủ điểm, giới hạn và lần chốt hiện hành. Hiển thị hoặc cập nhật đúng dữ liệu được phép. |
| BM12 | Bộ lọc lớp, trạng thái, mốc hoặc phân công tùy vai trò. Có lựa chọn xuất CSV đối với kết quả được phép. | Máy chủ áp phạm vi trước khi lọc và xuất. Trả danh sách, số liệu, cảnh báo hoặc CSV của kết quả đã công bố theo quyền. |
| BM13 | Giảng viên phụ trách chọn hồ sơ hoặc Sinh viên và nhập lý do xác nhận. Phòng Giáo vụ chọn lớp để xác nhận kết thúc sau khi xem đối chiếu. | Kiểm tra điều kiện mục 3.13–3.15 và đọc lại trong giao dịch. Trả kết quả xác nhận hoặc danh sách điều kiện còn thiếu. |

### Biểu mẫu con theo thao tác

Danh mục này chi tiết hóa BM02, BM03, BM06, BM11 và BM13. Áp dụng giới hạn dữ liệu tại mục 3.2 và quyền tại mục 3.3. Mã gốc dùng ở danh mục FR, mã con dùng khi truy vết từng Use Case và điền Bảng 3–8.

| Mã | Biểu mẫu | Tác nhân, dữ liệu, điều kiện và kết quả | Truy vết |
| --- | --- | --- | --- |
| BM02.1 | Quản lý tài khoản | Phòng Giáo vụ tạo, cập nhật, khóa hoặc cấp lại mật khẩu tạm theo thao tác được phép. Chọn tài khoản khi cập nhật, kiểm tra định danh và loại người. Lưu cấu hình hoặc xác nhận cấp lại theo mục 3.2–3.3. | FR02, UC-005–UC-006, BR20, UI03 |
| BM02.2 | Quản lý học kỳ | Phòng Giáo vụ nhập mã, tên và khoảng thời gian. Kiểm tra mã duy nhất và thời điểm bắt đầu trước thời điểm kết thúc. Trả học kỳ đã lưu hoặc lý do từ chối. | FR02, UC-007, BR20, UI03 |
| BM02.3 | Quản lý môn học | Phòng Giáo vụ nhập mã, tên và tình trạng danh mục. Kiểm tra mã duy nhất và các tham chiếu hiện có khi cập nhật. Trả môn học đã lưu. | FR02, UC-008, BR20, UI03 |
| BM02.4 | Quản lý lớp học phần | Phòng Giáo vụ chọn môn, học kỳ và nhập mã lớp. Kiểm tra khóa tham chiếu, mã và trạng thái theo mục 3.4 và 14.3. Trả thông tin lớp được tạo hoặc cập nhật. | FR02, UC-009, BR21, UI03 |
| BM02.5 | Phân bổ Sinh viên | Phòng Giáo vụ chọn lớp và danh sách Sinh viên cần gán hoặc thay đổi. Kiểm tra thuộc diện thực hiện, thành viên đã khóa và khả năng chia nhóm trước khi lưu danh sách. Kiểm tra nhóm nháp, lời mời, người ở lại và căn cứ ngoại lệ trước khóa. | FR02, FR03, UC-010, BR01–BR02, BR04, BR23, UI03, UI04 |
| BM02.6 | Phân bổ Giảng viên và chỉ định người phụ trách | Phòng Giáo vụ chọn Giảng viên, lớp và người phụ trách khi chỉ định/thay. Kiểm tra người thuộc lớp và tối đa một người phụ trách có hiệu lực. Trả danh sách hoặc phân công đã cập nhật. | FR02, UC-011, BR22, UI03 |
| BM03.1 | Thành lập và quản lý nhóm | Sinh viên nhập tên khi tạo nhóm hoặc xác nhận rời. Trưởng nhóm chọn thành viên khác khi loại hoặc xác nhận giải tán. Kiểm tra thời gian, trạng thái nháp, tên nhóm và tư cách. Trả nhóm và trạng thái thành viên sau xử lý. | FR03, UC-012, UC-014, UC-017, UC-067, BR01, BR03–BR04, UI04 |
| BM03.2 | Quản lý và phản hồi lời mời | Trưởng nhóm chọn đối tượng mời hoặc lời mời chờ để hủy. Người được mời chọn chấp nhận hoặc từ chối. Kiểm tra tư cách, nhóm, thời hạn và sĩ số. Trả trạng thái lời mời tương ứng. | FR03, UC-013, UC-015, BR03, BR23, UI04 |
| BM03.3 | Chuyển hoặc thay Trưởng nhóm | Trưởng nhóm chọn thành viên hiện có trước khóa. Với trường hợp đặc biệt đã khóa, Phòng Giáo vụ chọn thành viên thay và nhập lý do. Kiểm tra thời điểm và điều kiện từng nhánh. Trả đại diện hiện hành và lưu lịch sử. Trong UC-010, chỉ cho Phòng Giáo vụ chọn người ở lại theo mục 3.6 khi có căn cứ bắt buộc. | FR03, UC-010, UC-016, UC-058, BR04, UI04 |
| BM03.4 | Cấu hình sĩ số nhóm | Giảng viên phụ trách nhập số nguyên tối thiểu và tối đa dương. Kiểm tra thứ tự, khả năng chia nhóm và khóa cấu hình khi mở đăng ký. Trả cấu hình hoặc nguyên nhân chặn. | FR13, UC-061–UC-062, BR02, BR15, BR21, UI03 |
| BM06.1 | Cấu hình lịch đăng ký | Giảng viên phụ trách nhập bốn mốc và thời lượng gửi lại. Kiểm tra thứ tự mốc, kế hoạch lớp và điều kiện áp dụng. Trả lịch đã lưu và dữ liệu dùng khi xác nhận đưa lớp vào hoạt động. Qua hạn mà chưa từng mở, chuyển việc điều chỉnh sang BM06.4. | FR13, UC-061–UC-062, BR08, BR19, BR21, UI03 |
| BM06.2 | Xét duyệt hồ sơ | Giảng viên phụ trách xem hàng chờ, chọn hồ sơ, lần gửi, quyết định và lý do khi bắt buộc. Kiểm tra lần gửi, hạn mức và thời lượng kể từ thông báo. Trả quyết định hợp lệ hoặc thông tin ngoại lệ. | FR06, UC-024–UC-025, BR05–BR08, BR19, UI06 |
| BM06.3 | Gia hạn gửi lại hồ sơ | Giảng viên phụ trách chọn hồ sơ, hạn riêng và lý do. Đối chiếu thời lượng, hạn xét duyệt và lịch nộp có hiệu lực. Lưu hạn riêng khi trong thẩm quyền hoặc chuyển xử lý kế hoạch theo mục 3.7. | FR06, UC-063, BR08, BR19–BR20, UI06 |
| BM06.4 | Điều chỉnh kế hoạch đăng ký và xét duyệt | Phòng Giáo vụ chọn ngoại lệ, lớp chưa từng mở hoặc hồ sơ liên quan, mốc cần điều chỉnh và lý do. Đối chiếu lịch trước/sau và quyền đã cấp hợp lệ. Trả kết quả điều chỉnh và căn cứ xử lý. Đợt chưa từng mở không yêu cầu hồ sơ. | FR14, UC-059, BR08, BR20, UI11 |
| BM11.1 | Cấu hình và tra cứu tiêu chí đánh giá theo quyền | Giảng viên phụ trách nhập ba trọng số dương, tổng 100%, trong phạm vi được chỉnh. Sinh viên chọn lớp mình tham gia để đọc tiêu chí và trọng số trước khi đăng ký, kể cả khi chưa có nhóm. Trả cấu hình hoặc lý do từ chối. | FR11, UC-037, UC-070, BR15, UI08 |
| BM11.2 | Nhập, rà soát và chốt bảng điểm | GVHD chọn hồ sơ và kiểm tra bài được khóa khi bắt đầu chấm. Nhập hoặc rà soát các cặp Sinh viên–tiêu chí. Kiểm tra phân công, giới hạn điểm, dấu rà soát khi cần và điều kiện chốt. Trả bảng nháp hoặc lần chốt. | FR11, UC-039–UC-041, BR14, BR16–BR17, UI09 |
| BM11.3 | Kiểm tra và trả lại bảng điểm | Phòng Giáo vụ chọn lần chốt để xem chi tiết theo quyền và nhập lý do bắt buộc khi trả. Kiểm tra lần chốt hiện hành và trạng thái chưa công bố. Trả kết quả đưa bảng về Nháp hoặc lý do từ chối. | FR11, UC-055–UC-056, BR17, BR20, UI10 |
| BM11.4 | Công bố kết quả | Phòng Giáo vụ chọn lần chốt hiện hành của bảng đủ điều kiện và xác nhận công bố toàn bảng. Kiểm tra quyền, phiên bản và trạng thái. Trả kết quả công bố nhất quán với hồ sơ. | FR11, UC-038, BR17, BR20, UI10 |
| BM11.5 | Tra cứu kết quả cá nhân | Sinh viên chọn hồ sơ thuộc mình. Kiểm tra kết quả đã công bố và quyền trên chính bản ghi cá nhân. Trả kết quả cá nhân hoặc từ chối. | FR11, UC-042, BR17, UI10 |
| BM13.1 | Xác nhận Không hoàn thành | Giảng viên phụ trách chọn hồ sơ, căn cứ theo trạng thái nguồn và nhập lý do. Kiểm tra hạn, lần gửi và ngoại lệ liên quan trước khi ghi. Trả trạng thái hoặc điều kiện chưa đạt. Nếu thiếu bài, đối chiếu cơ hội nộp sau phân công muộn. | FR06, FR15, UC-065, BR08, BR18, UI06, UI11 |
| BM13.2 | Xác nhận Sinh viên chưa tham gia | Giảng viên phụ trách chọn Sinh viên thuộc diện thực hiện và nhập lý do. Kiểm tra hết thời gian có hiệu lực, đối chiếu tham gia và ngoại lệ. Trả ghi nhận hoặc lý do bị chặn. Chặn nếu chưa từng mở đăng ký. | FR15, UC-066, BR25, UI11 |
| BM13.3 | Đối chiếu và kết thúc lớp | Phòng Giáo vụ chọn lớp và xác nhận sau khi đối chiếu hồ sơ, Sinh viên, ngoại lệ và phân công. Kiểm tra lại trong giao dịch. Trả trạng thái Đã kết thúc hoặc các điều kiện còn thiếu. Đối chiếu mốc mở thực tế. | FR15, UC-060, BR25, UI11 |
