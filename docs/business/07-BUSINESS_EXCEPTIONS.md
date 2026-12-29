# Ngoại lệ và giới hạn phiên bản đầu

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §3.17, 14.4, 20

### 3.17. Ngoại lệ nghiệp vụ và phạm vi phiên bản đầu

- **Phản ánh kết quả.** Sinh viên có thể phản ánh hoặc đề nghị xem xét kết quả sau công bố theo quy trình học vụ bên ngoài hệ thống. Hệ thống giữ kết quả đã công bố và lịch sử để đối chiếu. Phúc khảo trực tuyến, mở khóa hoặc sửa điểm đã công bố thuộc phạm vi bên ngoài phiên bản đầu.
- **Thay đổi thành viên.** Các trường hợp rút học phần, bảo lưu hoặc quyết định học vụ sau khi khóa thành viên xử lý theo quy trình bên ngoài. Dữ liệu nhóm, bài nộp và lịch sử được giữ để đối chiếu. Ngoại lệ thay người đại diện áp dụng đúng mục 3.6.
- **Ngoại lệ học vụ và kế hoạch.** Áp dụng mục 3.5 cho danh sách lớp, mục 3.7 và mục 3.8 cho xét duyệt muộn hoặc mất đề tài cuối đợt, mục 3.8 cho nhu cầu đổi đề tài đã duyệt và mục 3.9 cho thiếu Giảng viên. Giữ hồ sơ và lịch sử khi cần xử lý ngoài hệ thống. Không tự mở khóa thành viên, điểm hoặc phiên bản đã dùng để chấm. Mục 3.6 giới hạn can thiệp học vụ trước khóa. Mục 3.7 xử lý đợt chưa mở và mục 3.10 xử lý lịch nộp do phân công muộn.
- **Phạm vi chức năng.** Hội đồng chấm nhiều Giảng viên, chấm phản biện độc lập, công bố hàng loạt, đồng bộ với cổng đào tạo, quy đổi điểm chữ và GPA, xét Đạt hoặc Trượt học phần, tự động phân nhóm và tự động phân công GVHD nằm ngoài phạm vi phiên bản đầu. Không tự động trừ điểm nộp trễ hoặc gán điểm 0 khi thiếu bài.

## Tra điều kiện phát sinh và giải quyết

| Trường hợp | Điều kiện cần đọc |
| --- | --- |
| Đợt chưa từng mở, điều chỉnh lịch và kết thúc lớp (QĐ01) | [3.4](06-BUSINESS_FLOWS.md#muc-3-4), [3.7](06-BUSINESS_FLOWS.md#muc-3-7), [3.15](06-BUSINESS_FLOWS.md#muc-3-15) |
| Thay danh sách, Trưởng nhóm nháp và lời mời (QĐ02) | [3.5](06-BUSINESS_FLOWS.md#muc-3-5), [3.6](06-BUSINESS_FLOWS.md#muc-3-6) |
| Thiếu cơ hội gửi lại, mất đề tài và xét cuối đợt | [3.7](06-BUSINESS_FLOWS.md#muc-3-7), [3.8](06-BUSINESS_FLOWS.md#muc-3-8), [3.13](05-STATE_MACHINES.md) |
| Thiếu nguồn lực hoặc phân công muộn (QĐ03) | [3.9](06-BUSINESS_FLOWS.md#muc-3-9), [3.10](06-BUSINESS_FLOWS.md#muc-3-10), [3.13](05-STATE_MACHINES.md) |
| Thay người đang chấm, trả lại và chốt lại | [3.9](06-BUSINESS_FLOWS.md#muc-3-9), [3.12](06-BUSINESS_FLOWS.md#muc-3-12), [3.14](01-ACTORS_AND_PERMISSIONS.md) |
| Đối chiếu ngoại lệ còn mở và quyền kết thúc | [3.15](06-BUSINESS_FLOWS.md#muc-3-15), [3.16](06-BUSINESS_FLOWS.md#muc-3-16), [16.11](../contracts/CROSS_MODULE_TRANSACTIONS.md) |

Xem [phạm vi bản ghi và căn cứ giải quyết trong §14.4](../database/DATABASE.md#exceptions) và [các ca của ba quyết định](../testing/ACCEPTANCE_MATRIX.md#ver12).
