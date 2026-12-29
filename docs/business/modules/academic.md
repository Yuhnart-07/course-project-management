# M3 · Quản trị hệ thống, quản lý lớp học phần và báo cáo

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §12.2 · Trần Thảo Nhi · 29 Use Case

Nhi quản lý tài khoản, phiên, danh mục, cấu hình, kế hoạch và vòng đời lớp. Nhi xây dựng các trang tra cứu, thống kê và xuất CSV theo đúng phạm vi quyền. Sinh viên chỉ xem được điểm cá nhân sau công bố. Nhi cung cấp thông tin tài khoản, lớp, Giảng viên, lịch đăng ký, trọng số đã khóa và cơ chế ghi nhật ký. Xem mục 3.2–3.5, 3.11, 3.14–3.16 và 16.1–16.2, 16.11–16.12.

Đối chiếu [điều kiện chung và quan hệ giữa các UC](../08-TRACEABILITY_MATRIX.md), [quyền](../01-ACTORS_AND_PERMISSIONS.md), [quy tắc và giới hạn](../02-BUSINESS_RULES.md), [biểu mẫu](../03-FUNCTIONAL_REQUIREMENTS.md), [luồng](../06-BUSINESS_FLOWS.md), [ngoại lệ](../07-BUSINESS_EXCEPTIONS.md) và [giao dịch](../../contracts/CROSS_MODULE_TRANSACTIONS.md). Tra nhóm AT theo [ma trận nghiệm thu](../../testing/ACCEPTANCE_MATRIX.md) vì một nhóm có thể do nhiều người kiểm tra.

<a id="uc1"></a>

## UC1 Người dùng · Bảng 3

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-001 Đăng nhập | Xác thực | FR01, BM01, UI01 | Nhập tài khoản đang hoạt động → kiểm tra thông tin → mở phiên hoặc yêu cầu đổi mật khẩu tạm. Sai thông tin hoặc tài khoản khóa thì từ chối. | 3.2–3.3. AT01. |
| UC-002 Đổi mật khẩu | Xác thực | FR01, BM01, UI01 | Người dùng xác thực mật khẩu hiện tại và nhập mật khẩu mới → kiểm tra độ dài, xác nhận và lưu BCrypt. Với mật khẩu tạm, hoàn tất bước này trước tác nghiệp. | 3.2. AT17. |
| UC-003 Xem thông tin cá nhân | Xác thực | FR01, BM01, UI01 | Mở hồ sơ trong phiên hợp lệ → trả thông tin của chính tài khoản; từ chối phiên hết hạn. | 3.2–3.3. AT17. |
| UC-004 Đăng xuất | Xác thực | FR01, BM01, UI01 | Chọn đăng xuất → kết thúc phiên, đưa về đăng nhập. Yêu cầu sau đó cần phiên hợp lệ. | 3.2–3.3. AT17. |

<a id="uc2"></a>

## UC2 Phòng Giáo vụ · Bảng 4

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-005 Quản lý tài khoản | Tài khoản | FR02, BM02.1, UI03 | Chọn tạo, cập nhật hoặc khóa → kiểm tra định danh, loại tài khoản → ghi thay đổi. Khóa dừng truy cập và bảo toàn lịch sử. | 3.2–3.3, BR20. AT17. |
| UC-006 Cấp lại mật khẩu tạm | Tài khoản | FR02, BM02.1, UI03 | Chọn tài khoản → cấp mật khẩu tạm và yêu cầu đổi vào lần đăng nhập tương ứng. Lưu người thao tác và thời điểm. | 3.2–3.3. AT17. |
| UC-007 Quản lý học kỳ | Danh mục học kỳ và môn | FR02, BM02.2, UI03 | Tạo/cập nhật mã, tên và khoảng học kỳ → kiểm tra ngày và mã → lưu. Giữ học kỳ đã được tham chiếu. | 3.4, BR20. AT18. |
| UC-008 Quản lý môn học | Danh mục học kỳ và môn | FR02, BM02.3, UI03 | Tạo/cập nhật danh mục môn → kiểm tra mã, dữ liệu và tham chiếu → lưu. | 3.4, BR20. AT18. |
| UC-009 Quản lý lớp | Lớp học phần | FR02, BM02.4, UI03 | Chọn môn và học kỳ hợp lệ → tạo lớp Chuẩn bị hoặc điều chỉnh thông tin được phép. Từ chối ghi nghiệp vụ lớp đã kết thúc. | BR21, BR25. AT18. |
| UC-011 Phân bổ Giảng viên và chỉ định phụ trách | Phân bổ lớp | FR02, BM02.6, UI03 | Chọn Giảng viên thuộc lớp → chỉ định/thay người phụ trách trong một giao dịch → lưu lịch sử và giữ các phân công hướng dẫn hiện có. | BR22. AT18. |
| UC-057 Điều phối nguồn lực hướng dẫn | Hướng dẫn | FR07, BM07, UI06 | Mở cảnh báo năng lực → xem định mức, phân công và nhu cầu → bổ sung người vào lớp theo thẩm quyền. Hồ sơ chờ giữ trạng thái đến khi được phân công. | BR10, 3.16. AT06, AT18. |
| UC-059 Điều chỉnh kế hoạch lớp theo ngoại lệ | Kế hoạch | FR14, BM06.4, BM08, UI11 | Chọn ngoại lệ và mốc bị ảnh hưởng → đối chiếu quyền đã cấp, kế hoạch, lịch liên quan → ghi trước/sau, lý do và lớp hoặc hồ sơ chịu tác động. Với lớp chưa từng mở, kiểm tra mục 3.7 và giữ ngoại lệ chưa mở đến khi mở thành công. | BR08, BR11, BR20. AT07, AT18, AT20. |
| UC-060 Đối chiếu và kết thúc lớp | Kết thúc lớp | FR15, BM13.3, UI11 | Kiểm tra hồ sơ, ngoại lệ, Sinh viên và phân công theo mục 3.15 → xác nhận chuyển Đã kết thúc khi đủ. Thiếu điều kiện thì trả danh sách tồn. Phải có mốc mở thực tế. | BR25. AT22. |
| UC-068 Theo dõi tập trung lớp và lịch sử kết quả | Theo dõi | FR12, BM12, UI02, UI10 | Phòng Giáo vụ chọn lớp/hồ sơ → xem cảnh báo, tình trạng chấm, kết quả công bố và lịch sử trả lại/công bố trong phạm vi quản lý. | 3.3, 3.16, BR17. AT12, AT21. |

<a id="uc3"></a>

## UC3 Giảng viên phụ trách lớp · Bảng 5

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-019 Tra cứu đề tài lớp phụ trách | Đề tài | FR04, BM04, UI05 | Chọn lớp và điều kiện lọc → xem đề tài, chủ sở hữu đề xuất và tính khả dụng trong phạm vi phụ trách. | BR06–BR07. AT05, AT13. |
| UC-037 Cấu hình bộ tiêu chí | Tiêu chí | FR11, BM11.1, UI08 | Nhập ba trọng số → kiểm tra dương, tổng 100% và trạng thái khóa → lưu cho lớp và hiển thị trước đăng ký. | BR15. AT10, AT18. |
| UC-043 Theo dõi và thống kê lớp | Theo dõi | FR12, BM12, UI02 | Chọn lớp phụ trách, lọc theo nhu cầu → trả số liệu mục 3.16, gồm cảnh báo đăng ký, năng lực và tiến độ. | 3.16, BR02, BR10. AT20, AT21. |
| UC-044 Xuất CSV kết quả lớp | Kết quả | FR12, BM12, UI10 | Chọn kết quả đã công bố thuộc lớp phụ trách → xuất CSV theo bộ lọc và xử lý ô có thể bị diễn giải thành công thức. | BR17, 3.3. AT15. |
| UC-053 Tra cứu kết quả lớp phụ trách | Kết quả | FR12, BM12, UI10 | Chọn lớp đang được phụ trách → xem các kết quả đã công bố và trạng thái chấm theo quyền. | BR17, 3.3. AT12–AT13. |
| UC-061 Cấu hình sĩ số và lịch đăng ký | Kích hoạt lớp | FR13, BM03.4, BM06.1, UI03 | Nhập sĩ số, bốn mốc và thời lượng → kiểm tra thứ tự, kế hoạch và khóa → lưu phần cấu hình được phép. Không dùng cấu hình thường để thay UC-059 khi đã quá hạn mà chưa mở. | BR02, BR08, BR15, BR21. AT18. |
| UC-062 Đưa lớp vào hoạt động | Kích hoạt lớp | FR13, BM03.4, BM06.1, UI03 | Giảng viên phụ trách xác nhận → kiểm tra đủ điều kiện → chuyển Đang hoạt động. Hệ thống kiểm tra lại theo lịch và khóa cấu hình khi mở thành công. Ghi ngoại lệ khi bị chặn và chỉ giải quyết khi mở thành công. | BR02, BR10, BR15, BR21. AT18. |

<a id="uc4"></a>

## UC4 Giảng viên hướng dẫn · Bảng 6

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-045 Lọc và thống kê tiến độ đồ án hướng dẫn | Theo dõi | FR12, BM12, UI02 | Lọc theo phạm vi phân công → trả tiến độ và trạng thái được phép theo mục 3.3 và 3.14. | BR24, 3.16. AT13, AT21. |
| UC-046 Xuất CSV kết quả đồ án hướng dẫn | Kết quả | FR12, BM12, UI10 | Chọn hồ sơ Hoàn thành đúng phạm vi hiện hành hoặc thuộc quyền lịch sử → xuất kết quả công bố. | BR17, BR24. AT15, AT21. |
| UC-054 Tra cứu kết quả đồ án đã công bố | Kết quả | FR12, BM12, UI10 | Mở đồ án Hoàn thành trong phạm vi tra cứu → trả kết quả công bố và lịch sử theo quyền. | BR17, BR24. AT12–AT13, AT21. |

<a id="uc5"></a>

## UC5 Sinh viên · Bảng 7

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-020 Tra cứu đề tài của lớp | Đề tài | FR04, BM04, UI05 | Chọn lớp đang tham gia → xem danh mục được phép, tính khả dụng và đề tài riêng của nhóm mình. | BR06–BR07. AT05, AT13. |
| UC-021 Xem hồ sơ đăng ký và lịch sử | Hồ sơ đăng ký | FR05, BM05, UI05 | Chọn hồ sơ của nhóm → xem bản sao đã gửi, phản hồi, thời điểm thông báo và hạn đang áp dụng theo quyền. | BR05, BR08. AT04, AT13. |
| UC-042 Xem kết quả cá nhân | Bảng điểm | FR11, BM11.5, UI10 | Sinh viên chọn hồ sơ → trả điểm của chính mình từ lần chốt đã công bố. Trước công bố hoặc xem điểm người khác thì từ chối. | BR17. AT11–AT13. |
| UC-047 Xem bảng điều khiển của nhóm | Theo dõi | FR12, BM12, UI02 | Mở lớp tham gia → xem nhóm, lịch, trạng thái và việc cần làm theo quyền. Điểm cá nhân áp dụng UC-042. | 3.3, 3.16. AT13, AT21. |
| UC-070 Xem bộ tiêu chí và trọng số đánh giá | Tra cứu tiêu chí đánh giá | FR11, BM11.1, UI08 | Sinh viên chọn lớp mình tham gia, kể cả khi chưa có nhóm hoặc chưa gửi đăng ký. Máy chủ kiểm tra phạm vi lớp và trả ba tiêu chí Tiến độ, Sản phẩm, Báo cáo cùng trọng số đã cấu hình. Khi lớp đã khóa trọng số, hiển thị cấu hình đã khóa. Từ chối tra cứu lớp ngoài phạm vi và yêu cầu sửa của Sinh viên. | BR15. AT13, AT18. |
