# Cấu hình lớp và quy tắc nghiệp vụ

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.2, 9

Xác định [quyền](01-ACTORS_AND_PERMISSIONS.md) và tra điều kiện chi tiết theo số mục tại [luồng nghiệp vụ](06-BUSINESS_FLOWS.md), [trạng thái](05-STATE_MACHINES.md), [ngoại lệ](07-BUSINESS_EXCEPTIONS.md) và [xử lý đồng thời](../contracts/CROSS_MODULE_TRANSACTIONS.md).

### 3.2. Ràng buộc định lượng và cấu hình lớp học phần

| Hạng mục | Quy định |
| --- | --- |
| **Mật khẩu và tài khoản** | Phòng Giáo vụ cấp tài khoản cá nhân và cấp lại mật khẩu tạm. Hệ thống không cho tự đăng ký hoặc khôi phục qua email. Mật khẩu mới dài **10–15 ký tự, có ít nhất 1 chữ số** (tối đa **72 byte UTF-8**) và được băm bằng **BCrypt**. Người dùng phải đổi mật khẩu tạm ở lần đăng nhập đầu tiên với mật khẩu đó. Phiên làm việc hết hạn sau **30 phút** không hoạt động. |
| **Sĩ số theo lớp** | Sĩ số tối thiểu và tối đa là số nguyên dương, tối thiểu không lớn hơn tối đa. Mặc định **2–3 Sinh viên**. Nhóm nháp có từ **1 đến sĩ số tối đa**. Nhóm gửi đăng ký phải đạt sĩ số cấu hình và điều kiện tại mục 3.5–3.6. |
| **Thời lượng gửi lại hồ sơ** | Mặc định **48 giờ**, cấu hình trước khi mở đăng ký. Chỉ cấp và lưu hạn gửi lại cho quyết định yêu cầu sửa hoặc từ chối có thời lượng gửi lại hợp lệ theo mục 3.7. |
| **Hạn mức đề tài** | Mỗi đề tài trong một lớp được duyệt cho tối đa **1 nhóm**. Đề tài tự đề xuất chỉ dành cho nhóm đề xuất. |
| **Định mức hướng dẫn** | Tối đa **10 đồ án** trên mỗi Giảng viên hướng dẫn trong từng lớp, theo mục 3.9. |
| **Tệp bài nộp** | Chỉ nhận **PDF hoặc ZIP**, dung lượng tối đa **20 MiB** (20.971.520 byte). |
| **Tiêu chí và điểm** | Giữ ba tiêu chí **Tiến độ**, **Sản phẩm**, **Báo cáo**. Trọng số mặc định lần lượt **20%**, **50%**, **30%**. Mỗi trọng số lớn hơn 0% và tổng bằng 100%. Điểm thành phần từ **0 đến 10**, tối đa hai chữ số thập phân. Công thức và điều kiện chốt áp dụng theo mục 3.11–3.12. |
| **Độ dài văn bản** | Tên nhóm tối đa **100 ký tự**. Tên đề tài tối đa **200 ký tự**. Mô tả, mục tiêu và phạm vi tối đa **5.000 ký tự** mỗi trường. Lý do xét duyệt, thay Giảng viên hướng dẫn, trả lại bảng điểm và nhận xét tối đa **2.000 ký tự** mỗi trường. Đường dẫn kho mã nguồn tối đa **2.048 ký tự**. |

Giảng viên phụ trách lớp cấu hình sĩ số, bộ tiêu chí, lịch đăng ký và thời lượng gửi lại cho lớp mình phụ trách. Sinh viên được xem bộ tiêu chí và trọng số trước khi đăng ký. Khi mở đăng ký, hệ thống khóa cấu hình sĩ số và trọng số của lớp. Thời lượng gửi lại được xác định trước khi mở đăng ký và làm căn cứ tính hạn theo mục 3.7. Gia hạn gửi lại hồ sơ đăng ký áp dụng riêng theo mục 3.7. Các hình thức điều chỉnh lịch nộp báo cáo theo lớp và nhóm áp dụng theo mục 3.10.

## 9. Danh mục quy tắc nghiệp vụ

Mỗi dòng dùng làm căn cứ soạn Bảng 9. Mục 3 quy định đầy đủ hành vi, điều kiện và ngoại lệ. Các mã BR21–BR25 dùng cho những quy tắc độc lập đã có trong ver9.

| Mã | Quy tắc | Căn cứ |
| --- | --- | --- |
| BR01 | Mỗi Sinh viên thuộc tối đa một nhóm đang hoạt động trong cùng lớp. Thay đổi danh sách phải giữ thành viên đã khóa và kiểm tra lại khả năng bố trí. Quyết định học vụ bắt buộc được xử lý theo nhánh ngoại lệ. Khi đưa người ra khỏi lớp, phải đồng bộ tư cách nhóm nháp theo mục 3.6. | 3.5–3.6, 3.15 |
| BR02 | Kiểm tra khả năng chia nhóm khi đưa lớp vào hoạt động, mở đăng ký hoặc đối chiếu danh sách thay đổi. Khi gửi lần đầu, nhóm sai sĩ số bị chặn. Nhóm đủ điều kiện được tiếp nhận, khóa và cảnh báo nếu tập còn lại không chia được. | 3.2, 3.4–3.6, 3.16, 3.18 |
| BR03 | Nhóm có một Trưởng nhóm là thành viên. Người được mời chỉ gia nhập khi chấp nhận lời mời hợp lệ sau khi kiểm tra lại tư cách, thời gian, sĩ số và trạng thái nhóm. | 3.3, 3.6 |
| BR04 | Nhóm nháp được quản lý thành viên, chuyển Trưởng nhóm và giải tán theo quyền. Lần gửi đầu khóa thành viên và đại diện. Sau khóa và trước giai đoạn chấm, Phòng Giáo vụ có thể chọn người thay từ thành viên hiện có trong trường hợp đặc biệt và lưu lý do. Trước khóa, Phòng Giáo vụ chỉ được chọn người ở lại hoặc giải tán nhóm không còn ai trong trường hợp bắt buộc tại mục 3.6. | 3.6 |
| BR05 | Mỗi nhóm có một hồ sơ. Mỗi lần gửi hợp lệ tạo bản sao bất biến. Xét duyệt dùng lần gửi hiện hành và khi xét cuối đợt phải truy được yêu cầu đã thông báo, thời điểm thông báo và hạn áp dụng. | 3.6–3.7, 3.13 |
| BR06 | Chỉ duyệt tối đa một nhóm cho mỗi đề tài trong lớp. Hồ sơ chờ chưa chiếm chỗ. Duyệt kiểm tra hạn mức trong giao dịch. Hồ sơ mất chỗ được xử lý theo trạng thái và cơ hội chọn lại có hiệu lực. | 3.7–3.8, 3.18 |
| BR07 | Đề tài tự đề xuất chỉ dành cho nhóm đề xuất. | 3.2, 3.8 |
| BR08 | Lịch đăng ký có bốn mốc. Yêu cầu sửa hoặc từ chối để gửi lại phải có lý do, thông báo và hạn còn đủ thời lượng kể từ thông báo. Gia hạn riêng và điều chỉnh kế hoạch theo thẩm quyền. Xét cuối đợt đủ sáu điều kiện. Đối chiếu ngoại lệ liên quan theo mục 14.4 và 16.5. Đề tài đã duyệt được khóa. Sau hạn lần đầu của lớp chưa từng mở, Phòng Giáo vụ điều chỉnh chính đợt đó. | 3.3, 3.7–3.8, 3.13 |
| BR09 | Phân công lần đầu cho hồ sơ Đã duyệt, tối đa một phân công còn hiệu lực. Thay thông thường và thay đặc biệt áp dụng đúng trạng thái, có lịch sử và giữ dữ liệu. Phân công kết thúc cùng hồ sơ. | 3.9, 3.14 |
| BR10 | Định mức 10 đồ án đang tính tải mỗi Giảng viên trong từng lớp. Đối chiếu năng lực khi đưa lớp hoạt động, mở đăng ký, theo dõi và phân công. Thiếu chắc chắn chặn hoạt động hoặc mở đăng ký. Có nguy cơ thì cảnh báo. Phân công muộn do điều phối phải kiểm tra riêng lịch nộp. | 3.4, 3.9, 3.14 |
| BR11 | Mỗi lớp có ít nhất một mốc tiến độ và đúng một mốc cuối kỳ, mỗi mốc có mở, hạn, đóng. Gia hạn đúng hạn và mở rộng nhận trễ áp dụng theo lớp hoặc nhóm, theo thẩm quyền, giữ quyền đã cấp và lịch đã dùng để chấm. Khôi phục cơ hội nộp đúng hạn theo mục 3.10 nếu nhóm mất cơ hội do chậm phân công. | 3.3, 3.10 |
| BR12 | Thành viên chính thức nộp tiến độ hoặc cuối kỳ khi hồ sơ Đang thực hiện hoặc Đã nộp cuối kỳ và đúng lịch có hiệu lực. Mở và hạn tính bao gồm, sau hạn đến hết thời điểm đóng ghi trễ. | 3.3, 3.10 |
| BR13 | Mỗi lần nộp hợp lệ tạo phiên bản PDF hoặc ZIP tối đa 20 MiB. Giữ phiên bản, người nộp, thời điểm, phân loại và phản hồi. Chỉ ghi nhận thành công khi lưu được tệp và dữ liệu. | 3.2, 3.10, 3.18 |
| BR14 | Sau thời điểm đóng cuối kỳ có hiệu lực, GVHD có quyền bắt đầu chấm nếu đủ điều kiện. Chọn và khóa phiên bản cuối kỳ hợp lệ mới nhất, khóa nộp và tạo một bảng điểm Nháp. | 3.10, 3.12 |
| BR15 | Lớp có ba tiêu chí cố định, tổng trọng số 100%, mặc định 20/50/30. Sinh viên xem trước đăng ký. Khóa trọng số và sĩ số khi mở đăng ký thành công. | 3.2, 3.4, 3.11 |
| BR16 | Điểm cá nhân theo từng cặp Sinh viên đã khóa và tiêu chí. Kiểm tra đủ đúng cặp và điểm hợp lệ trong khoảng 0–10. Tính tổng có trọng số và làm tròn nửa lên hai chữ số thập phân. | 3.11–3.12 |
| BR17 | GVHD chốt và chốt lại toàn bảng. Phòng Giáo vụ kiểm tra, trả lại trước công bố có lý do hoặc công bố một lần toàn bảng. Các thao tác cập nhật cặp trạng thái và giữ lần chốt liên quan. Sinh viên xem kết quả cá nhân sau công bố. | 3.3, 3.12, 3.14, 3.18 |
| BR18 | Hồ sơ Hoàn thành khi cả bảng điểm được công bố. Giảng viên phụ trách xác nhận Không hoàn thành có lý do ở các trạng thái nguồn và điều kiện đã quy định. Không hoàn thành không phát sinh bảng điểm hay điểm 0. Thiếu bài do phân công muộn phải kiểm tra cơ hội nộp và ngoại lệ trước khi kết luận. | 2, 3.7, 3.12–3.15 |
| BR19 | Dùng thời gian máy chủ. Phân biệt thời điểm quyết định, thông báo, hạn gửi lại, thời điểm ghi nhận bài và các mốc có hiệu lực. Hiển thị giờ Việt Nam. | 3.7, 3.10, 3.18 |
| BR20 | Giữ dữ liệu và lịch sử nghiệp vụ. Tài khoản, danh mục đã được tham chiếu không xóa cứng. Nhật ký quyết định được bảo toàn. Gửi lặp và cạnh tranh ghi phải cho kết quả nhất quán. | 3.7, 3.13–3.15, 3.17–3.18 |
| BR21 | Lớp đi từ Chuẩn bị sang Đang hoạt động theo xác nhận của Giảng viên phụ trách. Hệ thống kiểm tra lại điều kiện khi mở đăng ký theo lịch, ghi mốc thực tế và khóa cấu hình trong cùng thao tác. Đổi lịch khi bị chặn chưa giải quyết ngoại lệ chưa mở. | 3.4 |
| BR22 | Mỗi lớp có tối đa một Giảng viên phụ trách tại một thời điểm. Phòng Giáo vụ thay người phụ trách và giữ quyền từ các phân công hướng dẫn còn hiệu lực. | 3.3 |
| BR23 | Lời mời đang chờ chuyển sang Đã chấp nhận, Đã từ chối, Đã hủy hoặc Hết hiệu lực theo sự kiện và điều kiện tương ứng. Chấp nhận đồng thời trong một lớp chỉ có thể gia nhập một nhóm. Đối chiếu tư cách trong lớp khi thay đổi danh sách. | 3.6, 3.18 |
| BR24 | GVHD cuối cùng của hồ sơ đã kết thúc có quyền tra cứu theo mục 3.14. Quyền ghi kết thúc cùng phân công. Người từng bị thay mất quyền từ phân công cũ. | 3.14 |
| BR25 | Giảng viên phụ trách đối chiếu Sinh viên chưa tham gia theo điều kiện. Phòng Giáo vụ kết thúc lớp sau khi xử lý hồ sơ, ngoại lệ, phân công và toàn bộ Sinh viên, sau đó lớp chỉ tra cứu theo quyền. Cả hai xác nhận đều cần mốc mở đăng ký thực tế. | 3.15, 3.18 |
