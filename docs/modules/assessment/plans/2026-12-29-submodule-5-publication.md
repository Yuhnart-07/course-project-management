# M1 Assessment · Thiết kế và kế hoạch triển khai Sub-module 5 (`publication`)

**Phiên bản 1.1 · 30/12/2026 · Đã chốt sâu 3 điểm mở qua đối chiếu thực tế hệ thống đại học (`P1`–`P6`)**

Bản 1.1 cập nhật từ bản nháp 1.0 (chưa triển khai) sau khi khảo sát sâu thêm thông lệ tại các trường đại học cho 3 điểm mở: (1) ngưỡng cảnh báo chênh lệch điểm nhóm theo quy chế chấm đồ án **PTIT, HCMUT, HUST, UIT** và moderation đồ án nhóm tại **Manchester, Westminster** (`>= 2,00` điểm / 20% thang 10); (2) tách bạch trách nhiệm **SIS (PeopleSoft, Banner) vs LMS (Canvas, Moodle)** và quyền truy cập tệp bài nộp theo FERPA/quy trình Đào tạo VN (Phòng Giáo vụ đối chiếu siêu dữ liệu bằng chứng, không tải tệp nhị phân thường quy); và (3) bộ chỉ tiêu thống kê mô tả **Gradescope Assignment Statistics / Canvas New Analytics / Moodle Gradebook** (bổ sung **`medianTotal`** vào `PublishedSummary.aggregates` thành bộ 7 chỉ tiêu thang 10, tính chính xác bằng `BigDecimal`).

Bản 1.1 hoàn tất Giai đoạn 01–11 theo quy trình 17 giai đoạn và dừng trình duyệt tại Giai đoạn 12.

**Mục tiêu** — Hoàn thiện sub-module cuối cùng (**5/5**) của Module 1 (`assessment`): nhóm chức năng **Kiểm tra, trả lại trước công bố và công bố bảng điểm** trên `UI10` dành cho Phòng Giáo vụ (`UC-055`, `UC-056`, `UC-038` · `FR11`, `BM11.3`, `BM11.4`) cùng hợp đồng công khai **`PublishedResultQuery`** phục vụ M3 (`UC-042`, `UC-044`, `UC-046`, `UC-053`, `UC-054`, `UC-068` · `FR11`–`FR12`, `BM11.5`, `BM12`).

**Căn cứ** — [Yêu cầu M1 (mục 5.x)](../REQUIREMENTS.md) · [Phân công 5.0](../../../../REQUIREMENTS.md) · [UC M1](../../../business/modules/assessment.md) · [UC M3](../../../business/modules/academic.md) · [Quyền §3.3 & §3.14](../../../business/01-ACTORS_AND_PERMISSIONS.md) · [Quy tắc & BR](../../../business/02-BUSINESS_RULES.md) · [FR & BM11.3–5, BM12](../../../business/03-FUNCTIONAL_REQUIREMENTS.md) · [Trạng thái §3.13](../../../business/05-STATE_MACHINES.md) · [Luồng §3.11–3.12, §3.16](../../../business/06-BUSINESS_FLOWS.md) · [Ngoại lệ §3.17](../../../business/07-BUSINESS_EXCEPTIONS.md) · [Hợp đồng M1](../../../contracts/ASSESSMENT_CONTRACTS.md) · [Giao dịch §16.10, §16.12 & luồng 9](../../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [CSDL V012–V014](../../../database/DATABASE.md) · [Giao diện UI10](../../../guides/FRONTEND_GUIDE.md) · [Base UI 1.0](../../../../design-system/MASTER.md) · [Nghiệm thu M1](../../../testing/assessment.md) · [Nghiệm thu M3](../../../testing/academic.md).

**Công nghệ** — Java 17, Spring Boot 4.2.0, Spring MVC, Spring Security, Thymeleaf, Tailwind CSS 4.3.5, JavaScript thuần, JDBC trong cùng giao dịch PostgreSQL 18.7, Maven Wrapper và Testcontainers.

---

## 1. Phạm vi xin phê duyệt và các quyết định thiết kế (`P1`–`P6`)

### 1.1. Phạm vi triển khai Sub-module 5

| Thành phần | Mã / Tên | Tác nhân / Bên dùng | Căn cứ BR & AT | Phạm vi thực hiện |
| --- | --- | --- | --- | --- |
| Use Case | `UC-055` Kiểm tra bảng điểm đã chốt | Phòng Giáo vụ (`ADMIN`) | `BR17`, `AT12.2`, `AT12.5` | Hàng chờ & lịch sử công bố/trả lại toàn hệ thống (`/publications`) và trang đối chiếu chi tiết lần chốt (`/projects/{projectId}/publication`): lớp, hồ sơ, danh sách khóa, điểm, trọng số, công thức `HALF_UP`, bài chấm khóa (siêu dữ liệu), kiểm tra toàn vẹn, dấu hiệu bất thường và đối chiếu chênh lệch sau trả lại; tuyệt đối không truy cập `grade_items`. |
| Use Case | `UC-056` Trả lại bảng điểm trước công bố | Phòng Giáo vụ (`ADMIN`) | `BR17`, `BR20`, `AT12.3–5`, `AT12.8–10` | Kiểm tra quyền `ADMIN`, lý do bắt buộc `1..2.000` ký tự, khớp đúng `current_finalization_id` và phiên bản dưới khóa; chèn `grade_returns`, đưa `grade_sheets` về `DRAFT` (giữ bài khóa, phân công, `grade_items`), gọi `ProjectCommand.recordGradeReturn` (`GRADED → GRADING`), ghi dedup `RETURN_GRADE` và `AuditLogWriter`. |
| Use Case | `UC-038` Công bố kết quả đồ án | Phòng Giáo vụ (`ADMIN`) | `BR17`, `BR20`, `BR24`, `AT12.1`, `AT12.6–10` | Kiểm tra quyền `ADMIN`, từ chối công bố một phần/từng sinh viên, đối chiếu toàn vẹn `grade_finalization_items` và lần chốt hiện hành dưới khóa; cập nhật `grade_sheets` sang `PUBLISHED` (`published_finalization_id`, `published_at`, `published_by`), gọi `ProjectCommand.completeAfterPublication` (`GRADED → COMPLETED`, kết thúc phân công và giải phóng tải), ghi dedup `PUBLISH_GRADE` và `AuditLogWriter`. |
| Hợp đồng M1 | `PublishedResultQuery` | Nhi (M3 · `UC-042`, `UC-044`, `UC-046`, `UC-053`, `UC-054`, `UC-068`) | §3.3, §3.14, §3.16, `AT12`, `AT13.2`, `AT15`, `AT21.1` | Cài đặt đầy đủ 4 phương thức: `getPersonalResult`, `searchPublishedResults`, `getPublishedResultsForExport` (chặn `ADMIN`/`STUDENT`), `getPublishedResultSummary` (chỉ từ `published_finalization_id`, không N+1). |
| Giao diện | `UI10` phần kiểm tra, trả lại & công bố (`/publications`, `/projects/{projectId}/publication`) | Phòng Giáo vụ (`ADMIN`) | `FR11`, `BM11.3–4`, `NFR05` | Mẫu `List` cho hàng chờ & lịch sử toàn hệ thống; mẫu `Review` cho kiểm tra chi tiết, tách rõ biểu mẫu Trả lại (kèm lý do & bộ đếm) với Công bố toàn bảng có `confirm-dialog`, cảnh báo bất biến sau công bố. |

**Ngoài phạm vi Sub-module 5**: Các trang UI tra cứu kết quả lớp/đồ án, xuất tệp CSV và trang xem điểm cá nhân của Sinh viên (`UC-042`, `UC-044`, `UC-046`, `UC-053`, `UC-054`, `UC-068` — thuộc M3 Trần Thảo Nhi dùng `PublishedResultQuery`); quy đổi điểm chữ, GPA, kết luận Đạt/Trượt, phúc khảo hay sửa điểm sau công bố (§3.11, §3.17, `AT12.10`); sửa `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration` hay vùng dùng chung.

### 1.2. Sáu quyết định thiết kế sau đối chiếu thực tế hệ thống đại học (`P1`–`P6`)

| Mã | Vấn đề thiết kế | Thực tế tại các hệ thống đại học (Banner / PeopleSoft / EUCLID / PTIT–HCMUT–UIT) | Phương án đề xuất áp dụng cho Đề tài 33 |
| --- | --- | --- | --- |
| **P1** | Danh mục kiểm tra toàn vẹn, ngưỡng cảnh báo chênh lệch điểm & quyền xem bài chấm trên `UC-055` (`§3.12 mục 3`) | **1) Kiểm tra cấu trúc vs bất thường**: **Banner FGE / PeopleSoft Grade Roster** tách lỗi cấu trúc bắt buộc (thiếu điểm, ngoài thang, sinh viên rút môn sau khóa) làm điều kiện chặn `Post`, còn các bất thường chuyên môn chuyển báo cáo cảnh báo cho Hội đồng / Phòng Đào tạo (**EUCLID Exam Board**, **Phòng ĐT PTIT/HCMUT/UIT**).<br>**2) Ngưỡng chênh lệch điểm**: Quy chế đồ án/khóa luận đại học VN (**PTIT, HCMUT, HUST, UIT, ĐH Đà Nẵng, ĐH Luật HN**) lấy ngưỡng phổ biến **`>= 2,00` điểm** (20% thang 10) để kích hoạt xem xét lại; tương tự khung đồ án nhóm UK (**Manchester, Westminster**) cho phép phân hóa đóng góp cá nhân tối đa khoảng 15%–20% trước khi yêu cầu xác minh (ngưỡng chặt 10% chỉ dùng cho chấm đôi bài thi cá nhân).<br>**3) Tách bạch SIS vs LMS về tệp bài làm**: Trong kiến trúc đại học (**PeopleSoft/Banner vs Canvas/Moodle** và quy định FERPA), SIS của Phòng Đào tạo là *system of record* quản lý danh sách, bảng điểm và dấu vết kiểm toán — **không** tải tệp bài làm/mã nguồn trong luồng kiểm tra thường quy (tệp nằm ở LMS cho giảng viên/sinh viên; chỉ thanh tra/khiếu nại chính thức mới đối chiếu hồ sơ bài làm với Khoa theo quy trình ngoài hệ thống). | Tách rõ **2 lớp kiểm tra** trên `UC-055`:<br>**(a) 6 kiểm tra toàn vẹn bắt buộc (blocking — chặn công bố nếu lỗi)**: (1) Lớp `ACTIVE`, hồ sơ `GRADED`, bảng `FINALIZED`, phân công hiện hành khớp `grading_assignment_id` & `finalization.assignment_id`; (2) `current_finalization_id` tồn tại, thuộc đúng bảng và chưa có `grade_returns`; (3) Danh sách thành viên khóa (`> 0`) và bộ tiêu chí khóa hợp lệ (`PROGRESS`, `PRODUCT`, `REPORT`, mỗi trọng số `> 0`, tổng 100%); (4) `grade_finalization_items` đủ đúng mọi cặp `lockedMembers × lockedRubric` (không thiếu, thừa, trùng); (5) Mọi điểm `[0, 10]` tối đa 2 chữ số thập phân & `weight_percent` khớp rubric khóa; (6) Phiên bản cuối kỳ khóa tồn tại đúng mốc `FINAL` của lớp với `submitted_at <= final_effective_closes_at < grading_started_at`.<br>**(b) 6 dấu hiệu bất thường cảnh báo (advisory — không tự chặn công bố)**: (1) `INTRA_GROUP_SPREAD`: chênh lệch điểm tổng giữa thành viên cao nhất và thấp nhất cùng nhóm **`>= 2,00`** điểm (kèm chi tiết `max − min` và hai sinh viên biên; tránh báo động giả cho phân hóa đóng góp bình thường 0,5–1,5 điểm nhưng bắt đúng trường hợp lệch mạnh); (2) `EXTREME_SCORE`: có điểm thành phần/tổng bằng biên `0,00` hoặc `10,00`; (3) `UNIFORM_SCORES`: mọi ô điểm bằng nhau tuyệt đối trên nhóm `>= 2` sinh viên; (4) `LATE_FINAL_SUBMISSION`: bài cuối kỳ khóa mang cờ `is_late = true` (chỉ nhắc, không trừ điểm theo §3.10); (5) `OUT_OF_SCOPE_LOCKED_MEMBER`: thành viên khóa có `inScope = false` (biến động học vụ sau khóa theo §3.17); (6) `HANDOVER_OR_RETURN_HISTORY` / `UNCHANGED_AFTER_RETURN`: có nhiều tác giả `entered_by` (thay GVHD lúc chấm) hoặc từng bị trả lại (kèm bảng diff điểm, nhắc riêng nếu chốt lại mà không đổi bất kỳ ô điểm nào).<br>**Về bài chấm**: bám sát tách bạch SIS–LMS và đúng §3.3/`UC-049`–`UC-050`, Phòng Giáo vụ xem **siêu dữ liệu đầy đủ** bản cuối kỳ khóa qua `SubmissionReadDao` (`vN`, thời điểm nộp, giờ đóng, phân loại, người nộp, tên tệp, định dạng, dung lượng, SHA-256 rút gọn, mô tả, kho mã) mà **không** mở nút tải tệp nhị phân. |
| **P2** | Bảo vệ tuyệt đối không rò rỉ điểm nháp cho Phòng Giáo vụ (`§3.3`, `AT12.2`) | **PeopleSoft / Banner** chỉ lộ bảng điểm cho Registrar khi chuyển sang *Ready for Review* (*Finalized*); khi trả lại *Not Reviewed / In Progress*, Registrar chỉ thấy lịch sử biên bản trả và lần nộp trước, không thấy điểm giảng viên đang sửa dở. | **Ranh giới vật lý ở tầng persistence**: toàn bộ gói `assessment/publication` **không có bất kỳ câu SQL hay tham chiếu nào tới bảng `grade_items`**.<br>- Nếu bảng điểm chưa tồn tại hoặc ở `DRAFT` chưa từng có lần chốt nào (vd. `L05/Nhóm 4`): `GET /projects/{projectId}/publication` trả `409 INVALID_STATE` (từ chối xem chi tiết nháp theo `AT12.2`).<br>- Nếu bảng điểm ở `DRAFT` nhưng đã có lần chốt cũ bị trả lại (vd. `L05/Nhóm 5`): trang hiển thị trạng thái *"Đang chấm lại (Nháp — chờ GVHD chốt lại)"* và **chỉ** hiển thị các lần chốt cũ bất biến (`grade_finalizations` + `grade_returns`), không có nút trả/công bố và không chạm `grade_items`.<br>- Trang hàng chờ `/publications` chỉ liệt kê bảng `FINALIZED`, `PUBLISHED` và `DRAFT` đã có `grade_finalizations` (tab *Đã trả lại*). |
| **P3** | Thứ tự khóa, xử lý đồng thời và phân biệt lỗi trả lại / công bố (`§3.12`, `§3.18`, `§16.10`, luồng 9, `AT12.3–10`) | **Banner / PeopleSoft** khóa phiên bản roster + chứng từ trình điểm theo `finalization_id` cụ thể để tránh cuộc đua giữa *Return* và *Post*, hoặc bấm duyệt nhầm trên bản cũ sau khi giảng viên đã nộp bản đính chính mới. | Dùng chung thứ tự khóa của luồng 8–9: `ClassState (ACTIVE)` → `ProjectQuery` & `AssignmentQuery` → `grade_sheets FOR UPDATE` → `pg_advisory_xact_lock` theo `(actorId, operation, requestKey)` (`RETURN_GRADE` / `PUBLISH_GRADE`).<br>**Phân biệt chính xác mã lỗi dưới khóa**:<br>- Lớp không `ACTIVE` hoặc chưa có `grade_sheets` → `INVALID_STATE`.<br>- `sheet.status == PUBLISHED`: khớp `expectedSheetVersion` → `INVALID_STATE` (`AT12.10` cấm trả/công bố lại bảng đã công bố); khác `expectedSheetVersion` → `VERSION_CONFLICT` (`AT12.8` thua cuộc đua với lệnh công bố khác).<br>- `sheet.status == DRAFT`: khác `expectedSheetVersion` → `VERSION_CONFLICT` (`AT12.8` thua cuộc đua với lệnh trả lại); khớp `expectedSheetVersion` → `INVALID_STATE` (`AT12.6` cấm công bố/trả bảng `DRAFT`).<br>- `sheet.status == FINALIZED`: lệch `current_finalization_id` (`AT12.9`), lệch `expectedSheetVersion`, lệch `expectedProjectVersion`, hoặc lệch `assignmentId` → `VERSION_CONFLICT`; lần chốt đã có `grade_returns` → `INVALID_STATE`.<br>- Chống gửi lặp (`request_deduplications`): trùng khóa + trùng hash → trả biên nhận đã lưu (`replayed = true`); trùng khóa + khác hash → `DUPLICATE_REQUEST_CONFLICT`.<br>- Cấm công bố từng sinh viên (`AT12.6`): whitelist chặt tham số `POST /publish`, từ chối mọi tham số lạ như `studentId`/`studentIds`/`partial` với `400 VALIDATION_FAILED`. |
| **P4** | Ngữ nghĩa hợp đồng `PublishedResultQuery` & bộ chỉ tiêu thống kê (phục vụ M3 · `UC-042`, `UC-044`, `UC-046`, `UC-053`, `UC-054`, `UC-068`) | **1) Quyền & xuất dữ liệu**: **SIS / LMS Portal** tách biệt tuyệt đối quyền xem cá nhân của sinh viên, quyền tra cứu lớp và quyền xuất bảng điểm chính thức; giữ thứ tự sắp xếp tất định khi xuất nhiều trang để không sót hoặc trùng dòng.<br>**2) Thống kê mô tả lớp học phần**: **Gradescope Assignment Statistics**, **Canvas New Analytics** và **Moodle Gradebook** đều lấy bộ 4 chỉ số cốt lõi của điểm tổng kết gồm **Mean, Median, Min, Max** (trong đó **Median** giúp chống méo phân phối khi lớp có điểm biên 0/10, còn **Standard Deviation** chủ yếu hữu ích cho bài trắc nghiệm đông thí sinh chứ ít ý nghĩa khi lọc 1 GVHD chỉ vài nhóm) kết hợp **Rubric Breakdown** (điểm trung bình theo từng tiêu chí đánh giá). | **1) `getPersonalResult(projectId)`**: chỉ `UserType.STUDENT` (`enabled = true`) là thành viên chính thức (`GroupQuery.isOfficialMember`), vai trò khác hoặc sinh viên ngoài nhóm → `ACCESS_DENIED`. Nếu hồ sơ chưa `COMPLETED` / bảng chưa `PUBLISHED` (kể cả `NOT_COMPLETED`) → `Optional.empty()`. Khi đã công bố → đọc duy nhất `grade_finalization_items` của `published_finalization_id` và `student_id = actorId` (kể cả sinh viên khóa có `inScope = false` theo §3.17), tính tổng `BigDecimal HALF_UP` từ `weight_percent` của bản chốt.<br>**2) `searchPublishedResults(classId, filter, page)`**: `ADMIN`, GV phụ trách lớp hiện hành, hoặc GVHD có phạm vi hồ sơ trong lớp (gồm GVHD cuối cùng của hồ sơ `COMPLETED` theo §3.14; chặn `STUDENT` và GVHD đã bị thay → `ACCESS_DENIED`). Hoạt động cho cả lớp `ACTIVE` và `CLOSED`. `filter.status` chỉ chấp nhận rỗng/`PUBLISHED`/`COMPLETED` (từ chối `DRAFT`/`FINALIZED` hoặc mã lạ bằng `VALIDATION_FAILED`); `filter.assignmentId` phải nằm trong phạm vi được xem (ngoài phạm vi → `ACCESS_DENIED`). Whitelist `sortBy ∈ {studentCode, fullName, total, publishedAt, projectId}` với tie-breaker tất định `(studentCode ASC, projectId ASC, studentId ASC)`. Không N+1 (truy vấn gộp theo tập `projectIds` và `finalizationIds`).<br>**3) `getPublishedResultsForExport(classId, filter, page)`**: **chặn tuyệt đối `ADMIN` và `STUDENT`** bằng `ACCESS_DENIED` (đúng bảng quyền §3.3); chỉ cho `LECTURER` là GV phụ trách hiện hành hoặc GVHD có quyền đọc hồ sơ công bố trong lớp. Dùng chung chính xác bộ lọc và sắp xếp tất định với `searchPublishedResults`.<br>**4) `getPublishedResultSummary(classId, filter)`**: cùng quyền với `searchPublishedResults`; tính từ đúng tập dòng đã công bố: `projectCount`, `studentCount` và `aggregates` gồm **7 chỉ tiêu số học thang 10** theo chuẩn Gradescope/Canvas: `averageTotal`, `medianTotal` *(n lẻ lấy phần tử giữa; n chẵn lấy trung bình 2 phần tử giữa `HALF_UP` scale 2)*, `minTotal`, `maxTotal`, `averageProgress`, `averageProduct`, `averageReport` (`HALF_UP` scale 2; trả `Map.of()` khi `studentCount == 0`). Không tính điểm chữ/GPA/Đạt-Trượt (§3.11, §3.17). |
| **P5** | Thiết kế đường dẫn và giao diện `UI10` thuộc Huy | Tách không gian thẩm định/công bố của Phòng Giáo vụ khỏi không gian tra cứu/xuất bảng điểm của giảng viên và sinh viên để tránh lẫn đường dẫn và giảm rủi ro cấu hình quyền. | Đặt **2 điểm vào thuộc Huy**:<br>- `GET /publications` (Hàng chờ kiểm tra & lịch sử công bố/trả lại toàn hệ thống cho `ADMIN`, lọc `tab=pending|published|returned|all`, `classId`, `page`, `size`).<br>- `GET /projects/{projectId}/publication`, `POST /projects/{projectId}/publication/return`, `POST /projects/{projectId}/publication/publish` (Trang Review kiểm tra, trả lại & công bố cho `ADMIN`).<br>Không tranh chấp đường dẫn với M3 (`/results`, `/classes/{id}/results`, `/projects/{id}/result`) hay M1 (`/milestones`, `/submissions`, `/supervision`, `/grading`). |
| **P6** | Cổng phạm vi `PublicationProjectScope` và đăng ký bean không `@Primary` | Đồng nhất với pattern đã kiểm chứng ở Sub-module 2 (`SubmissionProjectScope`) và Sub-module 4 (`GradingProjectScope`) để chạy độc lập đầy đủ trên PostgreSQL 18.7 trước khi M2 hoàn thiện provider thật. | Định nghĩa cổng nội bộ `PublicationProjectScope` trong `assessment/publication/application/` cung cấp danh sách `ProjectEntry(projectId, classId, status, assignmentId)` đã lọc quyền theo lớp (kèm tùy chọn ánh xạ `StudentSummary` để tối ưu batch khi tích hợp, tự động fallback sang `GradingProjectScope` / `SubmissionProjectScope` + `GroupQuery.getLockedMembers` nếu chưa có bean riêng). `PublicationConfiguration` dùng `DeferredImportSelector` + `@ConditionalOnBean` + `RegisteredViaBeansOnly`, tuyệt đối không `@Primary`, không sửa `DevStubConfiguration`. |

---

## 2. Phân tích ảnh hưởng, hiện trạng CSDL và điểm nối liên module

| Thành phần | Hiện trạng trong repository | Ảnh hưởng và ràng buộc với Sub-module 5 |
| --- | --- | --- |
| **CSDL `V012`–`V014` & `V016`** | Đã có đủ bảng & ràng buộc: `grade_sheets` (`ck_grade_sheets_4`, `ck_grade_sheets_5`: `PUBLISHED` ↔ `published_finalization_id = current_finalization_id AND published_at IS NOT NULL AND published_by IS NOT NULL`, FK ghép `(id, published_finalization_id) → grade_finalizations(grade_sheet_id, id)`), `grade_finalizations`, `grade_finalization_items`, `grade_returns` (`PK finalization_id`, `ck_grade_returns_1`: `btrim(reason) <> ''`), `request_deduplications` (`UQ (actor_id, operation, idempotency_key)`), và chỉ mục `ix_grade_sheets_status`. | **Không cần migration `V017+`**, không sửa `V001`–`V016`. Ràng buộc `PK(finalization_id)` trên `grade_returns` và `ck_grade_sheets_4..5` sẽ được kiểm chứng trực tiếp trên PostgreSQL 18.7 Testcontainers trong cả luồng thường và luồng 2 giao dịch cạnh tranh. |
| **Dữ liệu seed `CPM01`** | `11_grades_and_publications.sql` đã có trọn bộ kịch bản: lớp `L05` (30/40/30: Nhóm 4 `GRADING` chưa chốt, Nhóm 5 `GRADING` đã bị trả lại lần 1, Nhóm 6 `GRADED` chốt lần 1, Nhóm 7 `GRADED` bị trả lần 1 & chốt lại lần 2, Nhóm 8 `COMPLETED` đã công bố) và lớp `L06` (`CLOSED`, 20/50/30: Nhóm 1–5 `COMPLETED` đã công bố, Nhóm 6 `NOT_COMPLETED`). | Viết `PublicationSeedIntegrationTest` đối chiếu trực tiếp trên `CPM01`: `ADMIN` kiểm tra `L05/Nhóm 6` & `L05/Nhóm 7` (chốt lại lần 2), bị chặn trên `L05/Nhóm 4` (nháp chưa chốt), chỉ thấy lịch sử trả trên `L05/Nhóm 5` (không thấy nháp), xem chỉ đọc `L05/Nhóm 8` & `L06/Nhóm 1–5`; `PublishedResultQuery` trả đúng điểm cá nhân, danh sách lớp `L05`/`L06`, tổng hợp `PublishedSummary`, quyền xuất CSV và `Optional.empty()` cho `L06/Nhóm 6` (`NOT_COMPLETED`). |
| **M1 · `grading`, `submission`, `feedback`, `milestone`** | 4 sub-module đã chốt (180/180 test đạt). `GradingPolicy` chứa các hàm thuần dùng lại được; `SubmissionReadDao` đọc siêu dữ liệu bản cuối kỳ đã khóa. | **Chỉ phụ thuộc 1 chiều** `publication → grading (GradingPolicy)` và `publication → submission (SubmissionReadDao)`. Không sửa mã nghiệp vụ của 4 sub-module đã chốt (chỉ đọc qua API/hàm thuần hiện có). Sau khi `UC-056` trả bảng điểm về `DRAFT`, khóa nộp bài trong `AssessmentMilestoneReadDao.findGradingLock` vẫn giữ nguyên vì hàng `grade_sheets` còn nguyên (`AT12.4` kiểm chứng thực tế liên sub-module!). |
| **M2 · `registration/contracts`** | `ProjectQuery`, `GroupQuery`, `AssignmentQuery`, `ProjectCommand` (`recordGradeReturn`, `completeAfterPublication`). Chưa có provider thật. | Gọi 100% qua interface công khai. Dùng `PublicationProjectScope` (với fallback `GradingProjectScope`/`SubmissionProjectScope`) cho truy vấn theo lớp. Fake M2 trong test tích hợp thực thi khóa `projects` + `supervisor_assignments` thật trên PostgreSQL (đóng `ended_at` khi `completeAfterPublication`, giữ nguyên phân công khi `recordGradeReturn`, kiểm tra `version` và trạng thái). |
| **M3 · `academic/contracts`** | `AccountQuery`, `ClassQuery`, `LecturerQuery`, `RubricQuery`, `AuditLogWriter`. Nhi là bên tiêu thụ `PublishedResultQuery`. | Cài đặt `PublishedResultQuery` bám sát từng dòng javadoc và `ASSESSMENT_CONTRACTS.md`. Kiểm chứng rollback toàn bộ khi `ProjectCommand` hoặc `AuditLogWriter` ném lỗi. |
| **Vùng dùng chung & Stub** | `config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`, `public-api.txt`, `DevStubConfiguration` giữ nguyên. | **Tuyệt đối không sửa** vùng dùng chung, hợp đồng công khai hay `DevStubConfiguration`. `ContractSurfaceTest` và `ProviderSelectionTest` phải giữ xanh 100%. |

---

## 3. Thiết kế kiến trúc chi tiết và luồng xử lý

### 3.1. Tầng miền nghiệp vụ (`assessment/publication/domain/`)

- **`PublicationPolicy`** (hàm thuần không phụ thuộc Spring/DB):
  - `validateReason(String raw)`: tái sử dụng chuẩn `GradingPolicy.normalizeReason(raw)` (bắt buộc không rỗng sau `trim()`, cấm `\0`, chuẩn hóa `\r\n`/`\r`→`\n`, tối đa `2.000` Unicode code points).
  - `validatePositiveId(Long id)`, `validateNonNegativeVersion(Integer version)`, `validateRequestKey(String raw)`: nhất quán với `GradingPolicy`.
  - `verifyFinalizationIntegrity(lockedMembers, lockedRubric, finalizationItems, lockedSubmission, finalEffectiveClosesAt, gradingStartedAt)`:
    - Trả `IntegrityReport(boolean passed, List<CheckItem> checks)` gồm đủ 6 kiểm tra toàn vẹn bắt buộc (`P1`).
    - Dùng chung cho cả màn hình `UC-055` (hiển thị chi tiết từng tiêu chí đạt/chưa đạt) và giao dịch `UC-038` (bắt buộc `passed == true`, nếu bất kỳ tiêu chí nào lỗi → `INVALID_STATE`).
  - `detectAnomalies(studentTotals, finalizationItems, lockedMembers, lockedSubmissionIsLate, finalizedBy, previousFinalizationItems, hasReturnHistory)`:
    - Trả `List<AnomalyFlag(AnomalyCode code, String title, String detail)>` gồm 6 chỉ báo cảnh báo (`P1`):
      1. `INTRA_GROUP_SPREAD` (`maxTotal - minTotal >= 2.00`, khi `lockedMembers.size() >= 2`).
      2. `EXTREME_SCORE` (có ô `score == 0.00 || score == 10.00` hoặc `total == 0.00 || total == 10.00`).
      3. `UNIFORM_SCORES` (`lockedMembers.size() >= 2` và tất cả ô trong `finalizationItems` có cùng giá trị `score`).
      4. `LATE_FINAL_SUBMISSION` (`lockedSubmissionIsLate == true`).
      5. `OUT_OF_SCOPE_LOCKED_MEMBER` (có thành viên trong `lockedMembers` với `!student.inScope()`).
      6. `HANDOVER_OR_RETURN_HISTORY` (có `enteredBy` khác `finalizedBy` hoặc có nhiều hơn 1 tác giả khác nhau) và `UNCHANGED_AFTER_RETURN` (khi có lần chốt bị trả trước đó và mọi cặp `(studentId, criterionId)` của lần chốt hiện hành có điểm bằng hệt lần chốt bị trả gần nhất).
  - `calculateTotalFromSnapshot(Map<CriterionCode, BigDecimal> scores, Map<CriterionCode, BigDecimal> weights)`: tính tổng bằng `BigDecimal` `Σ(score × weight) / 100` làm tròn `HALF_UP` 2 chữ số thập phân đúng 1 lần sau khi cộng (bảo đảm khớp 100% với `GradingPolicy.calculateWeightedTotal`).
  - `computePublishedSummary(List<PublishedRow> rows)`: tính `projectCount` (distinct `projectId`), `studentCount` (`rows.size()`), và 7 chỉ tiêu `aggregates` (`averageTotal`, `medianTotal`, `minTotal`, `maxTotal`, `averageProgress`, `averageProduct`, `averageReport`, `HALF_UP` scale 2 — trong đó `medianTotal` sắp xếp `total` tăng dần, lấy phần tử giữa nếu `n` lẻ hoặc `(a[n/2 - 1] + a[n/2]) / 2` làm tròn `HALF_UP` scale 2 nếu `n` chẵn; trả `Map.of()` nếu `rows.isEmpty()`).
  - `validatePublishedFilterStatus(@Nullable String status)`: cho phép `null`/blank/`"PUBLISHED"`/`"COMPLETED"`; mọi giá trị khác (gồm `"DRAFT"`, `"FINALIZED"`) → `VALIDATION_FAILED`.

### 3.2. Kiểm soát quyền (`PublicationAccess`)

Mọi phương thức đều gọi `CurrentUser.requireUserId()` và `AccountQuery.getAccount(actorId)` kiểm tra `enabled == true` (tài khoản bị khóa → `ACCESS_DENIED`):

1. **`requireAdmin()`** (dùng cho `UC-055`, `UC-056`, `UC-038` và `/publications`): bắt buộc `actor.userType() == UserType.ADMIN`. Mọi vai trò khác (`LECTURER` kể cả phụ trách/GVHD, `STUDENT`) → `ACCESS_DENIED`.
2. **`requireStudentPersonalReader(projectId)`** (dùng cho `PublishedResultQuery.getPersonalResult`): bắt buộc `actor.userType() == UserType.STUDENT` và `GroupQuery.isOfficialMember(projectId, actor.userId())`. Sai → `ACCESS_DENIED`.
3. **`requireClassPublishedReader(classId, scope)`** (dùng cho `searchPublishedResults` & `getPublishedResultSummary`):
   - Chặn `UserType.STUDENT` → `ACCESS_DENIED`.
   - Kiểm tra lớp tồn tại qua `ClassQuery.getClassInfo(classId)`.
   - Lấy danh sách hồ sơ thấy được `visibleProjectsInClass(classId, actor)` từ `PublicationProjectScope`.
   - Nếu `!monitorsClass(actor, classId)` (không phải `ADMIN` và không phải `isCurrentCoordinator(classId, actor.userId())`) và danh sách hồ sơ thấy được rỗng → `ACCESS_DENIED` (chặn GVHD không liên quan và GVHD đã bị thay!).
4. **`requireClassExportReader(classId, scope)`** (dùng cho `getPublishedResultsForExport`):
   - **Chặn tuyệt đối `UserType.ADMIN` và `UserType.STUDENT`** → `ACCESS_DENIED` (đúng bảng quyền §3.3).
   - Với `UserType.LECTURER`: gọi `ClassQuery.getClassInfo(classId)`; nếu là `isCurrentCoordinator(classId, actor.userId())` → xem toàn lớp; nếu không phải phụ trách lớp → chỉ được xuất khi có ít nhất 1 hồ sơ thấy được thuộc quyền GVHD hiện hành hoặc GVHD cuối cùng trong lớp đó (nếu rỗng → `ACCESS_DENIED`).

### 3.3. Hai giao dịch ghi nguyên tử (`PublicationReturnWriter`, `PublicationPublishWriter`, điều phối bởi `PublicationService`)

Áp dụng đúng mẫu `Service + Writer + ConcurrentPublicationRequest` (như `FeedbackService`/`GradingService`) để replay chống gửi lặp sạch sẽ không làm hỏng transaction hiện tại:

1. **`returnGradeSheet` (`UC-056`, `operation = 'RETURN_GRADE'`)**:
   - Bước ngoài giao dịch: `requireAdmin()` → kiểm tra định dạng `projectId`, `finalizationId`, `expectedProjectVersion`, `expectedSheetVersion`, `requestKey`, `reason` → tính `requestHash = PublicationFingerprint.forReturn(...)` → kiểm tra dedup sơ bộ (`RETURN_GRADE`): khớp hash → trả `ReturnReceipt(..., replayed = true)`; khác hash → `DUPLICATE_REQUEST_CONFLICT`.
   - Trong `@Transactional` (`PublicationReturnWriter`):
     1. `requireAdmin()` & đọc `ProjectContext project = projects.getProject(projectId)`.
     2. `ClassState classState = classes.getClassState(project.classId())` → phải `ACTIVE` (khác → `INVALID_STATE`).
     3. Khóa `grade_sheets` theo `projectId` (`FOR UPDATE`). Không có → `INVALID_STATE`.
     4. Khóa `pg_advisory_xact_lock` trên `(actorId, "RETURN_GRADE", requestKey)` → kiểm tra lại `request_deduplications` (nếu có → ném `ConcurrentPublicationRequest` để `PublicationService` replay sạch).
     5. Đối chiếu trạng thái & phiên bản theo quy tắc **`P3`**:
        - `PUBLISHED`: khớp `expectedSheetVersion` → `INVALID_STATE` (`AT12.10`); lệch → `VERSION_CONFLICT` (`AT12.8`).
        - `DRAFT`: lệch `expectedSheetVersion` → `VERSION_CONFLICT` (`AT12.8`); khớp → `INVALID_STATE`.
        - `FINALIZED`: kiểm tra `project.status() == GRADED` (`INVALID_STATE`); khớp `currentFinalizationId == finalizationId` (`AT12.9` → `VERSION_CONFLICT`), khớp `sheet.version() == expectedSheetVersion` và `project.version() == expectedProjectVersion` (`VERSION_CONFLICT`).
        - Kiểm tra `finalization` tồn tại đúng `sheet.id()` và chưa có bản ghi `grade_returns` (`INVALID_STATE`).
        - Kiểm tra phân công hiện hành còn hiệu lực khớp `sheet.gradingAssignmentId()` (`VERSION_CONFLICT` nếu phân công đã đổi).
     6. Ghi nguyên tử với `now = clock.now().truncatedTo(ChronoUnit.MICROS)`:
        - `repository.insertGradeReturn(finalizationId, actorId, now, normalizedReason)`
        - `repository.markSheetReturnedToDraft(sheet.id(), now)` (`status = 'DRAFT'`, `version = version + 1`, `current_finalization_id = NULL`, `finalized_at = NULL`)
        - `Transition tr = projectCommand.recordGradeReturn(new ProjectRef(projectId, expectedProjectVersion), new SheetRef(sheet.id(), expectedSheetVersion), finalizationId, normalizedReason)`
        - `repository.recordDeduplication(actorId, "RETURN_GRADE", requestKey, requestHash, finalizationId, now)`
        - `audit.record(new AuditEvent("RETURN_GRADE_SHEET", "GRADE_SHEET", sheet.id(), "FINALIZED", "DRAFT", normalizedReason, detailsJson))`
     7. Trả `ReturnReceipt(projectId, sheet.id(), finalizationId, finalization.sequenceNo(), sheet.version() + 1, tr.version(), normalizedReason, now, false)`.

2. **`publishGradeSheet` (`UC-038`, `operation = 'PUBLISH_GRADE'`)**:
   - Bước ngoài giao dịch: `requireAdmin()` → kiểm tra định dạng `projectId`, `finalizationId`, `expectedAssignmentId`, `expectedProjectVersion`, `expectedSheetVersion`, `requestKey` → tính `requestHash = PublicationFingerprint.forPublish(...)` → kiểm tra dedup sơ bộ (`PUBLISH_GRADE`): khớp hash → trả `PublicationReceipt(..., replayed = true)`; khác hash → `DUPLICATE_REQUEST_CONFLICT`.
   - Trong `@Transactional` (`PublicationPublishWriter`):
     1. `requireAdmin()` & đọc `ProjectContext project = projects.getProject(projectId)`.
     2. `ClassState classState = classes.getClassState(project.classId())` → phải `ACTIVE`.
     3. Khóa `grade_sheets` theo `projectId` (`FOR UPDATE`). Không có → `INVALID_STATE`.
     4. Khóa `pg_advisory_xact_lock` trên `(actorId, "PUBLISH_GRADE", requestKey)` → kiểm tra lại `request_deduplications`.
     5. Đối chiếu trạng thái & phiên bản theo quy tắc **`P3`**:
        - `PUBLISHED`: khớp `expectedSheetVersion` → `INVALID_STATE` (`AT12.10`); lệch → `VERSION_CONFLICT` (`AT12.8`).
        - `DRAFT`: lệch `expectedSheetVersion` → `VERSION_CONFLICT` (`AT12.8`); khớp → `INVALID_STATE` (`AT12.6`).
        - `FINALIZED`: kiểm tra `project.status() == GRADED` (`INVALID_STATE`); khớp `currentFinalizationId == finalizationId` (`AT12.9` → `VERSION_CONFLICT`), khớp `sheet.version() == expectedSheetVersion`, `project.version() == expectedProjectVersion` (`VERSION_CONFLICT`).
        - Kiểm tra `finalization` tồn tại đúng `sheet.id()` và chưa có bản ghi `grade_returns` (`INVALID_STATE`).
        - Kiểm tra phân công hiện hành tồn tại (`endedAt == null`), khớp `project.currentAssignmentId()`, `sheet.gradingAssignmentId()`, `finalization.assignmentId()`, và `expectedAssignmentId` (lệch → `VERSION_CONFLICT`).
        - Tải `lockedMembers = groups.getLockedMembers(projectId)`, `lockedRubric = GradingPolicy.validateLockedRubric(rubrics.getLockedRubric(project.classId()))`, `finalizationItems = repository.findFinalizationItemsByFinalizationIds(List.of(finalizationId))`, `lockedSub = submissionReadDao.version(project.classId(), projectId, sheet.finalSubmissionId())`, chạy `PublicationPolicy.verifyFinalizationIntegrity(...)` — nếu `!passed` → `INVALID_STATE`.
     6. Ghi nguyên tử với `now = clock.now().truncatedTo(ChronoUnit.MICROS)`:
        - `repository.markSheetPublished(sheet.id(), finalizationId, actorId, now)` (`status = 'PUBLISHED'`, `version = version + 1`, `published_finalization_id = finalizationId`, `published_at = now`, `published_by = actorId`)
        - `Transition tr = projectCommand.completeAfterPublication(new ProjectRef(projectId, expectedProjectVersion), new SheetRef(sheet.id(), expectedSheetVersion), finalizationId, expectedAssignmentId)`
        - `repository.recordDeduplication(actorId, "PUBLISH_GRADE", requestKey, requestHash, finalizationId, now)`
        - `audit.record(new AuditEvent("PUBLISH_GRADE_SHEET", "GRADE_SHEET", sheet.id(), "FINALIZED", "PUBLISHED", null, detailsJson))`
     7. Trả `PublicationReceipt(projectId, sheet.id(), finalizationId, finalization.sequenceNo(), sheet.version() + 1, tr.version(), expectedAssignmentId, lockedMembers.size(), now, false)`.

### 3.4. Truy vấn & xuất dữ liệu công bố (`PublishedResultQueryService`)

- Toàn bộ lớp chạy `@Transactional(readOnly = true)`, tuyệt đối không truy vấn bảng `grade_items`.
- `getPersonalResult(projectId)`:
  1. `var ctx = access.requireStudentPersonalReader(projectId)` (`STUDENT` + `isOfficialMember`).
  2. `ProjectContext project = projects.getProject(projectId)`. Nếu `project.status() != ProjectStatus.COMPLETED` → `Optional.empty()`.
  3. `Optional<SheetRow> sheet = repository.findSheetByProjectId(projectId)`. Nếu rỗng hoặc `status != PUBLISHED` hoặc `publishedFinalizationId == null` hoặc `publishedAt == null` → `Optional.empty()`.
  4. Tải đúng dòng `grade_finalization_items` cho `(publishedFinalizationId, actorId)` (1 truy vấn SQL) và ánh xạ `criterionId → CriterionCode` từ `rubrics.getLockedRubric(project.classId())`. Nếu thiếu tiêu chí → `INVALID_STATE`.
  5. Tính `total` bằng `PublicationPolicy.calculateTotalFromSnapshot(scores, weights)` và trả `Optional.of(new PersonalResult(...))`.
- `searchPublishedResults` / `getPublishedResultsForExport` / `getPublishedResultSummary`:
  - Dùng chung một phương thức nội bộ `loadFilteredPublishedRows(classId, actor, visibleEntries, filter)` để đảm bảo 100% đồng nhất tập dòng giữa tra cứu, tổng hợp và xuất CSV từng trang:
    1. Kiểm tra `PublicationPolicy.validatePublishedFilterStatus(filter == null ? null : filter.status())`.
    2. Nếu `filter != null && filter.assignmentId() != null`: xác minh `assignmentId` thuộc tập `visibleEntries` (không thuộc → `ACCESS_DENIED`), lọc `visibleEntries` theo `assignmentId`.
    3. Lọc các `projectId` đã `COMPLETED` và truy vấn gộp 1 câu SQL `findPublishedSheetsByProjectIds(projectIds)` (`WHERE project_id IN (:ids) AND status = 'PUBLISHED' AND published_finalization_id IS NOT NULL`).
    4. Truy vấn gộp 1 câu SQL `findFinalizationItemsByFinalizationIds(publishedFinalizationIds)`.
    5. Ánh xạ `criterionId → CriterionCode` bằng 1 lần gọi `rubrics.getLockedRubric(classId)` (khi có ít nhất 1 bảng công bố).
    6. Ánh xạ `studentId → (studentCode, fullName)` theo batch qua `PublicationProjectScope.resolveStudents(...)` (fallback `groups.getLockedMembers(projectId)` khi không cung cấp batch).
    7. Dựng danh sách `PublishedRow` cho từng `(sheet, studentId)`, tính `total` bằng `PublicationPolicy.calculateTotalFromSnapshot`.
  - Sắp xếp theo `PageRequest.validateSort(ALLOWED_SORTS)` (`studentCode`, `fullName`, `total`, `publishedAt`, `projectId`) kèm tie-breaker `(studentCode ASC, projectId ASC, studentId ASC)` rồi cắt trang `[offset, offset + size)` trả `new PageResult<>(slice, allRows.size())`.

---

## 4. Danh sách tệp sẽ tạo mới (tuân thủ `ARCHITECTURE_MAP.md`)

**Không sửa** bất kỳ tệp nào thuộc `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung (`config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`), `registration/`, `academic/` hay 4 sub-module đã chốt của M1!

### 4.1. Mã Java (`src/main/java/vn/edu/ptit/courseproject/assessment/publication/`)

```text
assessment/publication/
├── domain/
│   └── PublicationPolicy.java
├── application/
│   ├── PublicationAccess.java
│   ├── PublicationFingerprint.java
│   ├── PublicationProjectScope.java
│   ├── PublicationReturnWriter.java
│   ├── PublicationPublishWriter.java
│   ├── PublicationService.java
│   ├── PublicationViewService.java
│   ├── PublishedResultQueryService.java
│   └── dto/
│       ├── PublicationQueueItem.java
│       ├── PublicationQueueView.java
│       ├── PublicationDetailView.java
│       ├── ReturnReceipt.java
│       └── PublicationReceipt.java
├── infrastructure/
│   ├── PublicationConfiguration.java
│   └── persistence/
│       └── PublicationRepository.java
└── presentation/
    ├── PublicationController.java
    └── viewmodel/
        └── PublicationPage.java
```

### 4.2. Giao diện Thymeleaf & JavaScript

```text
src/main/resources/
├── templates/assessment/publication/
│   ├── list.html
│   ├── detail.html
│   └── fragments/
│       ├── verification-summary.html
│       ├── finalization-matrix.html
│       ├── publication-history.html
│       └── decision-forms.html
└── static/js/assessment/
    └── publication-form.js
```

### 4.3. Kiểm thử (`src/test/java/vn/edu/ptit/courseproject/assessment/publication/`)

```text
src/test/java/vn/edu/ptit/courseproject/assessment/publication/
├── PublicationTestDependencies.java          (top-level @TestConfiguration, dùng chung với PostgreSQL 18.7 Testcontainers)
├── PublicationTestSupport.java               (base class khởi tạo schema, fixture lớp/nhóm/rubric/bài nộp/bảng điểm + fake M2/M3 khóa thật)
├── PublicationPolicyTest.java                (K1 · unit test toàn vẹn 6 mục, 6 bất thường, tính tổng, tổng hợp PublishedSummary, lý do)
├── PublicationAccessTest.java                (K2 · unit test ma trận quyền ADMIN/Coordinator/GVHD/GVHD cuối/GVHD bị thay/Student/tài khoản khóa)
├── PublicationWorkflowIntegrationTest.java   (K3 · PostgreSQL 18.7: UC-055, UC-056, UC-038, AT12.1–7, AT12.9–10, rollback khi ProjectCommand/AuditLogWriter lỗi)
├── PublicationConcurrencyIntegrationTest.java(K4 · PostgreSQL 18.7: 2 giao dịch thật cạnh tranh publish+publish, publish+return, idempotent replay, DUPLICATE_REQUEST_CONFLICT, AT12.8–9)
├── PublishedResultQueryIntegrationTest.java  (K5 · PostgreSQL 18.7: getPersonalResult, searchPublishedResults, getPublishedResultsForExport, getPublishedResultSummary, AT13.2, AT15, AT21.1, pg_stat_statements không N+1)
├── PublicationSeedIntegrationTest.java       (K6 · PostgreSQL 18.7 trên dữ liệu seed CPM01 thật lớp L05 & L06)
└── PublicationWebMvcTest.java                (K7 · MockMvc: UI10 /publications & /projects/{id}/publication, CSRF, 403 trước 400, cấm công bố 1 SV, AT12.2 không lộ nháp, XSS escape, giữ reason khi 400, xóa dữ liệu khi mất quyền)
```

---

## 5. Kế hoạch công việc theo thứ tự thực thi (`T1`–`T7`)

| Công việc | Nội dung thực hiện | Phụ thuộc | Yêu cầu bao phủ |
| --- | --- | --- | --- |
| **T1 · Miền & persistence** | Tạo `PublicationPolicy`, `PublicationFingerprint`, `PublicationRepository` (tuyệt đối không truy vấn `grade_items`), các DTO nội bộ `application/dto/*`, `PublicationProjectScope`. | — | `5.1.3`, `5.2.1–2`, `5.3.1`, `5.4.1–2`, `5.5.4` |
| **T2 · Quyền & giao dịch ghi** | Tạo `PublicationAccess`, `PublicationReturnWriter`, `PublicationPublishWriter`, `PublicationService` (xử lý khóa, chống gửi lặp `RETURN_GRADE`/`PUBLISH_GRADE`, phân biệt `INVALID_STATE` vs `VERSION_CONFLICT`, gọi `ProjectCommand` & `AuditLogWriter`). | `T1` | `5.1.1–3`, `5.3.1–3`, `5.4.1–3` |
| **T3 · Hợp đồng `PublishedResultQuery` & dịch vụ xem `UI10`** | Tạo `PublishedResultQueryService` (4 phương thức chuẩn hợp đồng, batch không N+1) và `PublicationViewService` (hàng chờ `/publications`, trang kiểm tra `/projects/{projectId}/publication`, bảng diff lần chốt trước/sau, kiểm tra 6 tiêu chí + 6 bất thường). | `T1`, `T2` | `5.1.3`, `5.2.1–3`, `5.5.1–4` |
| **T4 · Cấu hình Spring & `UI10` MVC/Thymeleaf/JS** | Tạo `PublicationConfiguration` (`DeferredImportSelector`, `@ConditionalOnBean`, không `@Primary`), `PublicationController`, `PublicationPage`, các template `list.html`, `detail.html`, 4 fragment và `publication-form.js`. Chạy `npm run build:css` và `node --check`. | `T2`, `T3` | `5.1.1–3`, `5.2.1–3`, `5.3.1`, `5.4.1`, `5.6.1–3` |
| **T5 · Kiểm thử đơn vị & tích hợp quy trình/đồng thời** | Tạo `PublicationTestDependencies`, `PublicationTestSupport`, `PublicationPolicyTest`, `PublicationAccessTest`, `PublicationWorkflowIntegrationTest`, `PublicationConcurrencyIntegrationTest` (gồm kiểm chứng thực tế khóa nộp bài vẫn giữ sau trả lại `AT12.4` bằng `SubmissionWriter` / `AssessmentMilestoneReadDao`). | `T4` | `5.1`–`5.4` (`K1`–`K4`) |
| **T6 · Kiểm thử `PublishedResultQuery`, `CPM01` & `UI10` WebMvc** | Tạo `PublishedResultQueryIntegrationTest` (gồm đo `pg_stat_statements` không N+1), `PublicationSeedIntegrationTest` (lớp `L05` & `L06`), `PublicationWebMvcTest` (CSRF, 403 trước 400, AT12.2, AT12.6, XSS, giữ/xóa form). | `T5` | `5.1`–`5.6` (`K5`–`K7`) |
| **T7 · Kiểm chứng hồi quy toàn M1 & cập nhật tiến độ** | Chạy toàn bộ test Sub-module 5 + hồi quy toàn bộ M1 (`milestone`, `submission`, `feedback`, `grading`, `publication`) + `ContractSurfaceTest` + `ProviderSelectionTest` + `WebSecurityTest` + `DatabaseStartupTest`; kiểm tra `npm run build:css`, `node --check`, không có `@Primary` trong `src/main/`, đối chiếu rà soát Giai đoạn 16 và ghi nhật ký `MODULE1.md`. | `T6` | `5.6.2–3` (`K8`–`K10`) |

---

## 6. Bảng đối chiếu phủ yêu cầu (`5.x → Công việc → Kiểm chứng → AT`)

| Mã yêu cầu | Công việc | Nhóm kiểm chứng | Tình huống cụ thể & kết quả mong đợi | Mã AT liên quan |
| --- | --- | --- | --- | --- |
| `5.1.1` | `T2`, `T4` | `K2`, `K5`, `K7` | Chưa đăng nhập, tài khoản `enabled = false` (kể cả `ADMIN` hoặc GVHD cuối cùng bị khóa) bị từ chối ở mọi endpoint `UI10` và 4 hàm `PublishedResultQuery`; vai trò kiêm nhiệm xét độc lập. | `AT13`, `AT17` |
| `5.1.2` | `T2`, `T4` | `K2`, `K3`, `K7` | GV phụ trách lớp (kể cả kiêm GVHD), GVHD, Sinh viên gọi `/publications`, `/projects/{id}/publication`, `POST /return`, `POST /publish` đều nhận `403 ACCESS_DENIED` trước khi kiểm tra trường rỗng/lỗi. | `AT12.1`, `AT13` |
| `5.1.3` | `T1`, `T3`, `T4` | `K3`, `K6`, `K7` | `ADMIN` mở bảng `DRAFT` chưa chốt (`L05/Nhóm 4`) → `409 INVALID_STATE`; mở bảng `DRAFT` sau trả lại (`L05/Nhóm 5`) → chỉ thấy lịch sử lần chốt #1 + lý do trả, HTML không chứa bất kỳ điểm nháp mới sửa nào trong `grade_items`. | `AT12.2` |
| `5.2.1` | `T1`, `T3`, `T4` | `K1`, `K3`, `K6`, `K7` | `UC-055` hiển thị đủ lớp, hồ sơ, danh sách khóa (+ `inScope`), phân công, siêu dữ liệu bài cuối kỳ khóa (không có link tải nhị phân), trọng số khóa, ma trận điểm + người nhập + tổng `HALF_UP`. | `AT10.2–3`, `AT12`, `AT23.1` |
| `5.2.2` | `T1`, `T3`, `T4` | `K1`, `K3`, `K7` | Kiểm chứng từng tiêu chí trong 6 kiểm tra toàn vẹn bắt buộc và từng chỉ báo trong 6 dấu hiệu bất thường (`>= 2.00` vs `1.99`, biên `0`/`10`, đồng nhất, nộp trễ, `!inScope`, thay GVHD/chốt lại không đổi điểm); dấu hiệu bất thường không chặn công bố. | `AT12.5` |
| `5.2.3` | `T1`, `T3`, `T4` | `K3`, `K6`, `K7` | `GET /publications` trả đúng danh sách theo tab (`pending`, `published`, `returned`, `all`), lọc theo `classId`, đếm chính xác 3 thẻ thống kê, phân trang và không chứa bảng `DRAFT` chưa chốt. | `AT12` |
| `5.3.1` | `T1`, `T2`, `T4` | `K1`, `K3`, `K7` | Trả lại thiếu lý do, chỉ khoảng trắng, chứa `\0`, hoặc dài 2.001 code points → `400 VALIDATION_FAILED` (giữ trạng thái `FINALIZED`/`GRADED`); lý do đúng 2.000 code points hợp lệ. | `AT12.3` |
| `5.3.2` | `T2`, `T5` | `K3` | Trả lại thành công: chèn `grade_returns`, `grade_sheets` về `DRAFT` (`version + 1`, `current_finalization_id = NULL`, `finalized_at = NULL`, giữ bài khóa & phân công & `grade_items`), `projects` về `GRADING`, ghi dedup & `audit_logs`. Lỗi `ProjectCommand` hoặc `AuditLogWriter` → rollback toàn bộ (không còn hàng `grade_returns`). | `AT12.3` |
| `5.3.3` | `T2`, `T5` | `K3`, `K6` | Sau trả lại: thử nộp phiên bản mới / gia hạn → bị từ chối vì vẫn khóa chấm (`AT12.4`); GVHD sửa điểm và chốt lại tạo lần chốt #2, đối chiếu được điểm cũ vs mới (`AT12.5`); từ chối trả lại bảng `DRAFT`, `PUBLISHED` (`AT12.10`) hoặc dùng `finalizationId` cũ (`AT12.9`). | `AT12.4–5`, `AT12.9–10` |
| `5.4.1` | `T2`, `T4`, `T5` | `K3`, `K7` | Công bố bảng `DRAFT` → `INVALID_STATE`; gửi tham số `studentId` (công bố 1 SV) → `400 VALIDATION_FAILED` (`AT12.6`); công bố 1 nhóm đủ điều kiện thành công khi nhóm khác cùng lớp vẫn `IN_PROGRESS`/`GRADING` (`AT12.7`). | `AT12.6–7`, `AT12.10` |
| `5.4.2` | `T2`, `T5` | `K3` | Công bố thành công: `grade_sheets` sang `PUBLISHED` (`published_finalization_id = current_finalization_id`, `published_at`, `published_by`, `version + 1`), `projects` sang `COMPLETED`, kết thúc phân công hiện hành & giải phóng tải, ghi dedup & `audit_logs`. Lỗi `ProjectCommand` hoặc `AuditLogWriter` → rollback sạch. | `AT12.7`, `AT21.1` |
| `5.4.3` | `T2`, `T5` | `K4` | Hai luồng đồng thời trên PostgreSQL (2 `publish` cùng `finalizationId`; 1 `publish` + 1 `return` cùng `finalizationId` theo cả 2 thứ tự) → đúng 1 thành công, 1 nhận `VERSION_CONFLICT`, trạng thái 2 bảng + `grade_returns` + phân công + audit khớp 100%; gửi lặp trả replay, trùng khóa khác nội dung → `DUPLICATE_REQUEST_CONFLICT`; yêu cầu cũ sau chốt lại → `VERSION_CONFLICT`. | `AT12.8–9` |
| `5.5.1` | `T3`, `T6` | `K2`, `K5`, `K6` | `getPersonalResult`: SV thành viên chính thức nhận `Optional.empty()` trước công bố & khi `NOT_COMPLETED`, nhận đúng điểm cá nhân (không chứa điểm bạn cùng nhóm) sau công bố (kể cả thành viên khóa có `inScope = false`); SV khác nhóm / `ADMIN` / `LECTURER` → `ACCESS_DENIED`. | `AT13.2` |
| `5.5.2` | `T3`, `T6` | `K2`, `K5`, `K6` | `searchPublishedResults`: `ADMIN`, GV phụ trách, GVHD cuối cùng đọc đúng phạm vi (kể cả lớp `CLOSED` `L06`), chặn `STUDENT` & GVHD bị thay (`ACCESS_DENIED`), từ chối `status = DRAFT`/`FINALIZED`, kiểm tra `sortBy` whitelist, không lộ bảng chưa công bố, đo `pg_stat_statements` 2 vs 20 đồ án không tăng số SQL tuyến tính. | `AT12`, `AT13`, `AT21.1` |
| `5.5.3` | `T3`, `T6` | `K2`, `K5`, `K6` | `getPublishedResultsForExport`: chặn `ADMIN` và `STUDENT` và GVHD bị thay (`ACCESS_DENIED`); GV phụ trách & GVHD cuối cùng xuất đầy đủ nhiều trang không trùng/sót dòng với cùng bộ lọc và thứ tự tất định. | `AT15`, `AT21.1` |
| `5.5.4` | `T3`, `T6` | `K1`, `K5`, `K6` | `getPublishedResultSummary`: tính chính xác `projectCount`, `studentCount` và 7 chỉ tiêu `aggregates` (gồm cả `medianTotal` cho cả tập lẻ và tập chẵn, `HALF_UP` 2 chữ số) chỉ từ bản chốt công bố; trả `0 / 0 / {}` khi chưa có bảng công bố. | `AT12`, `AT21.1` |
| `5.6.1–3` | `T4`, `T6`, `T7` | `K7`–`K10` | Kiểm tra `UI10` CSRF, 403 trước 400, giữ `reason` khi 400 + cấp mới `requestKey`, xóa dữ liệu khi mất quyền, XSS `th:text`, `npm run build:css`, `node --check publication-form.js`, 0 `@Primary` trong `src/main/`, toàn bộ hồi quy M1 + `ContractSurfaceTest` + `ProviderSelectionTest` + `WebSecurityTest` đạt 100%. | `AT12`, `AT13`, `AT17` |

---

## 7. Rủi ro, biện pháp phòng ngừa và tiêu chí nghiệm thu

### 7.1. Rủi ro chính và cách kiểm soát

1. **Rò rỉ điểm nháp khi bảng điểm bị trả lại (`AT12.2`)**: Phòng ngừa bằng cách không có bất kỳ truy vấn `grade_items` nào trong `PublicationRepository`; mọi view và query của Sub-module 5 chỉ đọc `grade_finalizations`, `grade_finalization_items` và `grade_returns`.
2. **Mất đồng bộ trạng thái giữa `grade_sheets` và `projects` khi cạnh tranh `return` vs `publish` (`AT12.8`)**: Phòng ngừa bằng khóa bi quan `grade_sheets FOR UPDATE` + thứ tự khóa chuẩn (`ClassState` → `Project/Assignment` → `grade_sheets` → `advisory lock`) và kiểm thử 2 giao dịch thật song song trên PostgreSQL 18.7 (`CountDownLatch` / `CyclicBarrier`).
3. **Sai phân quyền xuất CSV (`§3.3` vs `AT15`)**: Dễ nhầm cấp quyền xuất CSV cho `ADMIN` vì `ADMIN` có quyền tra cứu toàn hệ thống. Phòng ngừa bằng phương thức riêng `requireClassExportReader` chặn cứng `UserType.ADMIN` và kiểm thử rõ ở cả `PublicationAccessTest` lẫn `PublishedResultQueryIntegrationTest`.
4. **Sót hoặc trùng dòng khi Nhi xuất CSV nhiều trang (`AT15`)**: Phòng ngừa bằng bộ so sánh tất định luôn kết thúc với `(studentCode ASC, projectId ASC, studentId ASC)` cho mọi tiêu chí `sortBy`.
5. **Trùng bean hoặc phá `ProviderSelectionTest` / `ContractSurfaceTest`**: Phòng ngừa bằng `PublicationConfiguration` dùng `DeferredImportSelector` + `@ConditionalOnBean`, tuyệt đối không `@Primary`, không đụng `contracts/`, `public-api.txt`, `DevStubConfiguration` và chạy lại đầy đủ 2 bộ test hợp đồng.

### 7.2. Lệnh kiểm chứng bắt buộc sau triển khai (Giai đoạn 15)

1. Build CSS & kiểm tra cú pháp JS:
   - `npm run build:css`
   - `node --check src/main/resources/static/js/assessment/publication-form.js`
2. Chạy toàn bộ bộ kiểm thử Sub-module 5 (PostgreSQL 18.7 Testcontainers + MockMvc):
   - `.\mvnw.cmd test "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=vn.edu.ptit.courseproject.assessment.publication.*Test"`
3. Hồi quy toàn bộ Module 1 (`milestone`, `submission`, `feedback`, `grading`, `publication`) cùng hợp đồng và nền tảng:
   - `.\mvnw.cmd test "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=vn.edu.ptit.courseproject.assessment.**.*Test,vn.edu.ptit.courseproject.contracts.*Test,vn.edu.ptit.courseproject.integration.DatabaseStartupTest,vn.edu.ptit.courseproject.integration.WebSecurityTest"`
4. Kiểm tra ranh giới & chất lượng mã nguồn:
   - Xác minh không có `@Primary` trong `src/main/java`.
   - Kiểm tra phạm vi tệp thay đổi chỉ nằm trong `assessment/` và `docs/modules/assessment/`.
   - Đối chiếu Giai đoạn 16 (yêu cầu `5.x` → kế hoạch → mã nguồn → bằng chứng test) và ghi nhật ký vào `docs/modules/assessment/MODULE1.md`.
