# M2 · Quản lý nhóm, đăng ký và phân công đồ án

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §12.2 · Nguyễn Đức Vinh · 20 Use Case

Vinh quản lý danh sách Sinh viên, thành viên nhóm, lời mời, đề tài, các lần gửi, xét duyệt và phân công. Lần gửi đầu thành công khóa nhóm. Vinh cung cấp thông tin nhóm, đề tài, lịch sử đăng ký, định mức và phân công, đồng thời quản lý thao tác chuyển trạng thái hồ sơ và ghi nhận ngoại lệ. Xem mục 3.5–3.9, 3.13–3.15 và 16.3–16.6, 16.11.

Đối chiếu [điều kiện chung và quan hệ giữa các UC](../08-TRACEABILITY_MATRIX.md), [quyền](../01-ACTORS_AND_PERMISSIONS.md), [quy tắc và giới hạn](../02-BUSINESS_RULES.md), [biểu mẫu](../03-FUNCTIONAL_REQUIREMENTS.md), [luồng](../06-BUSINESS_FLOWS.md), [ngoại lệ](../07-BUSINESS_EXCEPTIONS.md) và [giao dịch](../../contracts/CROSS_MODULE_TRANSACTIONS.md). Tra nhóm AT theo [ma trận nghiệm thu](../../testing/ACCEPTANCE_MATRIX.md) vì một nhóm có thể do nhiều người kiểm tra.

<a id="uc2"></a>

## UC2 Phòng Giáo vụ · Bảng 4

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-010 Phân bổ Sinh viên | Phân bổ lớp | FR02, FR03, BM02.5, BM03.3, UI03, UI04 | Chọn danh sách dự kiến → kiểm tra tư cách, nhóm đã khóa và khả thi → lưu. Nếu quyết định học vụ bắt buộc gây bất khả thi, chuyển xử lý ngoại lệ theo mục 3.5. Khi đưa người ra khỏi lớp, áp dụng mục 3.5–3.6. Chặn nếu phải chuyển vai trò hoặc giải tán trước. Với ngoại lệ bắt buộc, kiểm tra căn cứ và người ở lại trước khi ghi đồng thời. | BR01–BR02, BR04, BR23. AT18, AT19. |
| UC-058 Thay Trưởng nhóm đã khóa trong trường hợp đặc biệt | Đại diện nhóm đã khóa | FR03, BM03.3, UI04 | Phòng Giáo vụ chọn thành viên hiện có trước giai đoạn chấm, nhập lý do → lưu thay đại diện. Kiểm tra điều kiện nhóm và giữ danh sách. | BR04. AT19. |

<a id="uc3"></a>

## UC3 Giảng viên phụ trách lớp · Bảng 5

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-018 Quản lý đề tài lớp | Đề tài | FR04, BM04, UI05 | Chọn thêm/cập nhật/ngừng sử dụng → kiểm tra lớp, trạng thái và khóa đề tài → lưu hoặc từ chối nếu đã khóa. | BR06–BR08. AT05. |
| UC-024 Xem hàng chờ và lịch sử xét duyệt | Xét duyệt và hạn gửi lại | FR06, BM06.2, UI06 | Chọn lớp phụ trách → tải hồ sơ, lần gửi hiện hành, quyết định, hạn và cảnh báo. Hồ sơ quá hạn chưa xử lý vẫn nằm trong hàng chờ phù hợp. | BR05, BR08. AT04, AT20. |
| UC-025 Xét duyệt hồ sơ | Xét duyệt và hạn gửi lại | FR06, BM06.2, UI06 | Chọn hồ sơ và lần gửi hiện hành → duyệt, yêu cầu sửa hoặc từ chối theo điều kiện. Áp nhánh mất chỗ và ngoại lệ nếu thiếu thời gian. Xét Không hoàn thành đi qua UC-065. | BR05–BR08, BR18–BR19. AT04–AT05, AT20. |
| UC-026 Phân công GVHD lần đầu | Hướng dẫn | FR07, BM07, UI06 | Mở hồ sơ Đã duyệt → chọn Giảng viên → bao gồm UC-052 → tạo phân công và chuyển Đang thực hiện. Thiếu người đủ điều kiện thì giữ hồ sơ và cảnh báo. Nếu muộn do tổ chức, kiểm tra lịch theo mục 3.10 và ghi căn cứ hoặc ngoại lệ. | BR09–BR10. AT06, AT07. |
| UC-027 Thay GVHD | Hướng dẫn | FR07, BM07, UI06 | Chọn phân công hiện hành, người thay và lý do → áp điều kiện thay thông thường hoặc đặc biệt → đóng phân công cũ, tạo phân công mới. Đang chấm giữ bảng và khóa; đã chốt phải trả lại trước. | BR09–BR10, BR24. AT06. |
| UC-052 Kiểm tra tư cách và định mức GVHD | Hướng dẫn | FR07, BM07, UI06 | Hệ thống kiểm tra Giảng viên thuộc lớp, khả năng nhận và định mức trong thao tác phân công/thay. Trả điều kiện hoặc lý do không đạt. | BR09–BR10. AT06. |
| UC-063 Gia hạn gửi lại riêng | Xét duyệt và hạn gửi lại | FR06, BM06.3, UI06 | Chọn hồ sơ, hạn và lý do → kiểm tra thời lượng, lịch xét duyệt và lịch nộp → ghi hạn riêng nếu trong kế hoạch. Chuyển UC-059 nếu cần điều chỉnh kế hoạch. | BR08, BR19–BR20. AT20. |
| UC-065 Xác nhận Không hoàn thành | Kết thúc hồ sơ | FR15, FR06, BM13.1, UI06, UI11 | Chọn hồ sơ và căn cứ → kiểm tra trạng thái nguồn, thời hạn, ngoại lệ và lý do, gồm sáu điều kiện nếu xét cuối đợt → kết thúc hồ sơ và phân công nếu có. Kiểm tra cơ hội nộp khi áp dụng căn cứ thiếu bài sau chậm phân công. | BR08, BR18, BR24. AT20, AT22. |
| UC-066 Xác nhận Sinh viên chưa tham gia | Kết thúc lớp | FR15, BM13.2, UI11 | Chọn Sinh viên thuộc diện thực hiện, kiểm tra hết thời gian hiệu lực, đối chiếu nhóm/hồ sơ và ngoại lệ → lưu xác nhận có lý do ở cấp lớp. Phải có thời điểm mở thực tế. | BR25. AT22. |

<a id="uc5"></a>

## UC5 Sinh viên · Bảng 7

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-012 Tạo nhóm nháp | Nhóm nháp | FR03, BM03.1, UI04 | Sinh viên thuộc lớp, chưa có nhóm đang hoạt động và còn thời gian lập nhóm → nhập tên → tạo nhóm, tư cách Trưởng nhóm và hồ sơ Nháp cùng lúc. | BR01, BR03, BR05. AT03, AT19. |
| UC-013 Phản hồi lời mời | Lời mời | FR03, BM03.2, UI04 | Mở lời mời đang chờ → chấp nhận hoặc từ chối. Kiểm tra lại quyền, thời hạn, sĩ số, nhóm và tư cách. Chấp nhận hợp lệ thêm thành viên và cập nhật lời mời liên quan. | BR01, BR03, BR23. AT02. |
| UC-014 Rời nhóm nháp | Nhóm nháp | FR03, BM03.1, UI04 | Thành viên thường xác nhận rời khi còn được phép → kết thúc tư cách hiện hành, giữ lịch sử. Trưởng nhóm phải áp dụng UC-016 hoặc UC-017 theo tình trạng nhóm. | BR04. AT19. |

<a id="uc6"></a>

## UC6 Trưởng nhóm · Bảng 8

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-015 Gửi hoặc hủy lời mời | Lời mời | FR03, BM03.2, UI04 | Trưởng nhóm nháp chọn Sinh viên đủ điều kiện hoặc lời mời đang chờ → gửi hoặc hủy → lưu trạng thái, người và thời điểm. | BR03, BR23. AT02, AT19. |
| UC-016 Chuyển quyền Trưởng nhóm | Nhóm nháp | FR03, BM03.3, UI04 | Chọn thành viên hiện có khi nhóm còn quyền đổi → cập nhật đại diện, giữ đúng một Trưởng nhóm. Khi đã khóa, dùng nhánh đặc biệt UC-058 nếu đủ điều kiện. Can thiệp học vụ trước khóa chỉ qua UC-010. | BR04. AT19. |
| UC-017 Giải tán nhóm nháp | Nhóm nháp | FR03, BM03.1, UI04 | Trưởng nhóm xác nhận khi còn thời gian lập nhóm → kết thúc nhóm, giải phóng tư cách hiện hành và làm hết hiệu lực lời mời. Giữ lịch sử hồ sơ Nháp đã ngừng tham gia. Phòng Giáo vụ chỉ giải tán theo ngoại lệ UC-010 khi không còn người ở lại. | BR04, BR23, BR25. AT19. |
| UC-022 Lưu nháp hồ sơ hoặc đề tài tự đề xuất | Hồ sơ đăng ký | FR05, FR04, BM04, BM05, UI05 | Nhập nội dung được phép chỉnh cho lần gửi tiếp theo → kiểm tra quyền và phạm vi đề tài → lưu nháp. Giữ nguyên các bản sao đã gửi. | BR05, BR07–BR08. AT04. |
| UC-023 Gửi lần đầu hoặc gửi lại | Hồ sơ đăng ký | FR05, BM05, UI05 | Chọn đề tài và xác nhận → áp điều kiện lần đầu hoặc hạn gửi lại → lưu bản sao, khóa nhóm ở lần đầu và chuyển Đã gửi đăng ký. Chặn sai sĩ số nhóm, cảnh báo lẻ nhóm còn lại sau lần đầu hợp lệ. | BR02, BR04–BR08, BR19. AT03–AT05, AT20. |
| UC-067 Loại thành viên nhóm nháp | Nhóm nháp | FR03, BM03.1, UI04 | Trưởng nhóm chọn thành viên khác → kiểm tra thời gian và trạng thái → kết thúc tư cách thành viên, giữ lịch sử. | BR01, BR04. AT19. |
