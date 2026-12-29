# M1 · Quản lý thực hiện và đánh giá đồ án

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §12.2 · Trần Huy · 21 Use Case

Huy quản lý lịch nộp, tệp, phiên bản, phản hồi và bảng điểm. Khi bắt đầu chấm sau thời điểm đóng, GVHD khóa bản cuối kỳ hợp lệ mới nhất. GVHD chốt điểm. Phòng Giáo vụ kiểm tra, trả lại kèm lý do hoặc công bố toàn bảng. Huy cung cấp lịch hiệu lực, tình trạng bài nộp, trạng thái chấm và dữ liệu kết quả theo quyền. Xem mục 3.10–3.14 và 16.7–16.10.

Đối chiếu [điều kiện chung và quan hệ giữa các UC](../08-TRACEABILITY_MATRIX.md), [quyền](../01-ACTORS_AND_PERMISSIONS.md), [quy tắc và giới hạn](../02-BUSINESS_RULES.md), [biểu mẫu](../03-FUNCTIONAL_REQUIREMENTS.md), [luồng](../06-BUSINESS_FLOWS.md), [ngoại lệ](../07-BUSINESS_EXCEPTIONS.md) và [giao dịch](../../contracts/CROSS_MODULE_TRANSACTIONS.md). Tra nhóm AT theo [ma trận nghiệm thu](../../testing/ACCEPTANCE_MATRIX.md) vì một nhóm có thể do nhiều người kiểm tra.

<a id="uc2"></a>

## UC2 Phòng Giáo vụ · Bảng 4

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-038 Công bố kết quả đồ án | Bảng điểm | FR11, BM11.4, UI10 | Phòng Giáo vụ chọn bảng đã chốt và lần chốt hiện hành → xác nhận công bố cả bảng → đồng bộ trạng thái, lịch sử, phân công và quyền xem cá nhân. Từ chối chốt cũ hoặc bảng chưa đủ điều kiện. | BR17, BR20, BR24. AT12. |
| UC-055 Kiểm tra bảng điểm đã chốt | Bảng điểm | FR11, BM11.3, UI10 | Phòng Giáo vụ mở lần chốt → đối chiếu danh sách, điểm, trọng số, công thức và bài chấm. Chỉ tra cứu được chi tiết đúng quyền ở mục 3.3. | BR17. AT12. |
| UC-056 Trả lại bảng điểm trước công bố | Bảng điểm | FR11, BM11.3, UI10 | Phòng Giáo vụ xác nhận lần chốt và nhập lý do → ghi lịch sử, đưa bảng về Nháp và hồ sơ về Đang chấm điểm. Giữ bài chấm và khóa nộp. Từ chối nếu lần chốt đã thay hoặc đã công bố. | BR17, BR20. AT12. |

<a id="uc3"></a>

## UC3 Giảng viên phụ trách lớp · Bảng 5

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-028 Tạo và cấu hình mốc nộp | Lịch nộp | FR08, BM08, UI08 | Nhập loại, mở, hạn, đóng → kiểm tra lịch và số mốc → lưu mốc hợp lệ. Mốc đã có bài tuân thủ bảo toàn theo mục 3.10. | BR11. AT07. |
| UC-029 Cấu hình thời gian nhận bài trễ | Lịch nộp | FR08, BM08, UI08 | Đặt thời điểm đóng bằng hạn nếu cấu hình không nhận trễ, hoặc muộn hơn nếu nhận trễ. Với mốc đã có bài, dùng nghiệp vụ kéo dài tương ứng. | BR11. AT07. |
| UC-030 Theo dõi tình trạng nộp theo mốc | Lịch nộp | FR08, BM08, UI08 | Chọn lớp và mốc → trả danh sách theo lịch hiệu lực, phiên bản đã nhận và phân loại đã ghi. | BR11–BR13. AT07, AT13. |
| UC-064 Gia hạn nộp hoặc mở rộng nhận trễ | Lịch nộp | FR08, BM08, UI08 | Chọn mốc và phạm vi lớp/nhóm → kiểm tra kế hoạch và lịch hiệu lực → lưu thay đổi. Giữ phân loại bản cũ và khóa chấm. Nếu mất cơ hội đúng hạn do chậm phân công, chỉ kéo dài nhận trễ là chưa đủ. | BR11–BR13, BR20. AT07. |

<a id="uc4"></a>

## UC4 Giảng viên hướng dẫn · Bảng 6

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-031 Xem danh sách phiên bản bài nộp | Bài nộp | FR09, BM09, UI07 | Chọn đồ án đúng phạm vi → xem phiên bản, mốc, phân loại, người nộp và lịch sử gia hạn theo quyền GVHD. | BR13, BR24. AT09, AT13. |
| UC-035 Phản hồi phiên bản bài nộp | Phản hồi | FR10, BM10, UI07 | GVHD có phân công hiệu lực chọn phiên bản và nhập nhận xét hợp lệ trong thời gian nhận bài → lưu liên kết phản hồi. Kiểm tra quyền trước khi ghi. | 3.3, 3.10, BR24. AT21. |
| UC-039 Bắt đầu chấm | Bảng điểm | FR11, BM11.2, UI09 | GVHD hiện hành mở hồ sơ sau thời điểm đóng cuối kỳ → kiểm tra bộ tiêu chí và chọn bản cuối kỳ hợp lệ mới nhất → khóa, tạo bảng Nháp. Mở lại hồ sơ đang chấm thì trả bảng hiện có. | BR14–BR15. AT09. |
| UC-040 Nhập và lưu nháp điểm | Bảng điểm | FR11, BM11.2, UI09 | GVHD có quyền mở bảng Nháp → nhập điểm theo cặp → kiểm tra phạm vi, giới hạn và lần cập nhật → lưu nháp. Khi tiếp nhận giữa giai đoạn chấm, ghi nhận việc rà soát theo từng cặp. | BR09, BR16–BR17. AT06, AT11. |
| UC-041 Chốt hoặc chốt lại bảng điểm | Bảng điểm | FR11, BM11.2, UI09 | Kiểm tra phân công, đủ đúng cặp và hoàn tất rà soát nếu được thay giữa giai đoạn chấm → tính điểm, lưu bản chốt và đồng bộ trạng thái. | BR16–BR17. AT10–AT12, AT23. |
| UC-048 Xem chi tiết nhóm và hồ sơ được hướng dẫn | Theo dõi | FR12, BM12, UI07 | Mở đồ án từ danh sách được phép → xem nhóm, hồ sơ và lịch sử theo phân công hiệu lực hoặc quyền GVHD cuối cùng. Phân công là căn cứ phạm vi từ FR07. | BR09, BR24. AT13, AT21. |
| UC-049 Tải tệp của đồ án được hướng dẫn | Bài nộp | FR09, BM09, UI07 | Chọn phiên bản từ UC-031 → kiểm tra lại phạm vi và phiên bản → tải tệp hoặc từ chối. | BR13, BR24. AT08, AT13. |

<a id="uc5"></a>

## UC5 Sinh viên · Bảng 7

| Mã và mục tiêu | Công việc | FR, biểu mẫu và màn hình | Điều kiện, luồng, kết quả và ngoại lệ | Căn cứ và AT |
| --- | --- | --- | --- | --- |
| UC-032 Xem phiên bản báo cáo của nhóm | Bài nộp | FR09, BM09, UI07 | Chọn hồ sơ nhóm → trả các phiên bản và phân loại trong phạm vi được xem. | BR13. AT09, AT13. |
| UC-033 Nộp phiên bản tiến độ | Bài nộp | FR09, BM09, UI07 | Thành viên chính thức chọn mốc tiến độ → bao gồm UC-051 → lưu tệp và phiên bản. Đã nộp cuối kỳ vẫn được nộp tiến độ khi đúng điều kiện. | BR11–BR14. AT07–AT09, AT14. |
| UC-034 Nộp phiên bản cuối kỳ | Bài nộp | FR09, BM09, UI07 | Thành viên chính thức chọn mốc cuối kỳ → bao gồm UC-051 → lưu tệp và phiên bản. Lần đầu hợp lệ chuyển Đã nộp cuối kỳ. | BR11–BR14. AT07–AT09, AT14. |
| UC-036 Xem phản hồi của GVHD | Phản hồi | FR10, BM10, UI07 | Sinh viên chọn phiên bản của nhóm → đọc nhận xét thuộc đúng phiên bản. | 3.3, BR13. AT21. |
| UC-050 Tải tệp của nhóm | Bài nộp | FR09, BM09, UI07 | Chọn phiên bản từ UC-032 → kiểm tra lại nhóm → tải đúng tệp hoặc từ chối. | BR13. AT08, AT13. |
| UC-051 Kiểm tra điều kiện nộp | Bài nộp | FR09, BM09, UI07 | Hệ thống kiểm tra thành viên, mốc, lịch hiệu lực, trạng thái, tệp, phiên bản và khóa chấm khi UC-033/UC-034 gọi. Trả điều kiện đạt hoặc nguyên nhân từ chối. | BR11–BR14, BR19–BR20. AT07–AT09, AT14. |
| UC-069 Xem mốc nộp của nhóm | Lịch nộp | FR08, BM08, UI07 | Sinh viên mở đồ án của nhóm → xem mốc và lịch hiệu lực, kể cả thời điểm đóng và gia hạn áp dụng. | BR11, BR19. AT07. |
