# Kế hoạch sửa bốn vấn đề tích hợp M1–M2–M3 sau M4

Ngày 01/01/2027 · Nhánh Huy · Bản 1 · Chưa triển khai

Căn cứ là cây làm việc trên `4e25966`, gồm cả thay đổi chưa commit trong [nhật ký tích hợp](../../../testing/2027-01-01-tien-do-phien-tich-hop-3-module.md), [biên bản M4](../../../testing/2027-01-01-tich-hop-3-module-v1.0.md) và [nghiệm thu sau M4](../MODULE3.md). Bốn phát hiện đến từ đọc mã. Cần tái hiện từng nhánh trước khi kết luận nguyên nhân và sửa.

## 1. Phạm vi và thứ tự

| Đợt | Phát hiện theo thứ tự rà soát | Ưu tiên | Kết quả mong đợi |
| --- | --- | --- | --- |
| A | 1 · Sinh viên có nhóm nháp bị 403 khi mở danh sách kết quả | Cao | Xem được trang của lớp, không có điểm trước công bố |
| A | 4 · Lớp đang chọn có thể khác lớp chứa hồ sơ | Trung bình | Lớp, hồ sơ và điểm luôn cùng phạm vi |
| B | 2 · Giảng viên phụ trách lớp đồng thời hướng dẫn bị mất danh sách hướng dẫn | Cao | Giữ thống kê lớp và hiển thị đúng hồ sơ hướng dẫn cá nhân |
| C | 3 · Nháp kết thúc trước lần gửi đầu có liên kết dẫn đến 403 | Trung bình | Chỉ hiện liên kết mà sinh viên được phép mở, giữ lịch sử hợp lệ |

Sửa tại M3 Academic, nơi ghép dữ liệu từ M2 Registration với quyền và kết quả của M1 Assessment. Dùng [hợp đồng M2](../../../contracts/REGISTRATION_CONTRACTS.md) và [hợp đồng M1](../../../contracts/ASSESSMENT_CONTRACTS.md) hiện có. Giữ nguyên quyền tại nơi xử lý yêu cầu, trạng thái, điểm, lịch sử, cách tính định mức và dữ liệu. Không dự kiến thay đổi mã sản xuất M1/M2, hợp đồng, `public-api.txt`, Security, stub, migration hay layout chung.

Đường dẫn Java dưới đây tính từ `src/main/java/vn/edu/ptit/courseproject/`. Kiểm thử cùng cấu trúc dưới `src/test/java/`. Template tính từ `src/main/resources/templates/`.

## 2. Chuẩn bị bằng chứng

- Đối chiếu thay đổi mới của Huy trước khi sửa. Dùng lại các ca đã đạt của M4 và đợt bổ sung. Chỉ tạo phương thức kiểm thử cho nhánh chưa có bằng chứng hoặc bị thay đổi trực tiếp.
- Tái hiện qua MockMvc với tài khoản thật trong môi trường thử, bean thật của cả ba module và PostgreSQL 18.7. Dùng `ThreeModuleContextTest` hoặc `ThreeModuleProjectFlowTest` theo dữ liệu cần tạo. Dùng dữ liệu riêng từng ca, tránh phụ thuộc thứ tự test hoặc làm đổi bộ mẫu dùng chung. Kiểm tra trạng thái gốc ở M2 trước khi kết luận lỗi.
- Với mỗi ca, ghi URL, vai trò, trạng thái nhóm, mã HTTP, lớp đang chọn, liên kết và nội dung thực nhận. Nếu không tái hiện được, xác minh lại dữ liệu và đường gọi trước khi đụng mã. Tách riêng kết quả trước và sau sửa. Không lưu thông tin đăng nhập hay dữ liệu cá nhân.

## 3. Đợt A · Kết quả cá nhân và lớp được chọn

[UC-042, UC-047](../../../business/modules/academic.md) · FR11, FR12 · BR17 · [AT13.2](../../../testing/academic.md)

**Nguyên nhân cần xác nhận.** `academic/report/application/ResultReportService.java` dòng 89–132 lấy hồ sơ từ `getMyProject`, kể cả nháp. Khi chọn lớp hoặc chọn hồ sơ dự phòng, dịch vụ có thể gọi `getPersonalResult` cho nhóm chưa khóa. Chính M3 kiểm tra `isOfficialMember` và từ chối trước khi gọi M1. Khi có `projectId`, dịch vụ lại chọn lớp độc lập theo tham số hoặc phần tử đầu tiên.

**Thay đổi dự kiến**

1. Tách nhánh duyệt danh sách khỏi nhánh yêu cầu một hồ sơ cụ thể. Khi duyệt, lấy lớp thuộc phạm vi từ `EnrollmentQuery.getMyClassIds()`. Nếu có `classId`, kiểm tra phạm vi trước khi đọc hồ sơ. Chỉ yêu cầu M1 đọc điểm khi hồ sơ của lớp ở trạng thái `COMPLETED`. Nếu thiếu kết quả công bố, giữ trạng thái trống, không tự tạo điểm.
2. Khi không có tham số, giữ thứ tự và ưu tiên hồ sơ hoàn thành hiện tại. Nếu chỉ có hồ sơ chưa hoàn thành, giữ lớp dự phòng và trạng thái trống. Không gọi truy vấn điểm cho nháp, hồ sơ chưa công bố hay `NOT_COMPLETED`. Không nuốt ngoại lệ từ chối quyền.
3. Khi có `projectId`, dùng `ProjectQuery.getProject` lấy lớp thật từ M2, đối chiếu phạm vi sinh viên và tư cách chính thức. Không chọn lớp đầu danh sách. Nếu truyền cả hai ID, kiểm tra lớp được yêu cầu thuộc phạm vi trước, rồi đối chiếu quan hệ lớp–hồ sơ trước khi đọc điểm. Ngoài quyền trả 403. Với hai ID đều thuộc sinh viên nhưng ghép sai, đề xuất trả lỗi tham số theo `VALIDATION_FAILED` và không hiển thị điểm. Dùng quy ước [lỗi hợp đồng](../../../contracts/CROSS_MODULE_TRANSACTIONS.md).
4. Giữ kiểm tra quyền độc lập ở `/reports/results/personal/{projectId}` và truy vấn công bố M1. Chỉ điều chỉnh `ReportController` hoặc `academic/report/personal-result.html` nếu mô hình dữ liệu chưa truyền đúng lớp hoặc chưa hiển thị được trạng thái trống. Cập nhật nơi khởi tạo dịch vụ trong `ResultReportServiceTest` nếu bổ sung phụ thuộc `ProjectQuery`.

| Dữ liệu và thao tác | Điều kiện đạt |
| --- | --- |
| Chưa có nhóm, có nhóm nháp hoặc nháp đã kết thúc. Mở `/reports/results` và chọn lớp tương ứng | HTTP 200, đúng lớp, không có điểm, không gọi M1 đọc điểm cho các hồ sơ này |
| Lớp A có nháp, lớp B đã công bố. Mở mặc định rồi chọn A | Mặc định chọn B, chuyển sang A không còn dữ liệu B |
| Chỉ truyền hồ sơ B khi B không đứng đầu danh sách, sau đó truyền đúng cặp B | Cả hai lần chọn đúng B, hiện đúng điểm cá nhân và lần chốt |
| Ghép lớp A với hồ sơ B của cùng sinh viên | Báo cặp tham số sai, không lẫn điểm hay tự đổi lớp |
| Lớp ngoài phạm vi, hồ sơ người khác hoặc liên kết trực tiếp đến nháp chưa khóa | Từ chối truy cập, không lộ điểm hay thông tin hồ sơ. Không biến lỗi quyền thành trang trống thành công |
| Thành viên đã khóa nhóm nhưng chưa công bố | Không có điểm hoặc dữ liệu nháp ở cả hai đường đọc, giữ cách từ chối hiện hành của từng đường |

## 4. Đợt B · Giảng viên kiêm nhiệm

[UC-043, UC-045](../../../business/modules/academic.md) · [UC-048](../../../business/modules/assessment.md) · FR07, FR12 · BR09, BR24 · [quyền kiêm nhiệm và lịch sử](../../../business/01-ACTORS_AND_PERMISSIONS.md) · AT13, AT21.1

**Nguyên nhân cần xác nhận.** `academic/dashboard/presentation/DashboardController.java` dòng 56–59 loại người phụ trách khỏi danh sách `supervised`. M2 trả toàn lớp cho người phụ trách qua `getVisibleAssignments`. Dùng thẳng danh sách này sẽ gắn nhầm hồ sơ của người khác vào mục hướng dẫn cá nhân.

1. Chuyển việc dựng danh sách sang `academic/dashboard/application/DashboardService.java`. Lấy người dùng từ phiên. Giữ nguyên tổng hợp, cảnh báo và nút quản lý cấp lớp. Giữ cách lấy danh sách theo quyền hiện có của GVHD không kiêm nhiệm.
2. Riêng người kiêm nhiệm, lấy danh sách của lớp qua `AssignmentQuery.getVisibleAssignments`. Dùng `ProjectQuery.getProject` đối chiếu lớp, trạng thái và `supervisorId` với tài khoản đăng nhập. Với hồ sơ đang hướng dẫn, đối chiếu thêm `currentAssignmentId`. Với hồ sơ đã kết thúc, dùng phân công cuối cùng theo BR24, không yêu cầu còn phân công đang hoạt động. Loại hồ sơ không khớp, đã bị thay hoặc không có phân công. Không dựa vào tên, ID do trình duyệt gửi hay truy vấn trực tiếp bảng M2.
3. Trả danh sách riêng cho `academic/dashboard/index.html` qua mô hình hiện hành hoặc `DashboardView`. Giữ bộ lọc báo cáo toàn lớp và CSV độc lập. M1 vẫn kiểm tra quyền khi mở `/projects/{id}/supervision`, kể cả sau khi đổi phân công trong phiên cũ.
4. Đo số truy vấn trên lớp có nhiều phân công. Cách dùng hợp đồng hiện tại phát sinh lượt đọc theo hồ sơ ở nhánh kiêm nhiệm. Không truy vấn lặp cùng hồ sơ trong một yêu cầu. Nếu cần truy vấn theo lô, ghi số đo và trình Huy phương án riêng cho M2 theo AGENTS §2 trước khi đổi hợp đồng. Không tự thêm quyền hay cắt danh sách theo giới hạn tùy ý.

| Dữ liệu và thao tác | Điều kiện đạt |
| --- | --- |
| Một lớp có nhóm X do người phụ trách hướng dẫn và Y do người khác hướng dẫn | Thống kê cấp lớp gồm cả X, Y. Danh sách cá nhân chỉ có X. Mở X được, quyền phụ trách không cấp quyền thao tác GVHD trên Y |
| Người phụ trách không có nhóm riêng | Dashboard vẫn mở, không hiển thị danh sách hướng dẫn toàn lớp dưới tên cá nhân |
| Chuyển X sang GVHD khác, giữ nguyên người phụ trách | Mất liên kết cá nhân X sau tải lại. Trang cũ bị kiểm tra lại quyền. Các chức năng phụ trách vẫn còn |
| Người kiêm nhiệm là GVHD cuối ở một hồ sơ đã kết thúc và từng bị thay ở hồ sơ khác | Chỉ hiện đúng hồ sơ cuối thuộc quyền lịch sử, chỉ đọc. Kiểm tra cả `COMPLETED` và `NOT_COMPLETED` |
| Cùng tài khoản có vai trò khác ở lớp thứ hai | Chuyển lớp không làm lẫn nhóm, thống kê hay quyền giữa hai lớp |

## 5. Đợt C · Liên kết sau khi kết thúc hồ sơ nháp

[UC-021, UC-047](../../../business/modules/academic.md) · [UC-032, UC-036](../../../business/modules/assessment.md) · FR05, FR09, FR10, FR12 · BR04, BR13, BR24 · [AT19.7, AT20.2](../../../testing/registration.md)

**Nguyên nhân cần xác nhận.** `academic/dashboard/index.html` dòng 134–141 suy ra quyền xem lịch sử và bài nộp từ trạng thái. M2 có thể chuyển nháp sang `NOT_COMPLETED` mà nhóm chưa từng khóa. Cả `TopicAndRegistrationLookupService` và `SubmissionAccess` đều cần thành viên chính thức.

1. Tại `DashboardService`, lấy hồ sơ của chính sinh viên trong lớp đang chọn. Kiểm tra `GroupQuery.isOfficialMember` bằng ID từ phiên khi cần dựng liên kết. Dùng cùng kết quả cho các điều kiện hiển thị, không đọc lặp từ template.
2. Truyền điều kiện qua `DashboardView` tới template. Với nháp kết thúc chưa khóa, giữ tên nhóm, trạng thái và thông tin nhóm được phép xem. Ẩn liên kết lịch sử đăng ký, bài nộp, phản hồi và điểm khi không đủ điều kiện. Giữ các điều kiện riêng về trạng thái và vai trò đang có.
3. Với nhóm từng khóa rồi kết thúc không hoàn thành, giữ lịch sử và bài nộp được phép đọc. Không tạo điểm, không cho ghi mới. Giữ nguyên kiểm tra quyền khi nhập URL trực tiếp.

| Dữ liệu và thao tác | Điều kiện đạt |
| --- | --- |
| Kết thúc nháp quá hạn chưa gửi. Xem dashboard bằng trưởng nhóm và thành viên | Thấy đúng trạng thái, không có liên kết dẫn tới 403. Mở thẳng lịch sử hoặc bài nộp vẫn bị từ chối |
| Nhóm đã khóa, có bài tiến độ và phản hồi, thiếu bài cuối kỳ rồi kết thúc | Cả hai liên kết đọc vẫn hoạt động, đúng phiên bản và phản hồi, không có nút ghi hay điểm |
| Nhóm đã công bố trong lớp đã đóng | Giữ tra cứu cá nhân và lịch sử hợp lệ sau khi thêm điều kiện hiển thị |

## 6. Nghiệm thu và bàn giao

- Thêm ca vào `ResultReportServiceTest`, `LookupReportDashboardIntegrationTest` và lớp tích hợp ba module phù hợp. Dùng kiểm thử đơn vị cho lựa chọn lớp và số lần gọi provider, MockMvc cho HTTP và HTML, kiểm thử tích hợp cho quyền với provider thật. Không thêm ca trùng chỉ khác tên.
- Kiểm tra Docker Linux/WSL 2 trước Testcontainers. Dùng `PostgresTestContainer.create()` và múi giờ `Asia/Ho_Chi_Minh`. Chạy Maven Wrapper với `-Dtest=TenLop#tenPhuongThuc` theo từng đợt. Chỉ chạy lại ca lỗi sau khi sửa hoặc ca có đường xử lý vừa thay đổi. Không chạy lại toàn bộ `verify`.
- Dùng Chrome với ứng dụng thật và dữ liệu thử tách biệt. Kiểm tra ba hành trình ngắn gồm chuyển lớp và xem điểm, giảng viên kiêm nhiệm mở hồ sơ rồi đổi phân công, so sánh hai nguồn dẫn đến Không hoàn thành. Ghi lại kết quả theo vai trò, đường dẫn và điểm khác biệt trước/sau. Không chạy lại toàn bộ hành trình tạo lớp đến đóng lớp đã đạt.
- Chỉ đóng từng phát hiện khi có bằng chứng cho cả đường được phép và đường bị chặn, không còn 403 ngoài dự kiến, không mở rộng quyền hoặc làm mất dữ liệu lịch sử. Nếu còn điểm chưa xác minh, ghi rõ từng nhánh.
- Kiểm tra `git diff --check`, rà tệp mới và so phần thay đổi với mốc đầu đợt. Ghi nối nhật ký module có thay đổi theo AGENTS §6, nêu lệnh, số đạt, lỗi, bỏ qua và giới hạn. Giữ nguyên tài liệu M4, checkbox và lịch sử Git.
