# Đối chiếu đặc tả và bằng chứng kiểm thử

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §7.2, 18.3, 19

Tra [ma trận nghiệm thu](ACCEPTANCE_MATRIX.md) và ca kiểm tra do từng thành viên chủ trì. [Trần Huy](assessment.md) · [Nguyễn Đức Vinh](registration.md) · [Trần Thảo Nhi](academic.md).

## Rà soát trước khi chạy

Trích các điểm 2–6 của checklist §7.2, giữ số thứ tự để tra bản gốc.

2. **Tác nhân, trách nhiệm và phân quyền.** Rà quyền kích hoạt và kết thúc lớp, xác nhận kết quả cuối đợt và điều phối nguồn lực. Đối chiếu gia hạn gửi lại, gia hạn nộp đúng hạn và mở rộng nhận bài trễ theo từng phạm vi với mục 3.3, mục 3.7 và mục 3.10. Kiểm tra quyền kiêm nhiệm, thẩm quyền điều chỉnh kế hoạch của Phòng Giáo vụ và quyền chỉ đọc khi kết thúc.
3. **Quy trình, trạng thái và ngoại lệ.** Rà điều kiện chặn khi thiết lập lớp, sĩ số bắt buộc của nhóm và cảnh báo lẻ nhóm khi tiếp nhận đăng ký hợp lệ. Rà xét duyệt thông thường, ngoại lệ, xét duyệt cuối đợt, hạn có hiệu lực, năng lực, lời mời, nộp, chấm, chốt, trả lại, công bố và đối chiếu toàn lớp. Kiểm tra trạng thái nguồn, đích và điều kiện của mỗi chuyển trạng thái liên quan.
4. **Truy vết chức năng, UML và giao diện.** Kiểm tra Bảng 3–8 có điều kiện trực tiếp và dẫn BR từ Bảng 9. Đối chiếu FR, UC, sơ đồ, giao diện và ca kiểm thử, độ chính xác của quan hệ `«include»` và `«extend»`, nguồn và ảnh UC1–UC6, màu và chú thích. Rà các mã cần chuyển hoặc bổ sung tham chiếu tại mục 6.3.
5. **CSDL và toàn vẹn dữ liệu.** Đối chiếu ERD, DBML, SQL, đặc tả bảng và cột dùng chung theo mục 6.2. Xác định vị trí kiểm tra ràng buộc và phạm vi giao dịch. Rà toàn bộ lịch sử và các thao tác đồng thời theo mục 3.18.
6. **Kiểm thử, demo và đồng bộ báo cáo.** Đối chiếu quyền tại giao diện và máy chủ. Dùng bảng tình huống để rà đặc tả và lập kịch bản ở giai đoạn design. Mục 18 đối chiếu các tình huống với mã AT dự kiến. Bằng chứng thực thi được ghi khi chạy kiểm thử sản phẩm.

Đối chiếu thêm 18 ca của ver12 tại mục 18.2. Kiểm tra mốc mở thực tế, tính nhất quán của nhóm nháp khi đổi danh sách và cơ hội nộp sau phân công muộn. Giữ số thứ tự của 102 tình huống gốc trong các tệp nghiệm thu.

Các tình huống trên dùng để đối chiếu đặc tả. Kết quả kiểm thử thực thi cần bằng chứng của phiên bản sản phẩm tương ứng.

### 18.3. Cấp kiểm thử khi có bản thực thi

- Kiểm thử đơn vị cho công thức, làm tròn, quy tắc thời gian, chia nhóm, định mức và điều kiện chuyển trạng thái.
- Kiểm thử tích hợp PostgreSQL cho khóa ngoại, duy nhất có điều kiện, giao dịch, cạnh tranh, gửi lặp. Kiểm thử phối hợp CSDL–kho tệp khi lưu lỗi hoặc khôi phục.
- Kiểm thử qua giao diện và tầng nhận yêu cầu cho quyền đọc/ghi/tải, phiên, cơ chế bảo vệ yêu cầu ghi theo thiết kế, trạng thái rỗng và các ngoại lệ hiển thị.
- Kiểm thử demo xuyên suốt ba luồng, nhánh trả bảng điểm, phân quyền công bố và kết thúc lớp. Rà thích hợp tính đầy đủ của chức năng trước khi ghi mức hoàn thành Chương V.

Xem [dữ liệu và tiêu chí đo](../business/04-NON_FUNCTIONAL_REQUIREMENTS.md). Khi ghi bằng chứng, liên kết mã ca với cấu hình, dữ liệu, thao tác, kết quả mong đợi, kết quả thực tế và tệp minh chứng.

## Demo và bàn giao

Bản thực thi gồm ứng dụng, quản lý phụ thuộc, cấu hình mẫu, migration và seed, hướng dẫn chạy, sao lưu/khôi phục, tài khoản demo, kịch bản kiểm thử và bằng chứng.

Kịch bản demo dùng tài khoản theo vai trò. Đưa lớp vào hoạt động, tạo nhóm, xét yêu cầu sửa rồi duyệt, phân công, nộp tiến độ và cuối kỳ, chấm, trả lại khi cần, chốt lại và công bố. Minh họa thêm kiểm tra sai quyền, hạn và điều kiện kết thúc lớp. Phương án trình diễn cục bộ kế thừa từ design ver1.
