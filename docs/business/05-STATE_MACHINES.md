# Trạng thái, sự kiện và danh mục UML

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.13, 13

Đọc cùng [quyền sau khi kết thúc phân công](01-ACTORS_AND_PERMISSIONS.md) và [điều kiện chuyển trạng thái](06-BUSINESS_FLOWS.md). Tên nguồn hình trong §13.2 dùng để tra tại workspace báo cáo.

### 3.13. Vòng đời hồ sơ đồ án và bảng điểm

| Hồ sơ đồ án | Mã đối chiếu | Trạng thái bảng điểm tương ứng |
| --- | --- | --- |
| Nháp | `DRAFT` | Chưa có |
| Đã gửi đăng ký | `SUBMITTED` | Chưa có |
| Yêu cầu sửa | `REVISION_REQUIRED` | Chưa có |
| Từ chối | `REJECTED` | Chưa có |
| Đã duyệt | `APPROVED` | Chưa có |
| Đang thực hiện | `IN_PROGRESS` | Chưa có |
| Đã nộp cuối kỳ | `FINAL_SUBMITTED` | Chưa có |
| Đang chấm điểm | `GRADING` | Nháp (`DRAFT`) |
| Đã chốt điểm | `GRADED` | Đã chốt (`FINALIZED`) |
| Hoàn thành | `COMPLETED` | Đã công bố (`PUBLISHED`) |
| Không hoàn thành | `NOT_COMPLETED` | Chưa có |

Các chuyển trạng thái thông thường tuân theo mục 3.7–3.10 và mục 3.12. Hoàn thành và Không hoàn thành đều là trạng thái kết thúc hồ sơ. Hoàn thành phát sinh khi công bố thành công toàn bộ bảng điểm.

**Xác nhận Không hoàn thành.** Giảng viên phụ trách lớp xác nhận trong phạm vi lớp, dựa vào một trong các trường hợp sau và phải ghi lý do.

| Trạng thái trước xác nhận | Điều kiện |
| --- | --- |
| Nháp | Nhóm nháp còn thuộc quy trình quản lý, đã qua hạn đăng ký lần đầu, chưa từng gửi đăng ký và không còn ngoại lệ liên quan cần xử lý |
| Đã gửi đăng ký | Xét duyệt cuối đợt và đáp ứng đủ sáu điều kiện tại mục 3.7 |
| Yêu cầu sửa hoặc Từ chối | Đã qua hạn gửi lại đang áp dụng, chưa gửi lại và không còn ngoại lệ cần xử lý theo mục 3.7 |
| Đã duyệt | Nhóm không thể tiếp tục thực hiện đồ án vì lý do đã được xác minh. Thiếu Giảng viên hướng dẫn không phải lý do xác nhận. |
| Đang thực hiện | Nhóm dừng thực hiện, hoặc đã qua thời điểm đóng nhận bài cuối kỳ có hiệu lực của nhóm mà chưa có bài cuối kỳ hợp lệ. Với căn cứ thiếu bài sau phân công muộn do tổ chức, phải chứng minh nhóm đã có cơ hội nộp đúng hạn theo mục 3.10 và không còn ngoại lệ liên quan. |

Xác nhận thành công chuyển hồ sơ sang Không hoàn thành, lưu tài khoản, thời điểm, lý do và trạng thái trước đó. Với xét duyệt cuối đợt, lưu căn cứ gồm lần gửi được xét, yêu cầu trước đó, thời điểm thông báo và hạn gửi lại đã áp dụng. Hệ thống khóa thao tác nhóm theo mục 3.6, kết thúc phân công hướng dẫn còn hiệu lực nếu có, giải phóng định mức và giữ lịch sử theo mục 3.14. Khi nguyên nhân liên quan đến chậm xét duyệt hoặc điều phối nguồn lực, xử lý ngoại lệ và xác minh điều kiện tương ứng trước khi xác nhận. Không tạo bảng điểm, tự động cho điểm 0 hoặc kết luận Trượt. Chỉ các trạng thái nguồn và điều kiện trong bảng trên được áp dụng. Hồ sơ Đã gửi đăng ký chưa được xử lý vẫn chờ xét duyệt theo mục 3.7. Hồ sơ đã nộp cuối kỳ hợp lệ tiếp tục luồng chấm, chốt và công bố.

## 13. Mô hình trạng thái và danh mục UML

### 13.1. Trạng thái và sự kiện

| Đối tượng | Trạng thái hoặc điều kiện | Sự kiện và điều kiện chuyển |
| --- | --- | --- |
| Lớp học phần | Chuẩn bị → Đang hoạt động → Đã kết thúc | Giảng viên phụ trách xác nhận hoạt động khi đủ điều kiện. Mở đăng ký là sự kiện hệ thống trong Đang hoạt động, kiểm tra lại và ghi mốc mở thực tế. Phòng Giáo vụ kết thúc theo mục 3.15. Không kết thúc khi chưa từng mở. |
| Nhóm | Nháp đang hoạt động, đã khóa thành viên, đã giải tán | Tạo nhóm khi đủ điều kiện. Gửi lần đầu hợp lệ đặt khóa thành viên và đại diện. Giải tán chỉ áp dụng cho nhóm nháp, làm hết hiệu lực lời mời chờ và giữ lịch sử. Thay đại diện đặc biệt giữ khóa thành viên. Đóng tác nghiệp theo trạng thái hồ sơ. Khi thay đổi danh sách, xử lý nhóm nháp theo mục 3.6. |
| Lời mời | Chờ phản hồi → Đã chấp nhận / Đã từ chối / Đã hủy / Hết hiệu lực | Chấp nhận hoặc từ chối theo người được mời, hủy theo Trưởng nhóm. Hết hiệu lực theo sự kiện mục 3.6, gồm nhóm đầy, đã khóa, giải tán, hết thời gian, hồ sơ kết thúc hoặc người được mời đã vào nhóm khác. Kiểm tra cả mất tư cách trong lớp. |
| Phân công hướng dẫn | Còn hiệu lực, đã kết thúc | Tạo khi phân công lần đầu hoặc thay. Khi thay, kết thúc bản cũ và tạo bản mới cùng giao dịch. Khi hồ sơ kết thúc, kết thúc phân công và áp dụng tra cứu lịch sử. |
| Phiên bản bài nộp | Bản ghi từng lần nộp, phân loại đúng hạn hoặc trễ, tham chiếu phiên bản bị khóa để chấm | Mỗi lượt hợp lệ tạo một bản ghi. Khi bắt đầu chấm, khóa nộp và tham chiếu đúng bản cuối kỳ hợp lệ mới nhất. Gia hạn không đổi phân loại cũ. |
| Bảng điểm | Chưa có → Nháp → Đã chốt → Đã công bố, hoặc Đã chốt → Nháp | Chuyển cặp hồ sơ và bảng điểm theo mục 3.12. Tạo một bảng lúc bắt đầu chấm. Trả lại, chốt lại và công bố đều tham chiếu đúng lần chốt. |

Bảng sau dùng mã lưu trữ của mục 3.13 để đối chiếu kỹ thuật. Khi vẽ báo cáo dùng tên nghiệp vụ tiếng Việt.

| Hồ sơ nguồn → đích | Sự kiện và điều kiện |
| --- | --- |
| DRAFT → SUBMITTED | Trưởng nhóm gửi lần đầu khi đợt đã mở, trong hạn, nhóm và đề tài hợp lệ. Khóa nhóm và cảnh báo lẻ nhóm khi cần. |
| SUBMITTED → REVISION_REQUIRED hoặc REJECTED | Giảng viên phụ trách có căn cứ và hạn gửi lại còn đủ thời lượng tại thời điểm thông báo. |
| REVISION_REQUIRED → REJECTED | Đề tài mất chỗ, cấp được hạn hợp lệ để chọn lại và ghi lý do. Nếu lần gửi đã đổi, kiểm tra trạng thái/lần gửi mới. |
| REVISION_REQUIRED hoặc REJECTED → SUBMITTED | Trưởng nhóm gửi lại trong hạn có hiệu lực. Tạo bản sao mới và giữ khóa nhóm. |
| SUBMITTED → APPROVED | Giảng viên phụ trách duyệt đúng lần gửi, đề tài còn hạn mức. |
| APPROVED → IN_PROGRESS | Phân công lần đầu cho người đủ điều kiện. Khi phân công muộn, xử lý lịch độc lập theo mục 3.10. |
| IN_PROGRESS → FINAL_SUBMITTED | Lần đầu nhận bài cuối kỳ hợp lệ của thành viên chính thức. Nộp tiến độ và các lần nộp cuối kỳ sau giữ trạng thái thích hợp. |
| FINAL_SUBMITTED → GRADING | GVHD bắt đầu chấm sau thời điểm đóng có hiệu lực, khóa bản cuối kỳ và tạo bảng Nháp. |
| GRADING → GRADED | GVHD chốt đủ điểm và hoàn tất rà soát khi có phân công thay đặc biệt. |
| GRADED → GRADING | Phòng Giáo vụ trả lại đúng lần chốt với lý do, đưa bảng về Nháp và giữ khóa. |
| GRADED → COMPLETED | Phòng Giáo vụ công bố toàn bảng của đúng lần chốt. Kết thúc phân công. |
| DRAFT, SUBMITTED, REVISION_REQUIRED, REJECTED, APPROVED hoặc IN_PROGRESS → NOT_COMPLETED | Giảng viên phụ trách xác nhận theo điều kiện riêng từng trạng thái tại mục 3.13. Với SUBMITTED phải đủ sáu điều kiện xét cuối đợt tại mục 3.7. Lưu căn cứ, đóng tác nghiệp và kết thúc phân công nếu có. Với IN_PROGRESS và căn cứ thiếu bài sau phân công muộn, kiểm tra mục 3.10 trước khi xác nhận. |

### 13.2. Danh mục sơ đồ

UML01–UML03 là mã đối chiếu từ design ver1 cho nội dung Use Case. Bản báo cáo xuất sáu hình UC1–UC6. Sơ đồ trạng thái, tuần tự, hoạt động và lớp có thể tách khi cần đọc rõ các nhánh. Tên tệp dưới đây là nguồn mẫu để đối chiếu trong đợt đồng bộ.

| Mã | Hình và phạm vi | Nội dung cần thể hiện và nguồn |
| --- | --- | --- |
| UML01 | UC1–UC6 | Chức năng và biên hệ thống theo sáu tác nhân. Nguồn Use Case (`UseCase/`). |
| UML02 | Phần nhóm, đề tài, đăng ký, xét duyệt và phân công trong UC2, UC3, UC5, UC6 | Đối chiếu FR02–FR07 và FR13–FR15, phân biệt việc quản lý lớp, quyết định hồ sơ và hành vi của nhóm. |
| UML03 | Phần hướng dẫn, nộp, chấm và công bố trong UC2–UC5 | Đối chiếu FR08–FR12. Giữ mã chuyển quyền ở mục 12. |
| UML04 | Trạng thái hồ sơ, bảng điểm và lớp | Thể hiện bảng chuyển mục 13.1, phối hợp hai trạng thái khi chấm/trả/công bố, nhánh Không hoàn thành và vòng đời lớp. Nguồn trạng thái hồ sơ (`TrangThai/TrangThaiHoSoDoAn.puml`). |
| UML05 | Trạng thái lời mời và điều kiện vòng đời nhóm | Đủ năm trạng thái lời mời. Biểu diễn nhóm nháp giải tán và sự kiện khóa làm hết hiệu lực lời mời. |
| UML06 | Tuần tự lập nhóm, gửi, xét duyệt và gia hạn đăng ký | Kiểm tra cùng lớp, khóa/cảnh báo lẻ nhóm, hết chỗ, thời điểm thông báo và nhánh xét cuối đợt. Gửi đăng ký (`TuanTu/DangKyDeTai.puml`), Xét duyệt (`TuanTu/XetDuyetDangKy.puml`). |
| UML07 | Tuần tự phân công/thay GVHD | Kiểm tra năng lực, trạng thái, phân công hiện hành, trường hợp thay khi đang chấm và lịch sử. Phân công lần đầu (`TuanTu/PhanCongLanDau.puml`), Thay GVHD (`TuanTu/ThayGiangVienHuongDan.puml`). |
| UML08 | Tuần tự nộp và phản hồi | Nhánh nộp tiến độ/cuối kỳ, lịch có hiệu lực, phiên bản lỗi thời, gửi lặp, trường hợp lưu tệp thất bại. Nộp (`TuanTu/NopBaoCao.puml`), Phản hồi (`TuanTu/PhanHoiBaoCao.puml`). |
| UML09 | Tuần tự bắt đầu chấm, nhập điểm, chốt, kiểm tra, trả lại và công bố | Tách quyền GVHD và Phòng Giáo vụ. Thể hiện khóa phiên bản, chốt lại, yêu cầu dùng lần chốt cũ và cạnh tranh trả–công bố. Bắt đầu chấm (`TuanTu/BatDauChamDiem.puml`), Nhập nháp (`TuanTu/NhapVaLuuNhapDiem.puml`), Chốt (`TuanTu/ChotBangDiem.puml`), Công bố (`TuanTu/CongBoDiem.puml`). |
| UML10 | Hoạt động từ chuẩn bị lớp đến phân công | Làn Phòng Giáo vụ, Giảng viên phụ trách, Sinh viên/Trưởng nhóm và hệ thống. Có nhánh chặn mở đăng ký, lẻ nhóm, gia hạn/ngoại lệ và hết chỗ. Nguồn hoạt động đăng ký (`HoatDong/HoatDongDangKyXetDuyet.puml`). Thể hiện điều chỉnh đợt chưa mở, xử lý nhóm nháp khi đổi danh sách và kiểm tra lịch sau phân công muộn. |
| UML11 | Hoạt động từ thực hiện tới kết thúc | Làn thành viên, GVHD, Giảng viên phụ trách, Phòng Giáo vụ và hệ thống. Có nhánh gia hạn, nộp trễ, thiếu bài, trả bảng điểm và đối chiếu kết thúc lớp. Nguồn hoạt động nộp và chấm (`HoatDong/HoatDongNopChamCongBo.puml`). |
| UML12 | Lớp phân tích | Lớp, danh sách lớp, nhóm, lời mời, hồ sơ, đề tài, lịch, phân công, phiên bản, tiêu chí, bảng điểm và lịch sử nghiệp vụ. Ghi bội số theo mục 14. Nguồn tổng quan (`SoDoLop/UML12_TongQuan.puml`). |
| UML13 | Lớp thiết kế | Quyền và giao dịch ở dịch vụ, ánh xạ DTO và thực thể, phương thức theo xử lý mục 16. Đăng ký và xét duyệt (`SoDoLop/ThietKeDangKyXetDuyet.puml`), Chấm và công bố (`SoDoLop/ThietKeChamDiemCongBo.puml`). |
| UML14 | Thành phần và triển khai | Trình duyệt, ứng dụng, PostgreSQL, kho tệp và biên phân quyền. Chi tiết theo quyết định kiến trúc đã xác nhận. |
