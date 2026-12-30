# Kế hoạch M2 · Registration 1.0

[Đặc tả](../REQUIREMENTS.md) · [Nhật ký thực tế](../MODULE2.md) · [Ca kiểm thử](../../../testing/registration.md)

Mỗi đợt có thể kiểm tra độc lập. Trạng thái triển khai được ghi trong nhật ký. Các mục dưới đây là công việc dự kiến.

| Đợt | Phạm vi | Backend và dữ liệu | Frontend | Điều kiện qua đợt |
|---|---|---|---|---|
| 0 | Nhận khung | Kiểm tra JDK 17, PostgreSQL 18.7 bằng Testcontainers, 3 test nhận khung, GroupSizePolicy | Đọc layout và danh mục fragment | So sánh lớp 40 và 41 người ở AT03.4–5 |
| 1 | UC-012 | Dựng group/domain, infrastructure, application, presentation. Đọc tư cách, khóa, tạo nhóm và hồ sơ, ghi audit | UI04 GET group, POST group/create, lỗi tên và trạng thái khóa | AT03.2, AT19. Test tài khoản sai lớp, hạn, gửi đôi, rollback, CSRF, render HTML |
| 2 | UC-013–017, 067 | Bổ sung lệnh mời, hủy, nhận, từ chối, rời, loại, chuyển quyền, giải tán. Khóa lại nhóm và danh sách trước ghi | UI04 danh sách thành viên, hộp mời, xác nhận hệ quả | AT02, AT19. Hai lời mời đồng thời chỉ tạo một lượt hiện hành |
| 3 | UC-010, 058 | Enrollment đối chiếu tập người trước/sau, nhóm nháp, thay đại diện đặc biệt. Xác nhận phối hợp với Nhi | UI03 phân bổ và UI04 thay đại diện có lý do | AT18–19. Giữ nguyên thành viên khóa, kiểm tra rollback toàn bộ |
| 4 | UC-018, 022, 023 | Topic và registrationrequest. Lưu đề xuất, bản sao, version, khóa thành viên lần đầu | UI05 danh mục quản lý, nháp, gửi và gửi lại | AT03–05, AT20. Hai lần gửi song song trên bảy người theo AT03.6 |
| 5 | UC-024, 025, 063 | Review kiểm tra lần gửi, khóa đề tài, quyết định và gia hạn riêng | UI06 hàng chờ, lịch sử, lý do, hạn trước/sau | AT04–05, AT20. Hai nhóm cùng đề tài chỉ một nhóm được duyệt |
| 6 | UC-026, 027, 052 | Assignment kiểm tra tư cách, tải, lịch hiệu lực từ M1, lịch sử thay và ngoại lệ | UI06 bộ chọn GVHD, tải và lý do chặn | AT06–07. Tải 9/10 và 10/10, phân công sau đóng cuối kỳ |
| 7 | UC-065, 066 | Closure đối chiếu bằng chứng, tình trạng chưa tham gia, kết thúc phân công | UI11 xem căn cứ và xác nhận | AT20, AT22. Chặn khi ngoại lệ liên quan chưa giải quyết |
| 8 | Liên module | Đối chiếu từng Query/Command với consumer, thống nhất Huy trước khi gỡ stub, kiểm tra chữ ký | Kiểm tra đường dẫn từ dashboard và trang tra cứu của Nhi | ProviderSelectionTest, ContractSurfaceTest, ConsumerExpectations và kiểm thử liên module |

## Quy trình kiểm tra từng đợt

1. Viết unit test cho điều kiện biên và ca từ chối. Test lưu dữ liệu dùng PostgresTestContainer.create() và CourseProjectApplication.application(). Kiểm tra cả bảng bị ảnh hưởng sau lỗi.
2. Tạo form/view model tối thiểu. Kiểm tra quyền trước chuyển kiểu, xác nhận thay đổi trạng thái ở service. MockMvc kiểm tra thiếu CSRF, ID ngoài lớp, lỗi nhập, escape và chuyển hướng sau ghi.
3. Chạy npm ci khi thiếu phụ thuộc, npm run build:css và kiểm tra ở 390 px cùng desktop. Chạy Maven với -Dtest theo phạm vi. Trước bàn giao chạy verify có Docker và kiểm tra lại CSS sau clean.
4. Ghi số test thực tế, tệp và phụ thuộc vào MODULE2.md. Không đánh dấu một UC hoàn tất chỉ dựa trên test domain. Khi thiếu provider, kiểm tra với test double ở src/test và ghi rõ giới hạn. Không tự cấp migration hay sửa vùng dùng chung.

## Đối chiếu kiểm thử M2

Các dòng dưới đây chỉ đến bằng chứng trong mã kiểm thử cho từng nhóm nghiệp vụ. Một bài kiểm thử có thể kiểm tra nhiều điều kiện. Số bài chạy thành công không tương đương số tiêu chí nghiệm thu trong [danh sách AT](../../../testing/registration.md).

| Nhóm | Bằng chứng tại M2 | Điều kiện kiểm tra |
| --- | --- | --- |
| AT02, AT19 | GroupFlowTest, các ca at02_2, simultaneousInvitationsAllowOneMembership, lateReviewPreservesSubmissionAndRecordsOneException | Nhận lời mời đồng thời, khóa và giải tán nhóm, hết hiệu lực lời mời, đổi đại diện có lý do và đúng thành viên |
| AT03 | GroupSizePolicyTest, at03_6_concurrentGroupsUseFreshRoster, firstSubmissionLocksMembersAndPreservesSnapshot | Sĩ số, số sinh viên còn lại, thời điểm khóa và dữ liệu bản gửi đầu tiên |
| AT04 | ResubmissionWindowTest, at04_5, at04_10 | Mốc 48 giờ, hạn riêng, lỗi khi lưu thông báo và thời gian tính lại lúc thử lại |
| AT05 | at05_1, at05_2, at05_3, firstSubmissionLocksMembersAndPreservesSnapshot | Hai nhóm cùng đề tài, quyền chọn lại, cảnh báo thiếu đề tài khi tự đề xuất |
| AT06 | at06_1_and_5, at06_4, at06_10 | Tải hướng dẫn, phiếu đã chốt, lịch chấm và hoàn tác khi chuyển GVHD |
| AT20 | at20_1_and_2, at20_3, at20_6_9_10, at20_8 | Đúng hạn và sau hạn, căn cứ đã thông báo, gia hạn đồng thời với kết thúc |
| AT22 | at22_1, at22_5_and_7, at22_6 | Dừng triển khai, giữ lịch sử, đối soát người đã rời nhóm và tránh tính hai lần |

Trong GroupFlowTest, MockMvc đi qua controller và service với PostgreSQL tạm. Các ca queriesRespectOwnershipAndLockedRoster, exceptionsStayScopedAndRequireActualOpening và gradingRequiresFreshReferencesAndEndsAssignmentAtPublication gọi trực tiếp phần triển khai hợp đồng. Khi chuyển provider, cần chạy lại với dữ liệu Academic và Assessment thật, kiểm tra mã sinh viên, minh chứng chấm, quyền phát sự kiện, đường dẫn từ dashboard và việc chọn đúng một bean cho từng hợp đồng.

Các trang HTML xuất từ test nằm trong target/ui-08/m2-*.html. Kiểm tra bố cục tại 390 px và 1440 px chỉ đánh giá trạng thái đã kết xuất. Luồng đăng nhập và thao tác từ các module khác cần được kiểm tra riêng sau khi kết nối.
