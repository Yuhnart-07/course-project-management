# Truy vết yêu cầu, thiết kế và nghiệm thu

[Tra cứu theo mục](../business/00-OVERVIEW.md) · [Phân công 5.0](../../REQUIREMENTS.md) · [Kiến trúc 1.1](../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §6.3, 12, 17

Tra đặc tả từng UC theo người thực hiện mã nguồn. Cột tác nhân mô tả người sử dụng hệ thống. Đối chiếu thêm [chức năng và biểu mẫu](03-FUNCTIONAL_REQUIREMENTS.md), [giao diện](../guides/FRONTEND_GUIDE.md), [xử lý](../contracts/CROSS_MODULE_TRANSACTIONS.md) và [nhóm AT](../testing/ACCEPTANCE_MATRIX.md).

## 12. Danh mục và đặc tả Use Case

### 12.1. Tổ chức danh mục

| Sơ đồ | Tác nhân | Bảng chức năng |
| --- | --- | --- |
| UC1 | Người dùng | Bảng 3 |
| UC2 | Phòng Giáo vụ | Bảng 4 |
| UC3 | Giảng viên phụ trách lớp | Bảng 5 |
| UC4 | Giảng viên hướng dẫn | Bảng 6 |
| UC5 | Sinh viên | Bảng 7 |
| UC6 | Trưởng nhóm | Bảng 8 |

UC-001–UC-054 kế thừa mã từ các nguồn hiện tại. UC-055–UC-070 bổ sung chức năng đã có căn cứ trong Rule. UC-038 chuyển sang UC2 và Bảng 4, giữ FR11. UC-037 ở UC3 và Bảng 5. UC-033, UC-034, UC-051 chuyển sang UC5 và Bảng 7, giữ FR09. UC-048 truy vết FR12 về tra cứu, áp phạm vi theo FR07 và BR24. UC-022 giữ liên kết FR04 khi lưu đề xuất riêng. UC-017 và UC-029 giữ mục đích nghiệp vụ và cập nhật điều kiện theo mục 3.6 và 3.10.

Các luồng UC01–UC06 của design ver1 được dùng để đối chiếu kịch bản xuyên suốt. Mã UC1–UC6 dành cho sơ đồ theo tác nhân.

| Luồng cũ | Kịch bản tích hợp | Điểm truy vết chính |
| --- | --- | --- |
| UC01 | Thành lập nhóm và phản hồi lời mời | UC-012–UC-017, UC-058, UC-067, UML05 |
| UC02 | Gửi đăng ký lần đầu và gửi lại | UC-021–UC-023, UML06 |
| UC03 | Xét duyệt, cấp hạn riêng và xử lý cuối đợt | UC-024–UC-025, UC-059, UC-063, UC-065, UML06 |
| UC04 | Phân công hoặc thay GVHD | UC-026–UC-027, UC-052, UC-057, UML07 |
| UC05 | Nộp, xem và phản hồi các phiên bản | UC-031–UC-036, UC-049–UC-051, UC-064, UC-069, UML08 |
| UC06 | Chấm, chốt, trả lại và công bố | UC-037–UC-042, UC-055–UC-056, UML09 |

### 12.2. Đặc tả theo tác nhân

Tên nhóm công việc dùng để tổ chức các dòng Bảng 3–8. Một dòng có thể dẫn nhiều UC có chung mục tiêu công việc. Khi điền báo cáo, ghi điều kiện và công thức trực tiếp theo mục 1.2. Tác nhân của từng bảng khởi phát bằng thao tác nêu trong luồng, sau khi đã xác thực và có quyền theo mục 3.3, trừ đăng nhập và các bước kiểm tra do hệ thống thực hiện. Với thao tác ghi, hậu điều kiện là kết quả được nêu ở cuối luồng. Khi thiếu tiền điều kiện, hệ thống báo nguyên nhân phù hợp và bảo toàn trạng thái theo mục 3.18.

| Tác nhân | [Trần Huy](modules/assessment.md) | [Nguyễn Đức Vinh](modules/registration.md) | [Trần Thảo Nhi](modules/academic.md) |
| --- | --- | --- | --- |
| Người dùng | — | — | [UC-001, UC-002, UC-003, UC-004](modules/academic.md#uc1) |
| Phòng Giáo vụ | [UC-038, UC-055, UC-056](modules/assessment.md#uc2) | [UC-010, UC-058](modules/registration.md#uc2) | [UC-005, UC-006, UC-007, UC-008, UC-009, UC-011, UC-057, UC-059, UC-060, UC-068](modules/academic.md#uc2) |
| Giảng viên phụ trách lớp | [UC-028, UC-029, UC-030, UC-064](modules/assessment.md#uc3) | [UC-018, UC-024, UC-025, UC-026, UC-027, UC-052, UC-063, UC-065, UC-066](modules/registration.md#uc3) | [UC-019, UC-037, UC-043, UC-044, UC-053, UC-061, UC-062](modules/academic.md#uc3) |
| Giảng viên hướng dẫn | [UC-031, UC-035, UC-039, UC-040, UC-041, UC-048, UC-049](modules/assessment.md#uc4) | — | [UC-045, UC-046, UC-054](modules/academic.md#uc4) |
| Sinh viên | [UC-032, UC-033, UC-034, UC-036, UC-050, UC-051, UC-069](modules/assessment.md#uc5) | [UC-012, UC-013, UC-014](modules/registration.md#uc5) | [UC-020, UC-021, UC-042, UC-047, UC-070](modules/academic.md#uc5) |
| Trưởng nhóm | — | [UC-015, UC-016, UC-017, UC-022, UC-023, UC-067](modules/registration.md#uc6) | — |

### 12.3. Quan hệ và điểm mở rộng

- UC-033 và UC-034 bao gồm UC-051 vì cả hai luôn kiểm tra điều kiện nộp. UC-026 và UC-027 bao gồm UC-052 vì cả hai luôn kiểm tra tư cách và định mức của người được chọn.
- Tải bản nộp UC-049/UC-050 mở rộng lượt xem UC-031/UC-032 khi chọn một phiên bản có quyền tải. UC-035 mở rộng lượt xem UC-031 khi GVHD có quyền chọn phản hồi. UC-044/UC-046 mở rộng UC-053/UC-054 khi chọn xuất kết quả đã công bố.
- UC-038 và UC-056 là hai hành vi có điều kiện riêng sau khi kiểm tra bảng điểm tại UC-055. Tác nhân liên kết trực tiếp với thao tác họ thực hiện. Xét cuối đợt sử dụng UC-065 khi hồ sơ và quyết định đáp ứng mục 3.7 và 3.13.
- Mở đăng ký theo lịch trong UC-062 được mô tả như sự kiện của hệ thống, có kiểm tra độc lập với xác nhận đưa lớp vào hoạt động. Quyền kiểm tra, tải, đối chiếu hoặc ghi được mô tả theo cấp đối tượng, gồm lớp, nhóm, hồ sơ, phiên bản hoặc lần chốt tương ứng.

## 17. Ma trận truy vết

### 17.1. Yêu cầu, thiết kế và nghiệm thu

Mục 12 là ma trận chi tiết UC–tác nhân/Bảng–FR–BM/UI–BR–AT. Mỗi hàng dưới đây nối FR với nhóm thiết kế, dữ liệu và kiểm thử. Mục 18.2 liên kết trở lại 102 tình huống đặc tả. Với mã chưa có ở nguồn hình cũ, danh mục mục 12 là nguồn để cập nhật sơ đồ và dòng công việc.

| FR | UML và xử lý | Dữ liệu, ràng buộc trọng tâm | Nghiệm thu |
| --- | --- | --- | --- |
| FR01 | UML01, UML13–UML14, 16.1 | users, accounts. Phiên, mật khẩu tạm, tài khoản hoạt động. | AT01, AT17 |
| FR02 | UML01–UML02, UML12, 16.1–16.3 | semesters, courses, course_classes, class_students, class_lecturers, coordinator_assignments, student_groups, group_members, group_invitations, business_exceptions, audit_logs. FK danh mục, một người phụ trách hiện hành. | AT17–AT19 |
| FR03 | UML02, UML05–UML06, 16.2–16.4 | student_groups, group_members, group_invitations, class_students, business_exceptions, audit_logs. Duy nhất lượt hiện hành, đại diện, trạng thái lời mời. | AT02–AT03, AT18–AT19 |
| FR04 | UML02, UML06, 16.4–16.5 | topics, topic_approvals. Đề tài cùng lớp, chủ sở hữu và hạn mức. | AT04–AT05, AT13, AT20 |
| FR05 | UML02, UML04, UML06, UML10, 16.4 | projects, registrations, student_groups. Bản sao lần gửi và khóa thành viên. | AT03–AT05, AT13, AT20 |
| FR06 | UML02, UML04, UML06, UML10, 16.5 | registrations, review_decisions, registration_extensions, topic_approvals, business_exceptions. Hạn theo quyết định và khả năng xét điều kiện cuối đợt. | AT04–AT05, AT20, AT22 |
| FR07 | UML02, UML07, UML10, 16.6–16.7 | class_lecturers, supervisor_assignments, projects, business_exceptions, audit_logs. Tải, tư cách và phân công hiệu lực. | AT06, AT07, AT18, AT21 |
| FR08 | UML03, UML08, UML11, 16.6–16.7 | milestones, milestone_extensions, course_classes, business_exceptions, audit_logs. Thứ tự và phạm vi lịch hiệu lực. | AT07, AT13 |
| FR09 | UML03, UML08, UML11, 16.8 | submissions, milestones, request_deduplications. Phiên bản đúng mốc, lịch và tệp cùng thành công. | AT07–AT09, AT13–AT14 |
| FR10 | UML03, UML08, 16.8 | feedbacks, submissions, supervisor_assignments. Quyền trên phiên bản và phân công. | AT21 |
| FR11 | UML03–UML04, UML09, UML11, 16.9–16.10 | rubric_criteria, grade_sheets, grade_items, grade_finalizations, grade_finalization_items, grade_returns. Khóa căn cứ chấm, đủ cặp và lần công bố. | AT06, AT09–AT13, AT18, AT23 |
| FR12 | UML01, UML12–UML13, 16.12 | Danh sách lớp, hồ sơ, lịch sử phân công, lượt nộp và lần chốt đã công bố. Lọc theo quyền dữ liệu. | AT12–AT13, AT15, AT20–AT21 |
| FR13 | UML02, UML04, UML10, 16.2 | course_classes, class_students, class_lecturers, rubric_criteria, milestones, business_exceptions, audit_logs. Cấu hình và khóa lúc mở. | AT18 |
| FR14 | UML02, UML06, UML10–UML11, 16.2, 16.5, 16.7 | course_classes, audit_logs, business_exceptions, registration_extensions, milestone_extensions. Lịch trước/sau, hạn áp dụng, phạm vi và lịch sử. | AT07, AT18, AT20 |
| FR15 | UML02, UML04, UML10–UML11, 16.2, 16.5–16.7, 16.11 | project_closures, class_students, course_classes, supervisor_assignments, business_exceptions. Điều kiện nguồn, đối chiếu đủ và đóng quyền ghi. | AT20, AT22 |

<a id="nfr"></a>

### 17.2. Yêu cầu chất lượng

| NFR | Thiết kế | Kiểm chứng |
| --- | --- | --- |
| NFR01 | 8.2, 14.3, 16.1 và 16.12 | AT13, AT17, kiểm tra cơ chế bảo vệ yêu cầu ghi khi kiến trúc được chốt |
| NFR02 | 8.2, 14.3, 16.8 và 16.12 | AT08, AT13–AT14 |
| NFR03 | 14.5, 16.2–16.11 | AT02, AT05–AT07, AT09, AT12, AT14, AT18–AT22 |
| NFR04 | 11, 14.5, 15 | Kiểm tra bộ dữ liệu 10 lớp, 500 Sinh viên, 100 nhóm và đủ năng lực hướng dẫn. Đo đọc 20 phiên đồng thời, trang 20 dòng, theo tải và chỉ tiêu được xác nhận. |
| NFR05 | 15 | Kiểm tra giao diện tiếng Việt, nhãn, bàn phím, kích thước và trạng thái lỗi/rỗng |
| NFR06 | 8.2, 19 | AT16 |
| NFR07 | 8.2, 19 | AT01 và rà hướng dẫn chạy, quản lý phiên bản lược đồ |
| NFR08 | 14.3–14.5, 16 | Rà lịch sử trên AT04, AT06–AT07, AT12, AT18–AT20 và AT22 |

## Đối chiếu thay đổi tác nhân và quan hệ UC

- **Bao phủ và phân rã Use Case.** Mỗi dòng công việc tại Chương II có ít nhất một Use Case tương ứng. Có thể phân rã một công việc thành nhiều Use Case khi từng phần có ý nghĩa đối chiếu. Dùng `«include»` cho hành vi bắt buộc được dùng lại và `«extend»` cho hành vi mở rộng có điều kiện rõ ràng. Nối tác nhân với Use Case mà họ trực tiếp tham gia theo mô hình. Các bước kiểm tra nội bộ có thể xuất hiện qua quan hệ bao gồm hoặc trong đặc tả của Use Case. Mỗi Use Case có tên tiếng Việt, mã định danh và căn cứ truy vết đến FR cùng dòng công việc và giao diện liên quan. Lưu nguồn PlantUML và ảnh PNG tương ứng cho UC1–UC6.
- **Bảo toàn mã khi chuyển quyền.** Giữ mã Use Case khi chức năng chỉ đổi tác nhân. Chuyển `UC-038` (Công bố kết quả đồ án, FR11) từ UC3 sang UC2, đối chiếu Bảng 4. Giữ `UC-037` (bộ tiêu chí đánh giá của lớp) trong UC3 và cập nhật nghiệp vụ. Chuyển `UC-033` (Nộp phiên bản báo cáo tiến độ), `UC-034` (Nộp phiên bản báo cáo cuối kỳ) và `UC-051` (Kiểm tra quyền và điều kiện nộp báo cáo) từ UC6 sang UC5, truy vết FR09 và Bảng 7. Bảng 8 và UC6 mô tả nghiệp vụ riêng của Trưởng nhóm, tránh lặp quyền nộp đã có từ vai trò Sinh viên.
- **Phạm vi cập nhật đặc tả tiếp theo.** Rà Bảng 3 và UC1 với quyền dùng chung. Đối chiếu điều phối nguồn lực, ngoại lệ quản lý lớp, thay Trưởng nhóm đặc biệt, công bố và kết thúc lớp với Bảng 4 và UC2. Đối chiếu đưa lớp vào hoạt động, cấu hình lịch, phân công, cảnh báo lẻ nhóm, xét duyệt thông thường và cuối đợt, gia hạn gửi lại, gia hạn nộp theo lớp và nhóm, xác nhận chưa tham gia với Bảng 5 và UC3. Đối chiếu hướng dẫn, chấm, chốt lại và tra cứu lịch sử với Bảng 6 và UC4. Đối chiếu phản hồi lời mời, rời nhóm, xem tiêu chí trước đăng ký và nộp bài với Bảng 7 và UC5. Đối chiếu lời mời, chuyển vai trò, loại thành viên, giải tán và đăng ký với Bảng 8 và UC6. Tổng hợp BR tại Bảng 9 và áp dụng liên kết FR của `UC-048` theo mục 12.
- **Truy vết nhánh đăng ký.** Đối chiếu Bảng 5 và UC3 với cảnh báo lẻ nhóm, kết quả xét duyệt cuối đợt và quyền gia hạn. Đối chiếu Bảng 4 và UC2 với điều chỉnh kế hoạch ngoại lệ, Bảng 7 và UC5 với quyền theo dõi hồ sơ trong phạm vi đã cấp, Bảng 8 và UC6 với gửi lần đầu và gửi lại. Khi đồng bộ sơ đồ, áp dụng mô hình mục 13 và cập nhật sơ đồ trạng thái với chuyển Đã gửi đăng ký → Không hoàn thành có điều kiện. Sơ đồ hoạt động và tuần tự thể hiện điều kiện chặn theo sĩ số của nhóm, cảnh báo theo số Sinh viên còn lại và các nhánh xét duyệt.
