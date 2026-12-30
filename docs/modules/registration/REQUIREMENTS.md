# M2 · Đặc tả triển khai Registration 1.0

Nguyễn Đức Vinh · Phân công 5.0 · Kiến trúc 1.1 · 30/12/2026

[Phân công](../../../REQUIREMENTS.md) · [Luồng chi tiết](../../business/06-BUSINESS_FLOWS.md) · [Giao dịch](../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [Kế hoạch](plans/01-registration.md)

## Phạm vi và tiêu chí chấp nhận

Một lớp là phạm vi kiểm tra quyền. Các đường dẫn dự kiến dưới `/registration/classes/{classId}/` là trang MVC. Các lệnh ghi dùng POST với CSRF, đọc dùng GET. Bảng dưới cụ thể hóa [20 ca sử dụng](../../business/modules/registration.md) và [nghiệm thu](../../testing/registration.md). Đường dẫn là thiết kế nội bộ, không mở thêm hợp đồng liên module.

| Ca sử dụng | Tác nhân | Đường dẫn dự kiến | Giao diện và biểu mẫu | Điều kiện và kết quả quan sát được | Kiểm tra |
|---|---|---|---|---|---|
| UC-010 Phân bổ Sinh viên | Phòng Giáo vụ | enrollment/update | FR02, FR03, BM02.5, BM03.3, UI03, UI04 | Chọn danh sách dự kiến → kiểm tra tư cách, nhóm đã khóa và khả thi → lưu. Nếu quyết định học vụ bắt buộc gây bất khả thi, chuyển xử lý ngoại lệ theo mục 3.5. Khi đưa người ra khỏi lớp, áp dụng mục 3.5–3.6. Chặn nếu phải chuyển vai trò hoặc giải tán trước. Với ngoại lệ bắt buộc, kiểm tra căn cứ và người ở lại trước khi ghi đồng thời. | BR01–BR02, BR04, BR23. AT18, AT19. |
| UC-058 Thay Trưởng nhóm đã khóa trong trường hợp đặc biệt | Phòng Giáo vụ | group/replace-leader | FR03, BM03.3, UI04 | Phòng Giáo vụ chọn thành viên hiện có trước giai đoạn chấm, nhập lý do → lưu thay đại diện. Kiểm tra điều kiện nhóm và giữ danh sách. | BR04. AT19. |
| UC-018 Quản lý đề tài lớp | GV phụ trách | topic/save | FR04, BM04, UI05 | Chọn thêm/cập nhật/ngừng sử dụng → kiểm tra lớp, trạng thái và khóa đề tài → lưu hoặc từ chối nếu đã khóa. | BR06–BR08. AT05. |
| UC-024 Xem hàng chờ và lịch sử xét duyệt | GV phụ trách | review/queue | FR06, BM06.2, UI06 | Chọn lớp phụ trách → tải hồ sơ, lần gửi hiện hành, quyết định, hạn và cảnh báo. Hồ sơ quá hạn chưa xử lý vẫn nằm trong hàng chờ phù hợp. | BR05, BR08. AT04, AT20. |
| UC-025 Xét duyệt hồ sơ | GV phụ trách | review/decide | FR06, BM06.2, UI06 | Chọn hồ sơ và lần gửi hiện hành → duyệt, yêu cầu sửa hoặc từ chối theo điều kiện. Áp nhánh mất chỗ và ngoại lệ nếu thiếu thời gian. Xét Không hoàn thành đi qua UC-065. | BR05–BR08, BR18–BR19. AT04–AT05, AT20. |
| UC-026 Phân công GVHD lần đầu | GV phụ trách | assignment/assign | FR07, BM07, UI06 | Mở hồ sơ Đã duyệt → chọn Giảng viên → bao gồm UC-052 → tạo phân công và chuyển Đang thực hiện. Thiếu người đủ điều kiện thì giữ hồ sơ và cảnh báo. Nếu muộn do tổ chức, kiểm tra lịch theo mục 3.10 và ghi căn cứ hoặc ngoại lệ. | BR09–BR10. AT06, AT07. |
| UC-027 Thay GVHD | GV phụ trách | assignment/replace | FR07, BM07, UI06 | Chọn phân công hiện hành, người thay và lý do → áp điều kiện thay thông thường hoặc đặc biệt → đóng phân công cũ, tạo phân công mới. Đang chấm giữ bảng và khóa; đã chốt phải trả lại trước. | BR09–BR10, BR24. AT06. |
| UC-052 Kiểm tra tư cách và định mức GVHD | GV phụ trách | assignment/capacity | FR07, BM07, UI06 | Hệ thống kiểm tra Giảng viên thuộc lớp, khả năng nhận và định mức trong thao tác phân công/thay. Trả điều kiện hoặc lý do không đạt. | BR09–BR10. AT06. |
| UC-063 Gia hạn gửi lại riêng | GV phụ trách | review/extend | FR06, BM06.3, UI06 | Chọn hồ sơ, hạn và lý do → kiểm tra thời lượng, lịch xét duyệt và lịch nộp → ghi hạn riêng nếu trong kế hoạch. Chuyển UC-059 nếu cần điều chỉnh kế hoạch. | BR08, BR19–BR20. AT20. |
| UC-065 Xác nhận Không hoàn thành | GV phụ trách | closure/project | FR15, FR06, BM13.1, UI06, UI11 | Chọn hồ sơ và căn cứ → kiểm tra trạng thái nguồn, thời hạn, ngoại lệ và lý do, gồm sáu điều kiện nếu xét cuối đợt → kết thúc hồ sơ và phân công nếu có. Kiểm tra cơ hội nộp khi áp dụng căn cứ thiếu bài sau chậm phân công. | BR08, BR18, BR24. AT20, AT22. |
| UC-066 Xác nhận Sinh viên chưa tham gia | GV phụ trách | closure/student | FR15, BM13.2, UI11 | Chọn Sinh viên thuộc diện thực hiện, kiểm tra hết thời gian hiệu lực, đối chiếu nhóm/hồ sơ và ngoại lệ → lưu xác nhận có lý do ở cấp lớp. Phải có thời điểm mở thực tế. | BR25. AT22. |
| UC-012 Tạo nhóm nháp | Sinh viên | group/create | FR03, BM03.1, UI04 | Sinh viên thuộc lớp, chưa có nhóm đang hoạt động và còn thời gian lập nhóm → nhập tên → tạo nhóm, tư cách Trưởng nhóm và hồ sơ Nháp cùng lúc. | BR01, BR03, BR05. AT03, AT19. |
| UC-013 Phản hồi lời mời | Sinh viên | group/accept, group/decline | FR03, BM03.2, UI04 | Mở lời mời đang chờ → chấp nhận hoặc từ chối. Kiểm tra lại quyền, thời hạn, sĩ số, nhóm và tư cách. Chấp nhận hợp lệ thêm thành viên và cập nhật lời mời liên quan. | BR01, BR03, BR23. AT02. |
| UC-014 Rời nhóm nháp | Sinh viên | group/leave | FR03, BM03.1, UI04 | Thành viên thường xác nhận rời khi còn được phép → kết thúc tư cách hiện hành, giữ lịch sử. Trưởng nhóm phải áp dụng UC-016 hoặc UC-017 theo tình trạng nhóm. | BR04. AT19. |
| UC-015 Gửi hoặc hủy lời mời | Trưởng nhóm | group/invite, group/cancel | FR03, BM03.2, UI04 | Trưởng nhóm nháp chọn Sinh viên đủ điều kiện hoặc lời mời đang chờ → gửi hoặc hủy → lưu trạng thái, người và thời điểm. | BR03, BR23. AT02, AT19. |
| UC-016 Chuyển quyền Trưởng nhóm | Trưởng nhóm | group/transfer | FR03, BM03.3, UI04 | Chọn thành viên hiện có khi nhóm còn quyền đổi → cập nhật đại diện, giữ đúng một Trưởng nhóm. Khi đã khóa, dùng nhánh đặc biệt UC-058 nếu đủ điều kiện. Can thiệp học vụ trước khóa chỉ qua UC-010. | BR04. AT19. |
| UC-017 Giải tán nhóm nháp | Trưởng nhóm | group/dissolve | FR03, BM03.1, UI04 | Trưởng nhóm xác nhận khi còn thời gian lập nhóm → kết thúc nhóm, giải phóng tư cách hiện hành và làm hết hiệu lực lời mời. Giữ lịch sử hồ sơ Nháp đã ngừng tham gia. Phòng Giáo vụ chỉ giải tán theo ngoại lệ UC-010 khi không còn người ở lại. | BR04, BR23, BR25. AT19. |
| UC-022 Lưu nháp hồ sơ hoặc đề tài tự đề xuất | Trưởng nhóm | registration-request/draft | FR05, FR04, BM04, BM05, UI05 | Nhập nội dung được phép chỉnh cho lần gửi tiếp theo → kiểm tra quyền và phạm vi đề tài → lưu nháp. Giữ nguyên các bản sao đã gửi. | BR05, BR07–BR08. AT04. |
| UC-023 Gửi lần đầu hoặc gửi lại | Trưởng nhóm | registration-request/submit | FR05, BM05, UI05 | Chọn đề tài và xác nhận → áp điều kiện lần đầu hoặc hạn gửi lại → lưu bản sao, khóa nhóm ở lần đầu và chuyển Đã gửi đăng ký. Chặn sai sĩ số nhóm, cảnh báo lẻ nhóm còn lại sau lần đầu hợp lệ. | BR02, BR04–BR08, BR19. AT03–AT05, AT20. |
| UC-067 Loại thành viên nhóm nháp | Trưởng nhóm | group/remove | FR03, BM03.1, UI04 | Trưởng nhóm chọn thành viên khác → kiểm tra thời gian và trạng thái → kết thúc tư cách thành viên, giữ lịch sử. | BR01, BR04. AT19. |

## Bản đồ trang và dữ liệu đầu vào

| GET sau tiền tố lớp | Người truy cập | Form và dữ liệu kiểm tra lại khi ghi |
|---|---|---|
| enrollment | Phòng Giáo vụ | Danh sách ID bổ sung, ID loại, dấu phiên bản danh sách, người thay theo nhóm, căn cứ bắt buộc. Kiểm tra dữ liệu lớp trước và sau. |
| group | Sinh viên trong lớp | Tên nhóm, mã nhóm, người nhận hoặc mã lời mời. Máy chủ phân biệt người nhận, thành viên và Trưởng nhóm. |
| registration-request | Trưởng nhóm | Mã hồ sơ, phiên bản, đề tài hoặc đề xuất, mô tả, mục tiêu và phạm vi. Tra lại đề tài và lần gửi hiện hành. |
| topic | Giảng viên phụ trách | Mã đề tài, dấu cập nhật, tên, mô tả và thao tác. Đề tài đã duyệt không được sửa. |
| review/queue | Giảng viên phụ trách | Mã hồ sơ, phiên bản, lần gửi, quyết định, lý do, hạn riêng theo giờ Việt Nam. |
| assignment và assignment/capacity | Giảng viên phụ trách | Mã hồ sơ, phiên bản, GVHD, phân công cũ, lý do, xác nhận và phiên bản bảng khi đang chấm. |
| closure | Giảng viên phụ trách | Sinh viên hoặc hồ sơ, phiên bản, lần gửi và yêu cầu trước đó, căn cứ, xác nhận và lý do. |

Các đường dẫn cần phiên máy chủ hợp lệ. Không tạo tài khoản hay đường dẫn đăng nhập tạm. Xem kết quả kiểm tra trong [nhật ký M2](MODULE2.md). Các nhận định về ca sử dụng trong bảng trên là tiêu chí cần đạt, không phải kết luận nghiệm thu.

## Dữ liệu và bất biến

- UI03. Khi đổi danh sách, lấy tập dự kiến trừ thành viên khóa. Với R người còn lại, yêu cầu R bằng 0 hoặc ceil(R/max) ≤ floor(R/min). Chặn loại trưởng nhóm nháp thông thường. Quyết định bắt buộc cần căn cứ và người thay còn lại hoặc giải tán khi hết người. Ghi cùng lúc tư cách lớp, lượt thành viên, lời mời và lịch sử.
- UI04. Đọc người dùng từ phiên và đối chiếu lớp. Mỗi người có tối đa một lượt hiện hành trong lớp. Tạo nhóm, lượt trưởng nhóm và hồ sơ Nháp trong một giao dịch. Không xóa lượt cũ. Khi giải tán, kết thúc lượt, giữ hồ sơ nháp ngoài tập đang quản lý. Phân biệt từ chối, hủy và hết hiệu lực.
- UI05. Đề xuất riêng chỉ thuộc nhóm tạo. Lưu nháp không giữ chỗ. Khi gửi kiểm tra version, quyền đại diện, lịch và sĩ số. Lưu bản sao bất biến. Chỉ lần đầu khóa nhóm, hết hiệu lực lời mời và tính cảnh báo sau khóa. Còn một người với cấu hình 2–3 phải cảnh báo nhưng vẫn nhận.
- UI06. Chỉ quyết định trên lần gửi hiện hành. Khóa đề tài trước khi duyệt để tránh hai nhóm chiếm cùng chỗ. Yêu cầu sửa hoặc từ chối cần lý do, lúc thông báo và đủ thời lượng gửi lại. Phân công phải kiểm tra tư cách và tải 10 đồ án mỗi giảng viên mỗi lớp. Thay đặc biệt giữ bảng nháp và yêu cầu rà soát. Phân công muộn cần căn cứ cơ hội nộp đúng hạn hoặc ngoại lệ riêng.
- UI11. Đối chiếu trạng thái nguồn, hạn có hiệu lực, thông báo và ngoại lệ trước khi kết thúc. Không tự sinh điểm. Chặn đối chiếu chưa tham gia nếu chưa mở thực tế hoặc đã thuộc hồ sơ kết thúc. Nhi chịu trách nhiệm đóng lớp.

## Quyền, giao dịch và giao diện

Dùng CurrentUser, AccountQuery và ClassQuery. Chỉ truy cập dữ liệu M2. Lấy khóa theo thứ tự [giao dịch chung](../../contracts/CROSS_MODULE_TRANSACTIONS.md), đọc lại trạng thái và giờ máy chủ ngay trước ghi. Từ chối ID cũ ngay cả khi tên trạng thái lặp lại. Ghi AuditLogWriter cùng giao dịch, rollback cả thay đổi khi ghi nhật ký lỗi. Không gửi ID người thực hiện qua form.

Dùng [Base UI](../../../design-system/MASTER.md), layouts/main và fragment dùng chung. UI03 và UI06 có bảng, bộ lọc và trạng thái rỗng. UI04 hiển thị thành viên, vai trò, khóa và lời mời. UI05 giữ dữ liệu nhập hợp lệ khi lỗi. UI11 yêu cầu xác nhận có lý do. Kiểm tra bàn phím, 390 px và desktop. Lỗi quyền không tiết lộ đối tượng. Dữ liệu do người dùng nhập luôn được escape.

## Phối hợp

Nhi cung cấp quyền tài khoản, lớp, lịch, GV và nhật ký. Huy cung cấp lịch nộp và dữ liệu chấm. M2 cung cấp sáu Query và hai Command theo [REGISTRATION_CONTRACTS](../../contracts/REGISTRATION_CONTRACTS.md). Chưa thay provider tại vùng chung nếu chưa thống nhất với Huy. Không đổi DB hoặc API công khai trong các bước nội bộ.
