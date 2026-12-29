# Luồng nghiệp vụ trong vòng đời lớp

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.4–3.12, 3.15–3.16

Áp dụng đồng thời [cấu hình lớp](02-BUSINESS_RULES.md), [quyền](01-ACTORS_AND_PERMISSIONS.md), [trạng thái](05-STATE_MACHINES.md), [ngoại lệ](07-BUSINESS_EXCEPTIONS.md) và [điều kiện giao dịch](../contracts/CROSS_MODULE_TRANSACTIONS.md).

- [3.4. Vòng đời và điều kiện hoạt động của lớp học phần](#muc-3-4)
- [3.5. Sĩ số nhóm và khả năng tổ chức lớp](#muc-3-5)
- [3.6. Thành lập nhóm, quản lý thành viên và lời mời](#muc-3-6)
- [3.7. Lịch đăng ký, xét duyệt và gửi lại hồ sơ](#muc-3-7)
- [3.8. Quản lý đề tài và hạn mức đăng ký](#muc-3-8)
- [3.9. Phân công, thay GVHD và năng lực hướng dẫn](#muc-3-9)
- [3.10. Mốc nộp, gia hạn và quản lý phiên bản](#muc-3-10)
- [3.11. Tiêu chí đánh giá và công thức tính điểm](#muc-3-11)
- [3.12. Chấm, chốt, trả lại và công bố bảng điểm](#muc-3-12)
- [3.15. Sinh viên chưa tham gia và kết thúc lớp](#muc-3-15)
- [3.16. Theo dõi tình hình lớp và cảnh báo nghiệp vụ](#muc-3-16)

<a id="muc-3-4"></a>

### 3.4. Vòng đời và điều kiện hoạt động của lớp học phần

Phòng Giáo vụ tạo lớp ở trạng thái Chuẩn bị, phân bổ Sinh viên và Giảng viên, chỉ định Giảng viên phụ trách lớp. Giảng viên phụ trách lớp thiết lập sĩ số, bộ tiêu chí, lịch đăng ký và lịch nộp. Sinh viên được xem bộ tiêu chí và trọng số trước khi gửi đăng ký.

| Trạng thái trước | Thao tác và chủ thể | Trạng thái sau |
| --- | --- | --- |
| Chuẩn bị | Giảng viên phụ trách lớp xác nhận đưa lớp đủ điều kiện vào hoạt động | Đang hoạt động |
| Đang hoạt động | Phòng Giáo vụ xác nhận kết thúc sau khi đối chiếu theo mục 3.15 | Đã kết thúc |

Để đưa lớp vào hoạt động, học kỳ, môn học và lớp phải hợp lệ. Lớp phải có Giảng viên phụ trách, danh sách Sinh viên thuộc diện làm đồ án, sĩ số chia nhóm khả thi, đủ năng lực hướng dẫn tối thiểu và bộ tiêu chí hợp lệ. Lịch đăng ký và lịch nộp phải nhất quán, có ít nhất một mốc tiến độ và đúng một mốc cuối kỳ. Áp dụng mục 3.5, mục 3.7, mục 3.9, mục 3.10 và mục 3.11. Số lượng đề tài có sẵn dùng để cảnh báo. Sinh viên có thể tự đề xuất theo mục 3.8.

Hệ thống mở đăng ký theo lịch cho lớp Đang hoạt động sau khi kiểm tra lại các điều kiện trên và ghi nhận thời điểm mở thực tế. Nếu điều kiện không còn đạt, hệ thống chặn mở và hiển thị nguyên nhân cho Giảng viên phụ trách lớp và Phòng Giáo vụ. Sau khi khắc phục, chỉ mở trong lịch đăng ký hợp lệ. Nếu đã qua hạn lần đầu mà chưa từng mở, xử lý theo mục 3.7. Khi mở thành công, hệ thống khóa sĩ số và trọng số trong cùng thao tác. Trạng thái Đang hoạt động bao quát các giai đoạn đăng ký, thực hiện, chấm và công bố. Đã kết thúc chỉ cho phép tra cứu theo quyền còn được cấp.

Khi đến lịch nhưng bị chặn, ghi ngoại lệ chưa mở đăng ký của lớp. Nếu khắc phục trong khoảng còn hiệu lực, hệ thống kiểm tra lại và mở khi đủ điều kiện, kể cả đúng hạn lần đầu. Chỉ giải quyết ngoại lệ này cùng lúc ghi nhận mở thành công. Đến ngày dự kiến, sửa lịch hoặc gỡ một nguyên nhân chặn đều chưa chứng minh lớp đã mở.

<a id="muc-3-5"></a>

### 3.5. Sĩ số nhóm và khả năng tổ chức lớp

- **Cấu hình.** Sĩ số tối thiểu và tối đa theo mục 3.2. Với `R` Sinh viên còn cần bố trí nhóm, điều kiện khả thi là `R = 0` hoặc `ceil(R / sĩ số tối đa) ≤ floor(R / sĩ số tối thiểu)`. Đây là kiểm tra khả năng chia thành các nhóm hợp lệ về sĩ số.
- **Khi thiết lập và mở đăng ký.** Kiểm tra toàn bộ Sinh viên thuộc diện thực hiện đồ án, cùng các điều kiện tại mục 3.4. Lớp 40 người với cấu hình đúng 3 người mỗi nhóm không thể mở đăng ký. Giảng viên phụ trách chỉnh cấu hình trước khi đăng ký được mở.
- **Khi gửi lần đầu.** Kiểm tra sĩ số nhóm theo cấu hình của lớp. Với lần gửi đủ các điều kiện bắt buộc, trừ nhóm sắp khóa và thành viên đã nằm trong các nhóm khóa khỏi tập cần bố trí. Tính người chưa có nhóm và thành viên nhóm nháp còn lại vào `R`. Nếu `R` không thể chia nhóm, hệ thống vẫn tiếp nhận hồ sơ, khóa nhóm và hiển thị cảnh báo theo mục 3.16. Ví dụ lớp 40 người, cấu hình 2–3, đã khóa 12 nhóm ba người. Nếu trong bốn người còn lại có một nhóm ba người gửi hợp lệ, hệ thống tiếp nhận và cảnh báo còn một Sinh viên chưa thể bố trí nhóm theo cấu hình. Nhóm sai sĩ số hoặc vi phạm điều kiện gửi khác vẫn bị chặn.
- **Khi thay đổi danh sách lớp.** Phòng Giáo vụ kiểm tra lại khả năng chia nhóm trên danh sách dự kiến, trừ những Sinh viên đã có nhóm khóa khỏi tập cần bố trí. Thao tác thông thường phải giữ nguyên thành viên khóa và khả năng chia nhóm còn lại. Quyết định học vụ bắt buộc gây bất khả thi được chuyển sang xử lý ngoại lệ có ghi nhận. Không tự thay thành viên đã khóa. Kiểm tra danh sách lớp và lần gửi đầu trên dữ liệu nhất quán theo mục 3.18.

Trước khi đưa Sinh viên ra khỏi diện làm đồ án, kiểm tra cả nhóm nháp theo mục 3.6. Người chưa có nhóm được cập nhật khi đủ điều kiện. Với thành viên thường của nhóm nháp đang hoạt động, kết thúc lượt thành viên cùng lúc cập nhật danh sách lớp. Nhóm còn lại có thể dưới sĩ số tối thiểu lúc nháp nhưng phải đủ sĩ số khi gửi. Nếu nhóm đã khóa, áp dụng mục 3.17. Không bỏ qua kiểm tra khả năng chia nhóm khi đổi đại diện hoặc giải tán.

<a id="muc-3-6"></a>

### 3.6. Thành lập nhóm, quản lý thành viên và lời mời

Mỗi Sinh viên thuộc tối đa một nhóm đang hoạt động trong cùng lớp. Mỗi nhóm đang hoạt động có từ một thành viên tới sĩ số tối đa, một Trưởng nhóm thuộc nhóm và một hồ sơ đồ án. Người tạo nhóm giữ vai trò Trưởng nhóm ban đầu. Sinh viên được mời phải chấp nhận lời mời hợp lệ để trở thành thành viên.

| Thao tác | Trước lần gửi đầu, khi nhóm nháp còn hoạt động (thao tác thông thường cần còn thời gian thành lập) | Sau lần gửi đầu |
| --- | --- | --- |
| Gửi hoặc hủy lời mời đang chờ | Trưởng nhóm | — |
| Chấp nhận hoặc từ chối lời mời đang chờ | Sinh viên được mời | — |
| Rời nhóm | Thành viên không giữ vai trò Trưởng nhóm | — |
| Loại thành viên | Trưởng nhóm loại thành viên khác | — |
| Chuyển vai trò Trưởng nhóm | Trưởng nhóm chuyển cho thành viên hiện có | — |
| Giải tán | Trưởng nhóm xác nhận thao tác. Phòng Giáo vụ chỉ xử lý ngoại lệ học vụ bên dưới | — |
| Thay Trưởng nhóm trong trường hợp đặc biệt | Phòng Giáo vụ chỉ xử lý ngoại lệ học vụ bên dưới | Phòng Giáo vụ theo điều kiện bên dưới |

**Nhóm nháp.** Thời gian thành lập nhóm phục vụ lần đăng ký đầu trong đợt đăng ký chính. Trưởng nhóm của nhóm nhiều người phải chuyển vai trò trước khi rời. Trưởng nhóm duy nhất giải tán nhóm nếu muốn rời. Trưởng nhóm cũng được giải tán nhóm nháp có nhiều thành viên. Khi giải tán, nhóm ngừng hoạt động, các thành viên trở lại tình trạng chưa có nhóm, lời mời đang chờ hết hiệu lực. Giữ lịch sử nhóm và hồ sơ Nháp đã ngừng tham gia quy trình. Hồ sơ này được loại khỏi tập hồ sơ đang quản lý khi kết thúc lớp theo mục 3.15.

**Thay đổi danh sách lớp khi có Trưởng nhóm nháp.** Chặn cập nhật thông thường nếu người bị đưa ra khỏi lớp còn là Trưởng nhóm. Khi còn thời gian lập nhóm, người này phải chuyển vai trò cho thành viên ở lại hoặc giải tán nếu là người duy nhất. Sau đó kiểm tra lại danh sách trước khi lưu. Hết thời gian lập nhóm không tự cấp thêm quyền.

**Ngoại lệ học vụ trước khóa.** Chỉ khi có quyết định học vụ bắt buộc đưa Trưởng nhóm ra khỏi lớp và người đó không thể thao tác, Phòng Giáo vụ được xử lý trong lần cập nhật danh sách. Với nhóm nháp còn thuộc quy trình, nếu còn người ở lại, Phòng Giáo vụ phải chọn một thành viên hiện hành ở lại làm Trưởng nhóm. Nếu không còn ai, giải tán nhóm và giữ lịch sử như trên. Không tự chọn người thay, không mở quyền quản lý nhóm thường xuyên. Lưu căn cứ, lý do, tài khoản, thời điểm và đại diện trước/sau hoặc kết quả giải tán. Ngoại lệ này không mở lại nhóm đã kết thúc hoặc cho phép sửa danh sách đã khóa.

**Khóa nhóm.** Gửi lần đầu thành công khóa danh sách thành viên và vai trò Trưởng nhóm. Yêu cầu sửa, từ chối và gửi lại giữ nguyên các khóa. Sau khi khóa, nếu Trưởng nhóm không thể tiếp tục và nhóm vẫn cần người đại diện trước giai đoạn chấm, Phòng Giáo vụ được chọn một thành viên hiện có thay thế. Lưu người cũ, người mới, lý do, tài khoản thực hiện và thời điểm. Thao tác chỉ chuyển quyền đại diện. Hồ sơ Không hoàn thành khóa toàn bộ thao tác quản lý nhóm và làm hết hiệu lực lời mời đang chờ.

| Trạng thái lời mời | Điều kiện ghi nhận |
| --- | --- |
| Chờ phản hồi | Trưởng nhóm gửi lời mời hợp lệ |
| Đã chấp nhận | Sinh viên chấp nhận và trở thành thành viên |
| Đã từ chối | Sinh viên từ chối lời mời đang chờ |
| Đã hủy | Trưởng nhóm thu hồi lời mời đang chờ |
| Hết hiệu lực | Lời mời đang chờ mất điều kiện sử dụng |

Lời mời đang chờ hết hiệu lực khi người được mời đã tham gia nhóm khác trong lớp, nhóm đã đủ sĩ số tối đa, gửi đăng ký lần đầu, giải tán, hết thời gian thành lập nhóm hoặc hồ sơ của nhóm đã kết thúc. Giữ các trạng thái đã ghi nhận để đối chiếu. Khi chấp nhận, kiểm tra lại quyền, thời hạn, sĩ số, trạng thái nhóm và tư cách thành viên. Nếu Sinh viên chấp nhận đồng thời hai lời mời trong lớp thì tối đa một thao tác được ghi nhận thành công. Áp dụng mục 3.18 khi việc chấp nhận xảy ra đồng thời với khóa hoặc giải tán nhóm. Khi cập nhật danh sách lớp, cho hết hiệu lực các lời mời chờ mất điều kiện, gồm lời mời đến người không còn thuộc diện tham gia và lời mời của nhóm bị giải tán. Giữ lịch sử phản hồi.

<a id="muc-3-7"></a>

### 3.7. Lịch đăng ký, xét duyệt và gửi lại hồ sơ

Mỗi lớp có một đợt đăng ký chính. Giảng viên phụ trách lớp thiết lập bốn mốc theo thứ tự `mở đăng ký < hạn lần đầu ≤ hạn hoàn tất gửi lại ≤ hạn hoàn tất xét duyệt`.

| Mốc | Ý nghĩa |
| --- | --- |
| Thời điểm mở đăng ký | Bắt đầu tiếp nhận lần gửi đầu khi lớp đủ điều kiện |
| Hạn đăng ký lần đầu | Nhận hồ sơ mới đến hết thời điểm này |
| Hạn hoàn tất gửi lại | Giới hạn chung của các lần gửi lại thông thường |
| Hạn hoàn tất xét duyệt | Hạn xử lý hồ sơ theo kế hoạch lớp |

**Đợt chính chưa từng mở.** Nếu chưa có thời điểm mở thực tế và đã qua hạn lần đầu, chỉ Phòng Giáo vụ được điều chỉnh lịch của chính đợt này theo ngoại lệ cấp lớp. Ghi lý do, người thực hiện, thời điểm, lịch cũ và mới. Bố trí khoảng đăng ký còn sử dụng được, kiểm tra cả bốn mốc, kế hoạch lớp và điều chỉnh mốc nộp chịu ảnh hưởng theo mục 3.10 nếu cần. Không yêu cầu hồ sơ, không tạo đợt khác hoặc cấp hạn gửi lại. Hệ thống kiểm tra lại theo mục 3.4 khi mở theo lịch mới. Khi đã từng mở, không áp dụng nhánh này.

**Gửi lần đầu và gửi lại.** Trưởng nhóm gửi hồ sơ Nháp của nhóm đang hoạt động trong khoảng đăng ký đã mở. Kiểm tra sĩ số và cảnh báo lẻ nhóm theo mục 3.5. Lần gửi hợp lệ lưu một bản sao bất biến, khóa nhóm theo mục 3.6 và chuyển hồ sơ sang Đã gửi đăng ký. Hồ sơ Yêu cầu sửa hoặc Từ chối được gửi lại đến hết hạn có hiệu lực. Lần gửi lại hợp lệ tạo bản sao mới và chuyển hồ sơ về Đã gửi đăng ký. Số lần gửi lại căn cứ vào thời gian còn hiệu lực.

**Xét duyệt thông thường.** Giảng viên phụ trách lớp xét hồ sơ Đã gửi đăng ký trong lớp mình phụ trách. Hồ sơ đạt yêu cầu và đáp ứng điều kiện đề tài được chuyển sang Đã duyệt, kể cả khi xét hồ sơ nộp lại ở cuối đợt. Khi còn đủ thời lượng gửi lại, giảng viên có thể yêu cầu sửa để nhóm chỉnh nội dung của cùng đề tài hoặc từ chối để nhóm chọn hoặc đề xuất đề tài khác. Cả hai quyết định phải có lý do, được thông báo cho nhóm và đi kèm hạn có hiệu lực. Việc xử lý hồ sơ Yêu cầu sửa khi đề tài hết chỗ áp dụng theo mục 3.8.

**Hạn gửi lại thông thường.** Hạn được tính theo công thức `min(hạn hoàn tất gửi lại, max(hạn lần đầu, thời điểm quyết định + thời lượng gửi lại))`. Dùng thời gian máy chủ. Thời điểm nhóm được thông báo là thời điểm máy chủ ghi nhận thành công việc cung cấp quyết định và nội dung phản hồi trên hệ thống để thành viên nhóm có quyền truy cập. Thời điểm thành viên đăng nhập hoặc đọc phản hồi không tham gia tính hạn. Tại thời điểm thông báo quyết định, hạn phải nằm sau thời điểm thông báo và khoảng thời gian còn lại phải đủ thời lượng gửi lại đã cấu hình, mặc định 48 giờ. Hệ thống ghi nhận quyết định cùng hạn áp dụng, nội dung phản hồi, thời điểm nhóm được thông báo và lý do. Trường hợp không đáp ứng điều kiện thời gian được xử lý theo nhánh ngoại lệ hoặc xét duyệt cuối đợt dưới đây. Không cấp hạn đã hết hoặc hạn không đủ thời lượng theo quy định.

**Ngoại lệ và gia hạn gửi lại.** Hệ thống cảnh báo và tiếp tục theo dõi khi nhóm chưa có cơ hội xử lý hợp lệ vì giảng viên xét duyệt muộn, có yêu cầu sửa mới chưa được thông báo, mất đề tài vào cuối đợt hoặc thiếu thời gian do nguyên nhân tổ chức. Giữ hồ sơ trong trạng thái hiện hành trong khi xử lý ngoại lệ. Giảng viên phụ trách lớp được gia hạn gửi lại cho hồ sơ cụ thể khi vẫn bố trí đủ thời lượng gửi lại và xét duyệt trước hạn hoàn tất xét duyệt trong kế hoạch hiện hành, phù hợp với lịch nộp bài có hiệu lực. Nếu cần điều chỉnh hạn xét duyệt chung hoặc các mốc tiếp theo, Phòng Giáo vụ xử lý trong phạm vi quản lý kế hoạch lớp. Ghi lý do, người thực hiện, thời điểm và hạn trước, sau cùng hồ sơ chịu tác động. Quyết định yêu cầu sửa hoặc từ chối để gửi lại chỉ được ghi nhận khi đã có hạn hợp lệ. Hạn riêng hợp lệ được ưu tiên khi tiếp nhận và xét hết hạn. Gia hạn áp dụng cho hồ sơ được chỉ định trong đợt đăng ký hiện có.

**Xét duyệt cuối đợt.** Giảng viên phụ trách lớp được xác nhận Không hoàn thành trực tiếp từ Đã gửi đăng ký khi đồng thời đáp ứng đủ sáu điều kiện dưới đây.

1. Hồ sơ hiện ở trạng thái Đã gửi đăng ký.
2. Đã qua thời điểm hoàn tất gửi lại áp dụng cho hồ sơ. Đối chiếu hạn hoàn tất gửi lại của lớp và hạn riêng được gia hạn hợp lệ nếu hạn riêng kéo dài cơ hội gửi lại.
3. Nhóm đã được thông báo yêu cầu cần chỉnh sửa ở lần xét duyệt trước và đã được cấp đủ thời lượng gửi lại theo quy định.
4. Nhóm đã gửi lại, nhưng lần gửi hiện hành vẫn không đáp ứng yêu cầu đã được thông báo.
5. Không còn ngoại lệ liên quan chưa xử lý, không còn hạn riêng có hiệu lực và việc chậm xử lý của giảng viên không làm mất cơ hội chỉnh sửa của nhóm.
6. Giảng viên phụ trách lớp đánh giá và ghi lý do cụ thể, đối chiếu được với yêu cầu đã thông báo và lần gửi đang xét.

Đúng tại thời điểm hết hạn, nhóm vẫn có thể sử dụng quyền gửi lại còn hiệu lực. Yêu cầu chuyên môn mới hoặc việc mất đề tài ở cuối đợt phải được xử lý theo nhánh ngoại lệ khi nhóm chưa có cơ hội xử lý. Không sử dụng các trường hợp này làm căn cứ xác nhận Không hoàn thành trực tiếp.

**Hồ sơ chưa xử lý.** Sau hạn xét duyệt, hồ sơ còn Đã gửi đăng ký vẫn chờ người phụ trách xử lý và được cảnh báo quá hạn. Chỉ xác nhận Không hoàn thành theo điều kiện tại mục 3.13. Việc hết hạn chung hoặc chưa có quyết định xét duyệt không tự làm thay đổi trạng thái. Nhóm đã được duyệt và phân công có thể thực hiện theo quyền và mốc nộp có hiệu lực.

<a id="muc-3-8"></a>

### 3.8. Quản lý đề tài và hạn mức đăng ký

- **Hạn mức.** Mỗi đề tài được duyệt cho tối đa một nhóm trong một lớp. Chỉ phê duyệt thành công mới chiếm hạn mức. Đề tài tự đề xuất dành riêng cho nhóm đề xuất. Giữ đề tài đã duyệt và lịch sử xét duyệt. Nhu cầu đổi đề tài sau duyệt xử lý theo quy trình bên ngoài phiên bản đầu tại mục 3.17.
- **Đề tài hết chỗ khi hồ sơ Nháp.** Hiển thị đề tài hết chỗ và yêu cầu nhóm chọn hoặc đề xuất phương án khác khi gửi.
- **Đề tài hết chỗ khi hồ sơ Đã gửi đăng ký hoặc Yêu cầu sửa.** Hệ thống hỗ trợ xác định các hồ sơ bị ảnh hưởng. Khi bố trí được hạn gửi lại hợp lệ, Giảng viên phụ trách lớp ghi quyết định Từ chối có lý do hết hạn mức. Hồ sơ đang Yêu cầu sửa được chuyển trực tiếp sang Từ chối trong trường hợp này. Nhóm được chọn hoặc đề xuất đề tài khác, giữ khóa thành viên và các bản sao đã gửi. Nếu đề tài hết chỗ vào cuối đợt và nhóm chưa có cơ hội lựa chọn lại, áp dụng nhánh ngoại lệ theo mục 3.7. Giữ hồ sơ và lịch sử trong thời gian xử lý. Hết hạn mức đề tài không tự tạo quyết định Không hoàn thành.
- **Kiểm soát đồng thời.** Kiểm tra hồ sơ, lần gửi và hạn mức tại thời điểm ghi quyết định. Duyệt thành công tối đa một hồ sơ cho đề tài còn chỗ. Nếu hồ sơ Yêu cầu sửa vừa được gửi lại trước khi có quyết định từ chối, xử lý trên hồ sơ Đã gửi đăng ký hiện hành theo mục 3.18.

<a id="muc-3-9"></a>

### 3.9. Phân công, thay GVHD và năng lực hướng dẫn

**Định mức từng Giảng viên.** Áp dụng tối đa 10 đồ án mỗi Giảng viên trong từng lớp. Chỉ tính phân công còn hiệu lực của hồ sơ Đang thực hiện, Đã nộp cuối kỳ, Đang chấm điểm hoặc Đã chốt điểm. Giảng viên được chọn phải thuộc lớp, có thể nhận phân công và còn định mức. Mỗi đồ án có tối đa một phân công hướng dẫn còn hiệu lực.

**Năng lực trước khi mở đăng ký.** Với `N` Sinh viên thuộc diện làm đồ án và cấu hình sĩ số khả thi, số nhóm tối thiểu là `G_min = ceil(N / sĩ số tối đa)` và tối đa là `G_max = floor(N / sĩ số tối thiểu)`. Gọi `C` là tổng định mức còn khả dụng của các Giảng viên có thể hướng dẫn trong lớp. Kiểm tra khi đưa lớp vào hoạt động và khi mở đăng ký.

| Năng lực của lớp | Xử lý |
| --- | --- |
| `C < G_min` | Chặn đưa lớp vào hoạt động hoặc mở đăng ký vì chắc chắn thiếu |
| `G_min ≤ C < G_max` | Cho phép nếu đủ các điều kiện còn lại và cảnh báo nguy cơ thiếu |
| `C ≥ G_max` | Đủ năng lực với mọi cách chia nhóm hợp lệ tại thời điểm kiểm tra |

Với 60 Sinh viên, cấu hình 2–3, mức tối thiểu là 20 nhóm và mức tối đa là 30 nhóm. Nếu mỗi người còn đủ 10 suất, một Giảng viên là thiếu chắc chắn, hai Giảng viên có nguy cơ thiếu và ba Giảng viên đủ ở mọi cách chia hợp lệ.

**Năng lực khi lớp đã hoạt động.** Tính số nhóm đã khóa còn cần phân công. Nếu tập Sinh viên còn lại chia được theo mục 3.5, cộng khoảng số nhóm có thể hình thành để đối chiếu với định mức còn lại. Nếu tập đó chưa chia được, báo riêng vấn đề sĩ số và tiếp tục thống kê nhu cầu của các nhóm đã hình thành. Nhóm đã có phân công còn hiệu lực chiếm định mức tương ứng và không được tính lần nữa như nhu cầu phân công mới. Hồ sơ đã kết thúc được loại khỏi nhu cầu. Khi thiếu nguồn lực hoặc Giảng viên không thể tiếp tục, Giảng viên phụ trách lớp báo tình trạng, Phòng Giáo vụ điều phối bổ sung Giảng viên, Giảng viên phụ trách phân công khi đã đủ điều kiện. Hồ sơ đang chờ giữ nguyên trạng thái và được theo dõi. Khi phân công muộn do điều phối nguồn lực, Giảng viên phụ trách phải xác minh cơ hội thực hiện và nộp bài theo mục 3.10. Thiếu người hướng dẫn không phải căn cứ để xác nhận nhóm Không hoàn thành.

| Trạng thái hồ sơ | Phân công lần đầu | Thay Giảng viên hướng dẫn | Tính định mức với phân công còn hiệu lực |
| --- | --- | --- | --- |
| Nháp, Đã gửi đăng ký, Yêu cầu sửa, Từ chối | — | — | — |
| Đã duyệt | Có | — | — |
| Đang thực hiện, Đã nộp cuối kỳ | — | Thông thường | Có |
| Đang chấm điểm | — | Chỉ trường hợp đặc biệt | Có |
| Đã chốt điểm | — | Phải được trả lại trước khi xét thay đặc biệt | Có |
| Hoàn thành, Không hoàn thành | — | — | — |

- **Phân công lần đầu.** Giảng viên phụ trách lớp chọn Giảng viên đủ điều kiện cho hồ sơ Đã duyệt chưa có phân công còn hiệu lực. Hồ sơ chuyển sang Đang thực hiện khi phân công thành công.
- **Thay thông thường.** Giảng viên phụ trách lớp thực hiện trước khi bắt đầu chấm theo bảng trên. Ghi lý do, kết thúc phân công cũ, tạo phân công mới và lưu lịch sử cùng thao tác. Giữ nguyên hồ sơ, bài nộp và phản hồi. Người cũ mất quyền phát sinh từ phân công đã kết thúc.
- **Thay đặc biệt.** Khi GVHD hiện tại không thể tiếp tục chấm, kể cả do tài khoản bị khóa, Giảng viên phụ trách lớp thực hiện thay ở trạng thái Đang chấm điểm với lý do và điều kiện chung. Giữ trạng thái, phiên bản cuối kỳ đã khóa, bảng điểm Nháp, điểm đã nhập và người nhập, danh sách thành viên và bộ tiêu chí. GVHD mới phải rà soát và xác nhận hoặc điều chỉnh đầy đủ điểm trước khi chốt. Nếu đã chốt điểm, Phòng Giáo vụ phải trả lại trước khi xét thay đặc biệt. Nếu chưa có người thay đủ điều kiện, giữ nguyên hồ sơ, bảng điểm và khóa hiện có để tiếp tục điều phối nguồn lực.
- **Thao tác đồng thời.** Kiểm tra lại phân công, định mức và trạng thái trong cùng thao tác. Nếu thay thông thường hoàn tất trước, GVHD cũ mất quyền bắt đầu chấm. Nếu đã bắt đầu chấm, yêu cầu thay thông thường bị từ chối. Sau khi thay đặc biệt, yêu cầu cập nhật hoặc chốt gắn với phân công cũ không được ghi nhận. Quyền kiêm nhiệm còn hiệu lực được kiểm tra riêng.

<a id="muc-3-10"></a>

### 3.10. Mốc nộp, gia hạn và quản lý phiên bản

**Lịch nộp.** Giảng viên phụ trách lớp cấu hình ít nhất một mốc tiến độ và đúng một mốc cuối kỳ. Mỗi mốc có thời điểm mở nộp, hạn nộp và thời điểm đóng nhận bài, theo thứ tự `mở ≤ hạn ≤ đóng`. Hạn tiến độ theo lịch chung phải sau hạn hoàn tất xét duyệt. Hạn tiến độ không muộn hơn hạn cuối kỳ và thời điểm đóng tiến độ không muộn hơn thời điểm đóng cuối kỳ. Dùng cùng thứ tự khi kiểm tra lịch có hiệu lực của nhóm. Các khoảng mở nộp có thể giao nhau. Tất cả mốc tuân theo kế hoạch thời gian của lớp. Dùng thời gian máy chủ và hiển thị theo múi giờ Việt Nam.

| Thời điểm máy chủ ghi nhận với các điều kiện khác hợp lệ | Kết quả |
| --- | --- |
| Trước mở nộp | Từ chối |
| Từ mở nộp đến hết hạn | Nhận và ghi đúng hạn |
| Sau hạn đến hết thời điểm đóng | Nhận và ghi nộp trễ |
| Sau thời điểm đóng | Từ chối |

Nếu không nhận bài trễ, thời điểm đóng bằng hạn nộp. Khi mốc đã có bài nộp, giữ loại mốc và thời điểm mở đã áp dụng, bảo toàn mốc và lịch sử dữ liệu. Thay đổi hạn sau thời điểm đó thực hiện theo nghiệp vụ kéo dài thời gian.

| Hình thức | Thay đổi |
| --- | --- |
| Gia hạn nộp đúng hạn | Kéo dài hạn nộp. Kéo dài thời điểm đóng nếu cần để giữ đúng thứ tự. |
| Mở rộng thời gian nhận bài trễ | Giữ hạn nộp và kéo dài thời điểm đóng. |

**Gia hạn nộp báo cáo.** Giảng viên phụ trách lớp được gia hạn nộp đúng hạn hoặc mở rộng thời gian nhận bài trễ cho cả lớp hoặc riêng từng nhóm theo mục 3.3. Phòng Giáo vụ xử lý khi cần điều chỉnh kế hoạch vượt phạm vi cho phép. Ghi mốc, phạm vi, lý do, tài khoản, thời điểm và các giá trị trước và sau. Thời gian chỉ được kéo dài, nằm trong kế hoạch lớp hoặc sau khi kế hoạch đã được điều chỉnh hợp lệ. Kiểm tra lịch chung và lịch có hiệu lực của các nhóm chịu tác động. Khi đồng thời có gia hạn chung và gia hạn riêng, đối chiếu từng hạn nộp và thời điểm đóng, duy trì quyền đã cấp theo mốc muộn hơn và kiểm tra lại thứ tự các mốc. Ví dụ nhóm đã được đóng muộn hơn lịch chung thì giữ thời điểm đóng của nhóm, kể cả khi lớp được gia hạn thêm. Với hồ sơ đã bắt đầu chấm hoặc đã kết thúc, điều chỉnh lịch chung không mở lại quyền nộp, không thay lịch đã dùng làm căn cứ chấm và không đổi phiên bản đã khóa. Giữ thời điểm và phân loại đúng hạn hoặc trễ của các phiên bản đã tiếp nhận. Áp dụng lịch mới cho lần nộp tiếp theo của nhóm đủ điều kiện. GVHD được xem lịch sử gia hạn trong phạm vi đồ án.

**Phân công muộn do tổ chức.** Giảng viên phụ trách lớp đối chiếu thời điểm nhóm thực sự có quyền nộp, thời gian thực hiện còn lại, hạn đúng hạn và thời điểm đóng của từng mốc tiến độ, cuối kỳ chịu ảnh hưởng. Ghi nhận căn cứ đánh giá. Giữ lịch nếu vẫn đủ thời gian thực hiện và nộp đúng hạn. Nếu chưa xác minh hoặc lịch không đủ, theo dõi riêng ngoại lệ thời gian của hồ sơ, kể cả khi đã giải quyết thiếu GVHD. Không áp một số ngày gia hạn cố định.

Nếu việc chậm phân công làm mất cơ hội nộp đúng hạn, phải kéo dài hạn đúng hạn và điều chỉnh thời điểm đóng tương ứng để nhóm có thời gian thực hiện và nộp bài. Chỉ kéo dài nhận trễ không đáp ứng điều kiện này. Phân công lần đầu sau đóng cuối kỳ bắt buộc bố trí lại lịch hợp lệ. Ưu tiên lịch riêng, giữ lịch các nhóm khác khi xử lý riêng. Nếu vượt kế hoạch, Phòng Giáo vụ điều chỉnh kế hoạch trước. Chỉ giải quyết ngoại lệ thời gian khi có căn cứ lịch hiện hành vẫn phù hợp hoặc lịch mới đã có hiệu lực và bảo đảm cơ hội nộp. Áp dụng các giới hạn về phiên bản, khóa chấm và hồ sơ kết thúc ở trên.

**Quyền nộp.** Mọi thành viên chính thức của nhóm, bao gồm Trưởng nhóm, có quyền nộp theo bảng dưới đây. Các ô được phép còn phụ thuộc vào mốc có hiệu lực, tệp và phiên bản. Lần nộp cuối kỳ hợp lệ đầu tiên chuyển hồ sơ từ Đang thực hiện sang Đã nộp cuối kỳ. Thiếu bài tiến độ không chặn nộp cuối kỳ. GVHD xem lịch sử để đánh giá Tiến độ. Bài nộp trễ được ghi nhận và không tự động bị trừ điểm.

| Trạng thái hồ sơ | Nộp tiến độ | Nộp cuối kỳ |
| --- | --- | --- |
| Đang thực hiện | Có | Có |
| Đã nộp cuối kỳ | Có | Có |
| Các trạng thái còn lại | — | — |

**Phiên bản.** Mỗi lần nộp hợp lệ tạo một phiên bản, lưu người nộp, thời điểm và phân loại đúng hạn hoặc trễ. Giữ các phiên bản trước cùng phản hồi. Kiểm tra tệp theo mục 3.2. Thao tác dựa trên phiên bản hiện hành đã lỗi thời bị báo xung đột. Gửi lại cùng yêu cầu do lỗi kết nối không tạo phiên bản mới. Chỉ ghi nhận thành công khi lưu được cả tệp và kết quả nghiệp vụ theo mục 3.18. GVHD có thể xem và phản hồi bài trong thời gian nhận bài. Hệ thống chỉ bắt đầu chấm sau khi qua thời điểm đóng cuối kỳ có hiệu lực của nhóm và chọn phiên bản cuối kỳ hợp lệ mới nhất để khóa theo mục 3.12.

<a id="muc-3-11"></a>

### 3.11. Tiêu chí đánh giá và công thức tính điểm

- **Trọng số.** Bộ ba tiêu chí và trọng số áp dụng chung cho lớp. Giảng viên phụ trách lớp cấu hình theo đề cương môn học trong các giới hạn tại mục 3.2. Hệ thống công khai cấu hình cho Sinh viên trước khi đăng ký và khóa trọng số khi mở đăng ký.
- **Điểm cá nhân.** Mỗi Sinh viên có điểm riêng theo từng tiêu chí. Điểm tổng kết đánh giá đồ án của một Sinh viên bằng tổng tích của điểm từng tiêu chí nhân với trọng số tương ứng tính theo phần trăm, chia 100, làm tròn nửa lên hai chữ số thập phân sau khi tính tổng. Với trọng số mặc định và điểm Tiến độ 8, Sản phẩm 9, Báo cáo 7, kết quả là **8,20**.
- **Điều kiện đủ điểm.** Số điểm thành phần bắt buộc bằng số thành viên đã khóa nhân số tiêu chí. Nhóm hai người cần sáu điểm, nhóm ba người cần chín điểm. Hệ thống kiểm tra đúng một điểm hợp lệ cho từng cặp Sinh viên trong danh sách đã khóa và tiêu chí của lớp. Đủ số lượng bản ghi riêng lẻ chưa đủ để chốt nếu còn thiếu một cặp hoặc có điểm không hợp lệ.
- **Phạm vi.** Kết quả là điểm đánh giá đồ án. Quy đổi điểm chữ, GPA, điểm học phần chính thức và kết luận Đạt hoặc Trượt thuộc phạm vi bên ngoài theo mục 2 và mục 3.17.

<a id="muc-3-12"></a>

### 3.12. Chấm, chốt, trả lại và công bố bảng điểm

**Đơn vị quản lý.** Mỗi hồ sơ đồ án có tối đa một bảng điểm. Chốt, trả lại và công bố áp dụng trên toàn bộ bảng điểm đồ án. Mỗi đồ án đủ điều kiện có thể công bố độc lập với các đồ án khác trong lớp. Có thể chốt lại sau mỗi lần trả lại, còn công bố thành công chỉ xảy ra một lần.

| Thao tác | Chủ thể | Hồ sơ đồ án | Bảng điểm |
| --- | --- | --- | --- |
| Bắt đầu chấm lần đầu | Giảng viên hướng dẫn | Đã nộp cuối kỳ → Đang chấm điểm | Chưa có → Nháp |
| Lưu điểm nháp | Giảng viên hướng dẫn | Giữ Đang chấm điểm | Giữ Nháp |
| Chốt hoặc chốt lại | Giảng viên hướng dẫn | Đang chấm điểm → Đã chốt điểm | Nháp → Đã chốt |
| Trả lại trước công bố | Phòng Giáo vụ | Đã chốt điểm → Đang chấm điểm | Đã chốt → Nháp |
| Công bố | Phòng Giáo vụ | Đã chốt điểm → Hoàn thành | Đã chốt → Đã công bố |

1. **Bắt đầu chấm.** Giảng viên hướng dẫn còn phân công hiệu lực được bắt đầu chấm nếu hồ sơ Đã nộp cuối kỳ, đã qua thời điểm đóng nhận bài cuối kỳ có hiệu lực của nhóm, có phiên bản cuối kỳ hợp lệ và bộ tiêu chí của lớp đã được cấu hình hợp lệ, khóa theo mục 3.2. Cùng một giao dịch chọn và khóa phiên bản mới nhất đủ điều kiện, tạo bảng điểm Nháp, chuyển trạng thái hồ sơ và khóa nộp. Khi Giảng viên hướng dẫn có quyền mở lại hồ sơ Đang chấm điểm, hệ thống trả cùng bảng điểm Nháp và phiên bản bài đã khóa, kể cả sau khi trả lại hoặc thay người hướng dẫn. Không tạo thêm bảng điểm.
2. **Nhập, chốt và chốt lại.** Giảng viên hướng dẫn có thể lưu nháp khi chưa đủ điểm. Chỉ chốt khi đủ điểm theo mục 3.11 và đã hoàn tất rà soát điểm nếu tiếp nhận giữa giai đoạn chấm. Hệ thống tính điểm tổng kết, đồng thời cập nhật hai trạng thái và lưu thông tin lần chốt gồm dữ liệu điểm, tài khoản và thời điểm. Khi bảng điểm đã chốt, Giảng viên hướng dẫn không được sửa điểm hoặc tự hủy chốt.
3. **Kiểm tra trước công bố.** Phòng Giáo vụ kiểm tra lớp học phần, hồ sơ đồ án, danh sách Sinh viên, độ đầy đủ và phạm vi điểm, trọng số, công thức, phiên bản bài dùng làm căn cứ chấm và dấu hiệu bất thường cần xác minh. Giảng viên hướng dẫn chịu trách nhiệm đánh giá chuyên môn. Phòng Giáo vụ không được nhập hoặc sửa điểm hay thay thế đánh giá chuyên môn.
4. **Trả lại.** Phòng Giáo vụ trả lại bảng điểm đang Đã chốt trước công bố khi cần điều chỉnh. Lý do cụ thể là bắt buộc và dài tối đa 2.000 ký tự. Trong cùng giao dịch, hệ thống lưu lần chốt liên quan, tài khoản, thời điểm, lý do, trạng thái trước và sau, rồi đưa hồ sơ về Đang chấm điểm và bảng điểm về Nháp. Giữ điểm đã nhập để người hướng dẫn có quyền điều chỉnh, đồng thời bảo toàn dữ liệu từng lần chốt và thông tin để đối chiếu điểm trước và sau điều chỉnh. Phiên bản bài được chấm, lịch sử bài nộp và phản hồi, danh sách thành viên, Trưởng nhóm và bộ tiêu chí vẫn được giữ nguyên. Trả lại không tự thay Giảng viên hướng dẫn, không mở quyền nộp bài và không mở quyền xem điểm của Sinh viên. Thay người hướng dẫn nếu cần áp dụng riêng theo mục 3.9. Giảng viên hướng dẫn phát hiện sai sót sau khi chốt có thể đề nghị Phòng Giáo vụ kiểm tra qua trao đổi ngoài hệ thống.
5. **Công bố.** Phòng Giáo vụ công bố bảng điểm đã chốt hợp lệ. Trong cùng giao dịch, hệ thống cập nhật hai trạng thái, lưu tài khoản, thời điểm và lần chốt được công bố, ghi lịch sử, mở quyền tra cứu kết quả cá nhân và kết thúc phân công hướng dẫn theo mục 3.14. Yêu cầu công bố riêng từng Sinh viên bị từ chối. Yêu cầu công bố hoặc trả lại phải khớp lần chốt đang có hiệu lực theo mục 3.18.
6. **Tra cứu.** Quyền xem áp dụng theo mục 3.3 và mục 3.14. Sinh viên chỉ xem kết quả của mình sau khi công bố. Bảng điểm đã công bố được lưu bất biến trong phiên bản đầu. Các phản ánh sau công bố thực hiện theo mục 3.17.

<a id="muc-3-15"></a>

### 3.15. Sinh viên chưa tham gia và kết thúc lớp

**Đối chiếu Sinh viên.** Tính theo danh sách thuộc diện thực hiện đồ án trong lớp. Sinh viên có hồ sơ nhóm đang xử lý được theo dõi qua hồ sơ đó. Kết quả đối chiếu của thành viên có hồ sơ đã kết thúc lấy từ hồ sơ Hoàn thành hoặc Không hoàn thành. Phân biệt với Sinh viên chưa từng tham gia hoặc đã rời nhóm nháp, hiện không có nhóm và chưa được đối chiếu qua hồ sơ nào. Hồ sơ Nháp của nhóm đã giải tán là lịch sử và không được dùng để kết luận Sinh viên đã tham gia.

**Xác nhận chưa tham gia.** Giảng viên phụ trách lớp xác nhận khi lớp đã thực sự mở đăng ký, đã kết thúc thời gian đăng ký có hiệu lực, Sinh viên thuộc diện thực hiện đồ án, hiện chưa có nhóm hoặc hồ sơ đang xử lý và không còn ngoại lệ đăng ký hợp lệ cần giải quyết cho trường hợp đó. Sinh viên đã được đối chiếu qua hồ sơ kết thúc không được ghi thêm theo diện chưa tham gia. Lưu lý do, tài khoản và thời điểm. Ghi nhận trên Sinh viên trong lớp, không tạo nhóm hoặc hồ sơ đồ án thay thế và không gán điểm 0.

**Kết thúc lớp.** Phòng Giáo vụ kiểm tra tất cả điều kiện trước khi xác nhận chuyển lớp sang Đã kết thúc.

1. Lớp đã thực sự mở đăng ký và ngoại lệ chưa mở đã được giải quyết nếu có. Thời gian đăng ký có hiệu lực đã hết. Các ngoại lệ về xét duyệt muộn, mất đề tài hoặc gia hạn còn hiệu lực phải được giải quyết theo mục 3.7 và mục 3.8. Không còn hồ sơ chờ xét duyệt, yêu cầu sửa hoặc từ chối chưa xử lý cuối cùng.
2. Không còn hồ sơ đã duyệt chờ phân công, đang thực hiện, đã nộp cuối kỳ chờ chấm, đang chấm hoặc đã chốt chờ công bố. Mọi hồ sơ thuộc quy trình quản lý của lớp đã ở Hoàn thành hoặc Không hoàn thành, bao gồm nhóm nháp hết hạn cần được xác nhận. Hồ sơ Nháp của nhóm đã giải tán được giữ trong lịch sử và không chặn kết thúc lớp.
3. Tất cả Sinh viên thuộc diện thực hiện đã được đối chiếu. Mỗi Sinh viên được đối chiếu qua hồ sơ đã kết thúc hoặc xác nhận chưa tham gia theo điều kiện ở trên. Không còn trường hợp chưa xử lý hoặc đối chiếu trùng.
4. Không còn phân công hướng dẫn đang hiệu lực trên các hồ sơ đã kết thúc.

Ghi tài khoản người xác nhận và thời điểm. Lớp Đã kết thúc chuyển sang tra cứu theo phạm vi quyền. Giữ hồ sơ, bài nộp, kết quả công bố, các thông tin về Sinh viên và lịch sử. Thao tác ghi làm thay đổi nghiệp vụ của lớp được từ chối sau khi lớp kết thúc theo mục 3.18.

<a id="muc-3-16"></a>

### 3.16. Theo dõi tình hình lớp và cảnh báo nghiệp vụ

Giảng viên phụ trách lớp theo dõi lớp của mình. Phòng Giáo vụ theo dõi tập trung toàn hệ thống. Thống kê dùng cùng phạm vi lớp và quy tắc nghiệp vụ đã xác định, gồm các nhóm thông tin sau.

| Nhóm thông tin | Nội dung |
| --- | --- |
| Sinh viên | Tổng số thuộc diện thực hiện, số đã có nhóm, số chưa có nhóm và số đã xác nhận chưa tham gia |
| Nhóm và hồ sơ | Nhóm nháp, hồ sơ đã đăng ký và hồ sơ đã duyệt |
| Đề tài | Tổng số, số đã được duyệt cho nhóm và số còn khả dụng |
| Hướng dẫn | Số Giảng viên hướng dẫn, định mức đã dùng và còn lại theo mục 3.9 |
| Phân công | Đồ án đã duyệt đang chờ phân công |
| Tiến độ | Tình hình thực hiện và nộp báo cáo cuối kỳ |
| Cảnh báo | Sĩ số không khả thi khi thiết lập lớp, nguy cơ lẻ nhóm khi tiếp nhận đăng ký, thiếu hoặc có nguy cơ thiếu định mức, thiếu đề tài có sẵn, quá hạn xét duyệt, thời lượng gửi lại không đủ, ngoại lệ cần giải quyết hoặc hồ sơ chưa đủ điều kiện kết thúc lớp, lớp chưa mở được đăng ký hoặc lịch nộp cần xác minh do phân công muộn. |

Cảnh báo nguy cơ lẻ nhóm cho biết số Sinh viên còn cần bố trí theo dữ liệu đã ghi nhận. Giảng viên phụ trách lớp dùng danh sách Sinh viên chưa có nhóm để hỗ trợ sắp xếp trong thời gian đăng ký. Phòng Giáo vụ theo dõi trong phạm vi quản lý lớp. Cảnh báo không hủy hoặc chặn lần gửi đầu đã đáp ứng các điều kiện bắt buộc. Cảnh báo thiếu đề tài có sẵn cũng không chặn đăng ký vì nhóm có thể tự đề xuất. Việc xác nhận Sinh viên chưa tham gia áp dụng theo mục 3.15.
