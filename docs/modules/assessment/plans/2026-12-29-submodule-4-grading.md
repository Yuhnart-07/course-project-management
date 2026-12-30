# M1 Assessment · Thiết kế và kế hoạch triển khai Sub-module 4 (`grading`)

**Phiên bản 1.0 · 29/12/2026 · Đã đối chiếu hệ thống đại học thực tế, đề xuất chốt phương án G1–G6**

Bản 1.0 áp dụng quy trình 17 giai đoạn (hoàn tất Giai đoạn 01–11, trình duyệt tại Giai đoạn 12), đối chiếu thực tế quy trình chấm điểm, lưu nháp, rà soát bàn giao và đối chiếu trả lại bảng điểm ở các hệ thống đại học (**Moodle Marking Workflow** tại Monash/Bath/Oxford Brookes/Lafayette, **Canvas SpeedGrader & Gradebook**, **Gradescope**, quy trình **Supervisor Handover & Moderation** tại Manchester/Northampton/Birmingham và **SIS Banner/PeopleSoft/Workday** tại Cornell/Boston Univ./UCalgary/Rochester/UC Davis) để chốt và tinh chỉnh `G1`–`G6` phù hợp chặt chẽ với `RULE_ver12`.

**Mục tiêu** — Hoàn thiện nhóm chức năng **Chấm điểm** trên `UI09` (`UC-039`, `UC-040`, `UC-041` · `FR11`, `BM11.2`) cùng hai hợp đồng công khai **`GradingQuery`** và **`GradingAssignmentCommand`** thuộc Module 1 (`assessment`): Giảng viên hướng dẫn bắt đầu chấm và khóa phiên bản cuối kỳ sau giờ đóng hiệu lực, nhập/lưu nháp điểm cá nhân theo ma trận Sinh viên × 3 tiêu chí, rà soát từng cặp điểm khi tiếp nhận bàn giao giữa giai đoạn chấm, tính tổng điểm chính xác theo trọng số đã khóa, chốt/chốt lại bảng điểm kèm lịch sử đối chiếu lần trả lại, đồng thời cung cấp trạng thái/thống kê chấm điểm và thao tác chuyển giao trách nhiệm chấm cho M2 và M3.

**Căn cứ** — [Yêu cầu M1 (mục 4.x)](../REQUIREMENTS.md) · [Phân công 5.0](../../../../REQUIREMENTS.md) · [UC M1](../../../business/modules/assessment.md) · [Quyền §3.3 & §3.14](../../../business/01-ACTORS_AND_PERMISSIONS.md) · [Quy tắc & BR](../../../business/02-BUSINESS_RULES.md) · [FR & BM11.2](../../../business/03-FUNCTIONAL_REQUIREMENTS.md) · [Trạng thái §3.13](../../../business/05-STATE_MACHINES.md) · [Luồng §3.9, §3.11–3.12](../../../business/06-BUSINESS_FLOWS.md) · [Ngoại lệ §3.17](../../../business/07-BUSINESS_EXCEPTIONS.md) · [Hợp đồng M1](../../../contracts/ASSESSMENT_CONTRACTS.md) · [Giao dịch §16.6, §16.9](../../../contracts/CROSS_MODULE_TRANSACTIONS.md) · [CSDL V012–V014](../../../database/DATABASE.md) · [Giao diện UI09](../../../guides/FRONTEND_GUIDE.md) · [Base UI 1.0](../../../../design-system/MASTER.md) · [Nghiệm thu M1](../../../testing/assessment.md).

**Công nghệ** — Java 17, Spring Boot 4.2.0, Spring MVC, Spring Security, Thymeleaf, Tailwind CSS 4.3.5, JavaScript thuần, JDBC/JPA trong cùng giao dịch PostgreSQL 18.7, Maven Wrapper và Testcontainers.

---

## 1. Phạm vi xin phê duyệt và các quyết định thiết kế (`G1`–`G6`)

### 1.1. Phạm vi triển khai Sub-module 4

| Thành phần | Mã / Tên | Tác nhân / Bên dùng | Căn cứ BR & AT | Phạm vi thực hiện |
| --- | --- | --- | --- | --- |
| Use Case | `UC-039` Bắt đầu chấm | Giảng viên hướng dẫn | `BR14–BR15`, `AT06.2`, `AT09.3–4` | Kiểm tra đóng cuối kỳ hiệu lực, rubric khóa, danh sách thành viên khóa; chọn và khóa bản cuối kỳ mới nhất, tạo bảng `DRAFT`, gọi `ProjectCommand.beginGrading`, ghi nhật ký; mở lại trả cùng bảng. |
| Use Case | `UC-040` Nhập và lưu nháp điểm | Giảng viên hướng dẫn | `BR09`, `BR16–BR17`, `AT06.3`, `AT06.7–8`, `AT11` | Nhập điểm cá nhân theo cặp Sinh viên–tiêu chí và ghi chú tùy chọn, lưu nháp từng phần, kiểm tra `version` và phân công, cơ chế xác nhận giữ nguyên vs điều chỉnh khi `review_required = true`. |
| Use Case | `UC-041` Chốt hoặc chốt lại bảng điểm | Giảng viên hướng dẫn | `BR16–BR17`, `BR20`, `AT06.3`, `AT06.7–9`, `AT10.2–3`, `AT11.1–2`, `AT12.5`, `AT23.1` | Kiểm tra đủ đúng ma trận cặp và dấu rà soát hiện hành, tính tổng `BigDecimal` làm tròn `HALF_UP`, lưu bản chốt bất biến, cập nhật `grade_sheets` sang `FINALIZED`, gọi `ProjectCommand.recordGradeFinalization`, ghi dedup & nhật ký. |
| Hợp đồng M1 | `GradingQuery` | Vinh (M2), Nhi (M3) | §3.3, §3.14–3.16, `AT06`, `AT11–13` | `getGradingStatus`, `getClassGradingSummary`, `getGradingAssignmentContext` (tuyệt đối không lộ điểm nháp chi tiết). |
| Hợp đồng M1 | `GradingAssignmentCommand` | Vinh (M2) | §3.9, §16.6, §16.9, `AT06.3`, `AT06.7–9` | `transferGradingResponsibility` tham gia giao dịch thay GVHD đặc biệt của M2, kiểm tra `DRAFT` và `version`, bật `review_required`, giữ bài khóa và toàn bộ `grade_items`. |
| Giao diện | `UI09` (`/projects/{projectId}/grading`) | Giảng viên hướng dẫn | `FR11`, `BM11.2`, `NFR05` | Bắt đầu chấm, bảng ma trận điểm + trọng số + xem trước tổng, rà soát từng cặp, lý do trả lại & đối chiếu lần chốt trước, tách `Lưu nháp` và `Chốt` có `confirm-dialog`, chế độ chỉ đọc khi đã chốt/công bố. |

**Ngoài phạm vi Sub-module 4**: Kiểm tra bảng điểm đã chốt (`UC-055`), trả lại bảng điểm (`UC-056`), công bố kết quả (`UC-038`), `PublishedResultQuery` và màn hình `UI10` (thuộc **Sub-module 5 · `assessment/publication`**); thay đổi chữ ký `contracts/`/`public-api.txt`, migration `V017+`, vùng dùng chung hay `DevStubConfiguration`; màn hình `UI01`/`UI02`/`UC-042` của M3 và `UC-027` của M2.

### 1.2. Sáu quyết định thiết kế sau đối chiếu thực tế hệ thống đại học (`G1`–`G6`)

| Mã | Vấn đề thiết kế | Thực tế tại các hệ thống đại học & LMS | Phương án đề xuất áp dụng cho Đề tài 33 |
| --- | --- | --- | --- |
| **G1** | Lưu nháp từng phần, xóa ô điểm, `comment` và rà soát khi bàn giao GVHD (`UC-040`) | **Moodle Marking Workflow** (*In marking*) và **Gradescope** lưu nháp tách biệt hoàn toàn với Sinh viên, phân biệt ô chưa chấm (trống) với điểm `0` để tránh ghi nhầm điểm `0`. Khi bàn giao chấm giữa chừng (**Manchester / Northampton handover**, **Gradescope staff initials**), hệ thống hiển thị tên người chấm gốc cạnh từng ô để giảng viên tiếp nhận đối chiếu trước khi xác nhận hoặc điều chỉnh, tránh mất dấu trách nhiệm. | **1)** Khi `!review_required`: chỉ ghi các cặp có nhập điểm; cho phép xóa ô điểm nháp khi người dùng để trống một ô đã lưu trước đó (`DELETE`).<br>**2)** Khi `review_required = true`: bảo toàn toàn bộ điểm cũ (`§3.9`), **từ chối xóa trắng** ô đã có điểm cũ (`VALIDATION_FAILED` tại đúng ô). GVHD mới bắt buộc chọn 1 trong 2 hành động cho từng ô cũ: **(a) tích xác nhận giữ nguyên** (`newScore.compareTo(oldScore) == 0` → giữ `entered_by` cũ, cập nhật `reviewed_assignment_id = currentAssignmentId`), hoặc **(b) điều chỉnh giá trị điểm** (`newScore.compareTo(oldScore) != 0` → cập nhật `score`, đổi `entered_by = actorId`, tự động ghi `reviewed_assignment_id = currentAssignmentId`). Ô chưa tích xác nhận và không đổi điểm giữ nguyên dấu cũ → bị chặn chốt.<br>**3)** `grade_items.comment` tùy chọn, chuẩn hóa `\r\n`/`\r`→`\n`, cấm `\0`, trắng→`null`, tối đa **2.000 Unicode code points** (`§3.2`).<br>**4)** Mọi lần lưu nháp kiểm tra `expectedGradeSheetVersion` + `assignmentId` dưới khóa `grade_sheets FOR UPDATE` và tăng `version = version + 1`. |
| **G2** | Định dạng nhập điểm, phép tính tổng và làm tròn (`§3.11`, `AT10.2–3`, `AT23.1`) | **Canvas Gradebook**, **Banner/PeopleSoft** và cổng đào tạo đại học Việt Nam kiểm soát chặt số chữ số thập phân ngay đầu vào để tránh sai khác giữa số gõ và số lưu CSDL, và chỉ làm tròn đúng 1 lần sau khi cộng trọng số. | Chỉ chấp nhận chuỗi số `^\d{1,2}(\.\d{1,2})?$` sau `trim()` (giá trị `[0, 10]`, tối đa 2 chữ số thập phân; từ chối `8.125`, `-1`, `10.01`, `1e1`, `+8`, dấu phẩy — không tự làm tròn đầu vào). Tính tổng bằng `BigDecimal`: `Σ(score_i × weightPercent_i)` rồi `.divide(100, 2, RoundingMode.HALF_UP)` đúng 1 lần (`8.005 → 8.01`). Trên `UI09`, `grading-form.js` tính xem trước bằng số nguyên (tránh sai số float IEEE-754) và ghi rõ nhãn *Tổng dự kiến*. |
| **G3** | Bắt đầu chấm (`UC-039`), mở lại bảng Nháp và tuần tự hóa khóa (`AT06.2`, `AT09.3–4`) | **Moodle Assignment** (*Lock submissions*) khóa bài nộp trước khi chấm để phiên bản được chấm bất biến với điểm số; mở lại bài đang chấm luôn quay về bản nháp duy nhất của bài đó. | Kiểm tra nghiêm ngặt **`now > effectiveClose`** (`ck_grade_sheets_3`, `AT09.4`; đúng tại `effectiveClose` vẫn từ chối `DEADLINE_VIOLATION`), đủ 1 mốc `FINAL`, bản cuối kỳ mới nhất hợp lệ (`submitted_at <= effectiveClose`), nhóm đã khóa thành viên, rubric đã khóa đủ 3 tiêu chí tổng 100%. Khóa đồng bộ theo thứ tự `ClassState → Project/Assignment → milestones (ID tăng dần) → dedup BEGIN_GRADING → submissions → chèn grade_sheets → ProjectCommand.beginGrading → AuditLogWriter`. Mở lại khi hồ sơ đang `GRADING` luôn trả bảng Nháp hiện có, không tạo bảng thứ hai. |
| **G4** | Chốt / chốt lại (`UC-041`), chống mất sửa chưa lưu và đối chiếu trả lại (`AT12.5`, `AT06.9`) | **Banner/PeopleSoft/Workday** (Cornell, Boston Univ., UCalgary) tách bước duyệt/chốt khỏi lưu nháp, bảo toàn lịch sử từng lần trình (`sequence_no`) và hiển thị bảng **diff trước/sau** kèm lý do trả lại của phòng đào tạo. **Canvas/Moodle** cảnh báo *Unsaved Changes* để tránh chốt nhầm dữ liệu cũ trong DB. | Tách riêng `POST /draft` và `POST /finalize`. Nút `Chốt bảng điểm` / `Chốt lại bảng điểm` dùng `confirm-dialog` và `grading-form.js` cảnh báo/chặn nếu form có ô vừa sửa nhưng chưa bấm `Lưu nháp`. Kiểm tra dưới khóa khớp `projectVersion`, `gradeSheetVersion`, `assignmentId`, đủ đúng ma trận `lockedMembers × lockedRubric`, đủ dấu rà soát khi `review_required`, lưu `grade_finalizations` + `grade_finalization_items` (giữ đúng `entered_by` từng ô), cập nhật `grade_sheets` sang `FINALIZED`, gọi `ProjectCommand.recordGradeFinalization`, ghi dedup `FINALIZE_GRADE` và `AuditLogWriter`. Trên `UI09`, hiển thị thẻ lý do trả lại mới nhất từ `grade_returns` và bảng đối chiếu điểm giữa lần chốt trước với nháp / lần chốt mới. |
| **G5** | Triển khai `GradingQuery` và `GradingAssignmentCommand` không sửa `contracts/` | Tách rạch ròi truy vấn trạng thái/tổng hợp phục vụ Dashboard (`UI02`) với chi tiết điểm nháp chỉ dành cho giảng viên chấm; đảm bảo giao dịch chuyển giao trách nhiệm là nguyên tử khi thay phân công. | **`GradingAssignmentCommand.transferGradingResponsibility`**: tham gia `@Transactional` của M2, kiểm tra quyền Giảng viên phụ trách lớp hiện hành, lý do `<= 2.000` ký tự, lớp `ACTIVE`, khóa `grade_sheets`, kiểm tra `DRAFT` (`INVALID_STATE` nếu đã chốt/công bố), khớp `previousAssignmentId`, `expectedGradeSheetVersion` và phân công mới (`VERSION_CONFLICT`), cập nhật `grading_assignment_id = newAssignmentId`, `review_required = true`, `version + 1`, giữ nguyên bài khóa & `grade_items`, ghi audit.<br>**`GradingQuery.getGradingAssignmentContext`**: trả `GradingContext` (không điểm nháp); ném `INVALID_STATE` nếu chưa có bảng điểm.<br>**`GradingQuery.getClassGradingSummary`**: dùng cổng nội bộ `GradingProjectScope` (tự động thích ứng với `SubmissionProjectScope` khi có bean), đếm 1 câu SQL `GROUP BY status` (không N+1), `waitingForGrading` = số hồ sơ `FINAL_SUBMITTED` chưa có bảng điểm, `waitingForPublication` = số bảng `FINALIZED`. |
| **G6** | Đường dẫn `UI09` và liên kết một chiều từ `UI07` | Tách URL quản lý chấm điểm riêng cho giảng viên khỏi trang chi tiết hồ sơ và trang nộp bài để bảo vệ ranh giới quyền (`403` tuyệt đối với Sinh viên và Phòng Giáo vụ trên điểm nháp). | Đặt `UI09` tại **`/projects/{projectId}/grading`** (`GET`, `POST /start`, `POST /draft`, `POST /finalize`). Chỉ cho GVHD hiện hành (và chế độ chỉ đọc cho GVHD cuối cùng khi hồ sơ đã kết thúc). Nối liên kết/tab một chiều `Chấm điểm` từ `SupervisedProjectController` (`UC-048`) và `SubmissionController` (`UI07`) thông qua bean tùy chọn `ObjectProvider<GradingNavigation>` để giữ 100% tương thích ngược với test cũ của `submission` và `feedback`. |

---

## 2. Phân tích ảnh hưởng, hiện trạng CSDL và điểm nối liên module

| Thành phần | Hiện trạng trong repository | Ảnh hưởng và ràng buộc với Sub-module 4 |
| --- | --- | --- |
| **CSDL `V012`–`V014` & `V016`** | Đã có sẵn đầy đủ 5 bảng: `grade_sheets` (UQ `project_id`, `ck_grade_sheets_1..5`, FK ghép `(project_id, final_submission_id)`, `(project_id, grading_assignment_id)`, `(id, current_finalization_id)`, `(id, published_finalization_id)`), `grade_items` (PK `(grade_sheet_id, student_id, criterion_id)`, `score numeric(4,2)`, `ck_grade_items_1`, `entered_by`, `reviewed_assignment_id`), `grade_finalizations` (UQ `(grade_sheet_id, sequence_no)` & `(grade_sheet_id, id)`), `grade_finalization_items` (`score`, `weight_percent`, `entered_by`), `grade_returns` (`finalization_id PK`, `reason varchar(2000)`), và `request_deduplications` (`V011`). | **Không cần migration `V017+`**, không sửa `V001`–`V016`. Mọi ràng buộc CSDL sẽ được kiểm tra thực tế trên PostgreSQL 18.7 Testcontainers. Đặc biệt chú ý `ck_grade_sheets_3` (`grading_started_at > final_effective_closes_at`) và `ck_grade_sheets_4` (`status = 'DRAFT'` ↔ `current_finalization_id IS NULL AND finalized_at IS NULL`; `status <> 'DRAFT'` ↔ `NOT review_required`). |
| **Dữ liệu seed `CPM01`** | `11_grades_and_publications.sql` đã nạp đầy đủ kịch bản lớp `L05` (trọng số 30/40/30: Nhóm 3 có 2 bản cuối kỳ `FINAL_SUBMITTED`, Nhóm 4 `GRADING` chưa chốt, Nhóm 5 `GRADING` đã từng chốt lần 1 và bị PGV trả lại với lý do *"Đề nghị kiểm tra minh chứng"*, Nhóm 6 `GRADED` chốt lần 1, Nhóm 7 `GRADED` đã bị trả lần 1 và chốt lại lần 2, Nhóm 8 `COMPLETED` đã công bố) và lớp `L06` (trọng số 20/50/30: Nhóm 1–5 `COMPLETED`, Nhóm 6 `NOT_COMPLETED`). | Viết `GradingSeedIntegrationTest` đọc và kiểm chứng trực tiếp trên dữ liệu `CPM01` thật ở lớp `L05` và `L06` (cả bảng Nháp, bảng bị trả lại, bảng đã chốt lại 2 lần, bảng đã công bố và hồ sơ Không hoàn thành). |
| **M1 · `milestone`, `submission`, `feedback`** | `AssessmentMilestoneReadDao.findGradingLock` đọc bảng `grade_sheets` để báo `gradingLocked = true` cho `MilestoneQuery`, `SubmissionWriter`, `FeedbackWriter`. `SubmissionReadDao` đọc phiên bản nộp. `JpaMilestoneRepository.lockByClassIdOrderById` là chốt khóa chung. | Khi Sub-module 4 chèn dòng vào `grade_sheets`, cơ chế khóa nộp bài (`SubmissionWriter`), khóa gia hạn (`MilestoneService`) và khóa phản hồi (`FeedbackWriter`) **tự động hoạt động thật trên cùng bảng `grade_sheets`** (phủ luôn phần chờ "khóa chấm thật" đã ghi ở bàn giao Sub-module 2 & 3!). Bổ sung liên kết 1 chiều tới `/projects/{projectId}/grading` trên `SupervisedProjectController` và `SubmissionController` qua `ObjectProvider` tùy chọn. |
| **M2 · `registration/contracts`** | `ProjectQuery`, `GroupQuery`, `AssignmentQuery`, `ProjectCommand` (`beginGrading`, `recordGradeFinalization`). Chưa có provider thật. | Gọi 100% qua interface công khai. Dùng `GradingProjectScope` (với fallback `SubmissionProjectScope`) cho `getClassGradingSummary`. Kiểm thử tích hợp dùng fake M2 có khóa thực PostgreSQL, mô phỏng đầy đủ `ProjectCommand`, thay GVHD thông thường & đặc biệt, cạnh tranh 2 giao dịch và rollback. |
| **M3 · `academic/contracts`** | `AccountQuery`, `ClassQuery`, `LecturerQuery`, `RubricQuery` (`getLockedRubric`), `AuditLogWriter`. Chưa có provider thật. | Gọi 100% qua interface công khai. Xác minh lại tính hợp lệ của `Rubric` (`PROGRESS`, `PRODUCT`, `REPORT`, mỗi trọng số `> 0`, tổng đúng `100`, `lockedAt != null`) ngay cả khi nhận từ `RubricQuery.getLockedRubric`. Kiểm chứng rollback toàn bộ khi `AuditLogWriter.record` ném lỗi. |
| **Vùng dùng chung & Stub** | `config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`, `public-api.txt`, `DevStubConfiguration` giữ nguyên. `components.css` đã có sẵn `.matrix th:first-child` và `td input[type=number]`. | **Tuyệt đối không sửa** vùng dùng chung, hợp đồng công khai hay `DevStubConfiguration`. `GradingConfiguration` dùng `DeferredImportSelector` + `@ConditionalOnBean` + `RegisteredViaBeansOnly`, **không dùng `@Primary`**. |

---

## 3. Thiết kế kiến trúc chi tiết và luồng xử lý

### 3.1. Tầng miền nghiệp vụ (`assessment/grading/domain/`)

- **`GradingPolicy`**:
  - `parseScore(String raw)`: `trim()`, kiểm tra khớp `^\d{1,2}(\.\d{1,2})?$`, tạo `BigDecimal`, kiểm tra `>= 0` và `<= 10`, chuẩn hóa `setScale(2, RoundingMode.UNNECESSARY)`. Lỗi → `VALIDATION_FAILED`.
  - `normalizeComment(String raw)`: nếu `null` → `null`; cấm `\0`; chuẩn hóa `\r\n`/`\r` → `\n`; nếu `isBlank()` → `null`; kiểm tra `codePointCount(0, s.length()) <= 2000`. Lỗi → `VALIDATION_FAILED`.
  - `normalizeReason(String raw)`: dùng cho `transferGradingResponsibility` — bắt buộc không rỗng sau `trim()`, cấm `\0`, chuẩn hóa xuống dòng, `codePointCount <= 2000`.
  - `validateLockedRubric(Rubric rubric)`: yêu cầu `rubric.lockedAt() != null`, có đúng 3 tiêu chí phân biệt thuộc `{PROGRESS, PRODUCT, REPORT}`, mỗi `weightPercent > 0`, tổng `Σ weightPercent == 100` (`compareTo(BigDecimal.valueOf(100)) == 0`), không trùng `criterionId`. Sai → `INVALID_STATE`.
  - `calculateWeightedTotal(Map<Long, BigDecimal> scoresByCriterionId, List<Criterion> criteria)`: cộng `score.multiply(weightPercent)` bằng `BigDecimal`, chia `BigDecimal.valueOf(100)` với `scale = 2, RoundingMode.HALF_UP` đúng 1 lần sau khi cộng.
  - `validateFinalizationMatrix(List<StudentSummary> members, List<Criterion> criteria, List<GradeItemRecord> items, boolean reviewRequired, Long currentAssignmentId)`:
    - Danh sách `members` không rỗng (`INVALID_STATE`).
    - Tập khóa hợp lệ `expectedKeys = lockedMemberIds × rubricCriterionIds`.
    - Kiểm tra **không có bất kỳ item nào nằm ngoài `expectedKeys`** (`INVALID_STATE` / `VALIDATION_FAILED` — chặn cặp không hợp lệ của `AT11.2`).
    - Kiểm tra **đủ mọi khóa trong `expectedKeys`** và mọi `score` thuộc `[0, 10]` scale `<= 2` (trả danh sách chi tiết cặp thiếu/sai cho `UI09`, đồng thời ném `VALIDATION_FAILED`).
    - Nếu `reviewRequired == true`: kiểm tra mọi item có `currentAssignmentId.equals(item.reviewedAssignmentId())` (trả danh sách cặp chưa rà soát cho `UI09`, ném `INVALID_STATE` hoặc `VALIDATION_FAILED` — chuẩn hóa: từ chối chốt `INVALID_STATE` khi thiếu căn cứ rà soát phân công hiện hành, đồng thời trả danh sách ô chưa rà soát trong `GradingValidationResult` để UI highlight từng ô!).
  - `requireStartEligible(ClassStatus classStatus, ProjectStatus projectStatus, EffectiveSchedule finalSchedule, Instant now)`: lớp `ACTIVE`, hồ sơ `FINAL_SUBMITTED`, `!finalSchedule.gradingLocked()` → nếu sai trạng thái ném `INVALID_STATE`; kiểm tra `now.isAfter(finalSchedule.closesAt())` → nếu `!now.isAfter(...)` ném `DEADLINE_VIOLATION`.

### 3.2. Kiểm soát quyền (`GradingAccess`)

Tách rõ 5 mức quyền, mọi mức đều gọi `CurrentUser.requireUserId()` và `AccountQuery.getAccount(actorId)` kiểm tra `enabled == true`:

1. **`requireActiveSupervisor(projectId)`** (dùng cho `UC-039`, `UC-040`, `UC-041`): `actor.userType() == LECTURER`, `currentAssignment` tồn tại với `endedAt == null && lecturerId == actorId && assignmentId == project.currentAssignmentId()`. Sai → `ACCESS_DENIED`.
2. **`requireUi09Reader(projectId)`** (dùng cho `GET /projects/{projectId}/grading`): `actor.userType() == LECTURER`, thỏa `requireActiveSupervisor` **hoặc** hồ sơ ở `COMPLETED`/`NOT_COMPLETED` và `finalAssignment` có `endedAt != null && lecturerId == actorId` (`historicalReadOnly = true`). Mọi vai trò khác (Sinh viên, Phòng Giáo vụ, GV phụ trách không kiêm GVHD, GVHD bị thay) → `ACCESS_DENIED`.
3. **`requireCoordinatorForTransfer(projectId)`** (dùng cho `GradingAssignmentCommand.transferGradingResponsibility`): `actor.userType() == LECTURER` và `LecturerQuery.isCurrentCoordinator(project.classId(), actorId)`. Sai → `ACCESS_DENIED`.
4. **`requireAssignmentContextReader(projectId)`** (dùng cho `GradingQuery.getGradingAssignmentContext`): `actor.userType() == ADMIN` hoặc (`LECTURER` và `LecturerQuery.isCurrentCoordinator(project.classId(), actorId)`). Sai → `ACCESS_DENIED`.
5. **`requireStatusReader(projectId)`** (dùng cho `GradingQuery.getGradingStatus`): `ADMIN`, Giảng viên phụ trách lớp hiện hành, GVHD hiện hành, GVHD cuối cùng của hồ sơ đã kết thúc, hoặc thành viên chính thức (`STUDENT` + `GroupQuery.isOfficialMember(projectId, actorId)`). Sai → `ACCESS_DENIED`.

### 3.3. Chi tiết 4 giao dịch ghi (`GradingStartWriter`, `GradingDraftWriter`, `GradingFinalizeWriter`, `GradingAssignmentService`)

Tách service điều phối (`GradingService`) khỏi các bean `@Transactional` (`Writer`) để xử lý sạch va chạm `request_deduplications` sau rollback giống `FeedbackService`/`FeedbackWriter`:

1. **`beginGrading` (`UC-039`, `operation = 'BEGIN_GRADING'`)**:
   - Kiểm tra quyền sơ bộ `requireActiveSupervisor` + kiểm tra `requestKey` & `expectedProjectVersion`.
   - Kiểm tra dedup sơ bộ (`BEGIN_GRADING`): nếu đã có cùng `requestKey` + cùng `requestHash` và còn quyền → trả `GradingStartReceipt(..., replayed = true)`; khác hash → `DUPLICATE_REQUEST_CONFLICT`.
   - Trong `@Transactional`:
     1. `ClassQuery.getClassState(classId)` → bắt buộc `ACTIVE`.
     2. Đọc lại `ProjectQuery.getProject(projectId)` và `AssignmentQuery.getCurrentAssignment(projectId)` → xác minh `actorId` vẫn là GVHD hiện hành, khớp `assignmentId` (lệch → `VERSION_CONFLICT`).
     3. `JpaMilestoneRepository.lockByClassIdOrderById(classId)` → tìm đúng 1 mốc `FINAL` (không đúng 1 → `INVALID_STATE`).
     4. `GradingRepository.lockRequest(actorId, "BEGIN_GRADING", requestKey)` → kiểm tra lại `request_deduplications`.
     5. Kiểm tra `grade_sheets` của `projectId` (`FOR UPDATE` nếu có):
        - Nếu đã có bảng điểm và `project.status() == GRADING` và `sheet.status() == DRAFT` và `sheet.gradingAssignmentId().equals(assignmentId)`: trả về bảng điểm hiện có (`reopened = true`, không tạo bảng mới — thỏa `§3.12`).
        - Nếu đã có bảng điểm ở trạng thái khác hoặc lệch trạng thái → `INVALID_STATE`.
     6. Đọc lại `EffectiveSchedule` của mốc `FINAL`, kiểm tra `GradingPolicy.requireStartEligible(classState.status(), project.status(), schedule, now)` (`now > closesAt`).
     7. Khóa và lấy phiên bản cuối kỳ mới nhất (`SELECT ... FROM submissions WHERE project_id = ? AND milestone_id = ? AND submitted_at <= ? ORDER BY version_no DESC LIMIT 1 FOR UPDATE`). Nếu rỗng → `INVALID_STATE`.
     8. Xác minh `GroupQuery.getLockedMembers(projectId)` không rỗng và `GradingPolicy.validateLockedRubric(RubricQuery.getLockedRubric(classId))`.
     9. Chèn `grade_sheets(project_id, final_submission_id, status='DRAFT', version=0, final_effective_closes_at, grading_started_at=now, grading_assignment_id=assignmentId, review_required=false, created_at=now, updated_at=now)`.
     10. Gọi `ProjectCommand.beginGrading(new ProjectRef(projectId, expectedProjectVersion), assignmentId, finalSubmissionId, sheetId)`.
     11. Chèn `request_deduplications(actorId, 'BEGIN_GRADING', requestKey, requestHash, sheetId, now)`.
     12. Gọi `AuditLogWriter.record(new AuditEvent("BEGIN_GRADING", "GRADE_SHEET", sheetId, null, "DRAFT", null, detailsJson))`.

2. **`saveDraft` (`UC-040`)**:
   - Kiểm tra quyền `requireActiveSupervisor` **trước** khi parse lỗi trường.
   - Parse toàn bộ dòng `GradeEntryInput(studentId, criterionId, scoreText, comment, confirmedReview)` bằng `GradingPolicy`.
   - Trong `@Transactional`:
     1. `ClassQuery.getClassState(classId)` → bắt buộc `ACTIVE`.
     2. Đọc lại `ProjectQuery.getProject` và `AssignmentQuery.getCurrentAssignment` → xác minh GVHD hiện hành & `project.status() == GRADING`, khớp `assignmentId` (lệch → `VERSION_CONFLICT`).
     3. Khóa `grade_sheets` theo `projectId` (`FOR UPDATE`). Chưa có bảng hoặc `status != DRAFT` → `INVALID_STATE`; `!sheet.gradingAssignmentId().equals(assignmentId)` hoặc `!sheet.version().equals(expectedGradeSheetVersion)` → `VERSION_CONFLICT`.
     4. Đọc `lockedMembers = GroupQuery.getLockedMembers(projectId)` và `lockedRubric = GradingPolicy.validateLockedRubric(RubricQuery.getLockedRubric(classId))`. Xác minh mọi `(studentId, criterionId)` gửi lên đều nằm trong `lockedMembers × lockedRubric.criteria()` (nếu có cặp lạ → `VALIDATION_FAILED`).
     5. Đọc toàn bộ `grade_items` hiện có của `sheetId` và áp dụng quy tắc **`G1`**:
        - Cặp mới có điểm → `INSERT` với `entered_by = actorId`, `reviewed_assignment_id = sheet.reviewRequired() ? assignmentId : null`.
        - Cặp đã có điểm, gửi giá trị mới khác giá trị cũ (`newScore.compareTo(oldScore) != 0`) → `UPDATE score, comment, entered_by = actorId, reviewed_assignment_id = (sheet.reviewRequired() ? assignmentId : existing.reviewedAssignmentId), updated_at = now`.
        - Cặp đã có điểm, giữ nguyên giá trị điểm (`newScore.compareTo(oldScore) == 0`) → giữ nguyên `entered_by` cũ; nếu `sheet.reviewRequired() && confirmedReview` thì đặt `reviewed_assignment_id = assignmentId`; cập nhật `comment`, `updated_at = now`.
        - Cặp đã có điểm nhưng gửi chuỗi điểm rỗng: nếu `sheet.reviewRequired()` → từ chối `VALIDATION_FAILED` (bảo toàn điểm cũ theo `G1`); nếu `!sheet.reviewRequired()` → `DELETE` khỏi `grade_items`.
     6. Tăng `grade_sheets.version = version + 1, updated_at = now`.
     7. Ghi `AuditLogWriter.record(new AuditEvent("SAVE_GRADE_DRAFT", "GRADE_SHEET", sheetId, "DRAFT", "DRAFT", null, detailsJson))` (ghi số ô đã nhập/sửa/xác nhận rà soát, không lộ chi tiết nhạy cảm vào log hệ thống).

3. **`finalizeGradeSheet` (`UC-041`, `operation = 'FINALIZE_GRADE'`)**:
   - Kiểm tra quyền sơ bộ `requireActiveSupervisor`, kiểm tra `requestKey`, `expectedProjectVersion`, `expectedGradeSheetVersion`, `assignmentId`.
   - Kiểm tra dedup sơ bộ (`FINALIZE_GRADE`): cùng khóa + cùng hash và còn quyền → trả `GradeFinalizationReceipt(..., replayed = true)`; khác hash → `DUPLICATE_REQUEST_CONFLICT`.
   - Trong `@Transactional`:
     1. `ClassQuery.getClassState(classId)` → bắt buộc `ACTIVE`.
     2. Đọc lại `ProjectQuery.getProject` và `AssignmentQuery.getCurrentAssignment` → xác minh GVHD hiện hành, khớp `assignmentId` (lệch → `VERSION_CONFLICT`), `project.status() == GRADING`.
     3. Khóa `grade_sheets` theo `projectId` (`FOR UPDATE`) và khóa advisory `FINALIZE_GRADE` theo `(actorId, requestKey)` (kiểm tra lại dedup ngay sau khóa).
     4. Xác minh `sheet.status() == DRAFT` (`INVALID_STATE` nếu sai), `sheet.gradingAssignmentId().equals(assignmentId)` và `sheet.version().equals(expectedGradeSheetVersion)` (`VERSION_CONFLICT` nếu sai).
     5. Đọc `lockedMembers`, `lockedRubric` (qua `validateLockedRubric`), và toàn bộ `grade_items` của `sheetId`. Gọi `GradingPolicy.validateFinalizationMatrix(...)` (đủ đúng mọi cặp, không thừa cặp lạ, điểm hợp lệ, và nếu `sheet.reviewRequired()` thì mọi cặp có `reviewed_assignment_id == assignmentId`).
     6. Tính tổng từng Sinh viên bằng `GradingPolicy.calculateWeightedTotal` (chứng thực công thức trước ghi).
     7. Tính `nextSequenceNo = coalesce(max(sequence_no), 0) + 1`, chèn `grade_finalizations`, chèn toàn bộ `grade_finalization_items` (lấy nguyên `entered_by` của từng cặp từ `grade_items` và `weight_percent` từ `lockedRubric`).
     8. Cập nhật `grade_sheets`: `status = 'FINALIZED'`, `version = version + 1`, `current_finalization_id = finalizationId`, `finalized_at = now`, `review_required = false`, `updated_at = now`.
     9. Gọi `ProjectCommand.recordGradeFinalization(new ProjectRef(projectId, expectedProjectVersion), assignmentId, new SheetRef(sheetId, expectedGradeSheetVersion), finalizationId)`.
     10. Chèn `request_deduplications(actorId, 'FINALIZE_GRADE', requestKey, requestHash, finalizationId, now)`.
     11. Ghi `AuditLogWriter.record(new AuditEvent("FINALIZE_GRADE_SHEET", "GRADE_SHEET", sheetId, "DRAFT", "FINALIZED", null, detailsJson))`.

4. **`transferGradingResponsibility` (`GradingAssignmentCommand`)**:
   - Đánh dấu `@Transactional` (tham gia giao dịch thay GVHD đặc biệt của M2).
   - Xác minh quyền `requireCoordinatorForTransfer(projectId)`, `GradingPolicy.normalizeReason(reason)`, `previousAssignmentId != newAssignmentId`, lớp `ACTIVE`.
   - Khóa `grade_sheets` theo `projectId` (`FOR UPDATE`). Không tồn tại hoặc `status != DRAFT` → `INVALID_STATE`. `!version.equals(expectedGradeSheetVersion)` hoặc `!gradingAssignmentId.equals(previousAssignmentId)` → `VERSION_CONFLICT`.
   - Đối chiếu `AssignmentQuery.getCurrentAssignment(projectId)` có `endedAt == null && assignmentId.equals(newAssignmentId)` → nếu không khớp trả `VERSION_CONFLICT`.
   - Cập nhật `grade_sheets`: `grading_assignment_id = newAssignmentId`, `review_required = true`, `version = version + 1`, `updated_at = now`. Không đụng vào `final_submission_id` hay `grade_items`.
   - Ghi `AuditLogWriter.record(new AuditEvent("TRANSFER_GRADING_RESPONSIBILITY", "GRADE_SHEET", sheetId, "DRAFT", "DRAFT", normalizedReason, detailsJson))`.
   - Trả về `GradingContext` đã cập nhật.

---

## 4. Thiết kế giao diện `UI09` (`/projects/{projectId}/grading`)

Sử dụng `layouts/main`, `PageShell`, mẫu **Review** trong [MASTER.md](../../../../design-system/MASTER.md) và các fragment dùng chung (`page-header`, `tabs`, `alert`, `badge`, `card`, `detail-list`, `error-summary`, `confirm-dialog`, `button`, `empty-state`):

1. **Thanh điều hướng & Tab đồng bộ với `UI07`**:
   - Tab: `Hồ sơ & nhóm` (`/projects/{projectId}/supervision`, hiện khi `feedback` khả dụng), `Bài nộp & phản hồi` (`/projects/{projectId}/submissions`, hiện khi `submission` khả dụng), **`Chấm điểm`** (`/projects/{projectId}/grading`, đang chọn).
   - Tiêu đề trang hiển thị mã lớp, tên nhóm, trạng thái hồ sơ (`StatusBadge.project`) và trạng thái bảng điểm (`StatusBadge.sheet` hoặc *"Chưa có"*).
2. **Trạng thái A · Chưa có bảng điểm (`FINAL_SUBMITTED`, `IN_PROGRESS`, `NOT_COMPLETED`, ...)**:
   - Với `NOT_COMPLETED`: hiển thị thông báo rõ *"Hồ sơ đã kết thúc ở trạng thái Không hoàn thành — không phát sinh bảng điểm hay điểm 0."*
   - Với `FINAL_SUBMITTED`: hiển thị thẻ **Bài cuối kỳ mới nhất dự kiến khóa** (phiên bản `vN`, người nộp, thời điểm nộp, phân loại đúng hạn/trễ, liên kết tải tệp, thời điểm đóng hiệu lực UTC+7) và bộ 3 tiêu chí/trọng số đã khóa.
     - Nếu `now > effectiveClose` và rubric đã khóa hợp lệ → hiển thị nút **`Bắt đầu chấm`** kèm `confirm-dialog` (*"Khóa phiên bản cuối kỳ `vN` làm căn cứ chấm và đóng hoàn toàn quyền nộp bài của nhóm"*), form POST tới `/projects/{projectId}/grading/start` (kèm `expectedProjectVersion`, `assignmentId`, `requestKey`, `_csrf`).
     - Nếu chưa qua giờ đóng hiệu lực hoặc chưa khóa rubric → hiển thị `ui/alert` giải thích rõ nguyên nhân chưa thể bắt đầu chấm và ẩn form bắt đầu chấm.
3. **Trạng thái B · Đang chấm (`GRADING` / `DRAFT`)**:
   - **Thẻ căn cứ bài khóa** (đặt trên ma trận theo `MASTER §5`): phiên bản cuối kỳ `vN` đã khóa, người nộp, thời điểm nộp, phân loại, giờ đóng căn cứ, thời điểm bắt đầu chấm, liên kết tải tệp.
   - **Banner lý do trả lại** (nếu đã có `grade_returns`): hiển thị nổi bật bằng `ui/alert` mức cảnh báo gồm lần chốt `#K`, người trả lại, thời điểm trả lại (UTC+7) và nội dung lý do trả lại (`th:text`).
   - **Banner yêu cầu rà soát bàn giao** (nếu `review_required == true`): hiển thị số cặp đã rà soát `X / Y`, hướng dẫn rõ: tích xác nhận nếu giữ nguyên điểm cũ (giữ tên người nhập gốc) hoặc sửa số điểm để điều chỉnh (ghi nhận tên mình).
   - **Ma trận điểm (`fragments/grade-matrix.html`)**: dùng `<div class="scroll" role="region" tabindex="0" aria-label="Bảng điểm">` + `<table class="matrix">`:
     - Cột cố định trái: Sinh viên (`studentCode · fullName`, kèm nhãn `Trưởng nhóm` hoặc `!inScope` nếu có).
     - 3 cột tiêu chí (`Tiến độ (X%)`, `Sản phẩm (Y%)`, `Báo cáo (Z%)`): mỗi ô gồm:
       - `<input type="number" min="0" max="10" step="0.01">` với `aria-label="Họ tên · Tiêu chí"` và `aria-invalid` khi lỗi trường;
       - Ghi chú ngắn (`comment`, tùy chọn, tối đa 2.000 ký tự — bố trí gọn có thể mở rộng);
       - Dòng phụ hiển thị nguồn gốc: *"Người nhập: [Tên GV]"* (và khi `review_required = true`: checkbox *"Xác nhận điểm này"* + nhãn *"Đã rà soát"* / *"Chưa rà soát"*);
       - Nếu đã có lần chốt trước và giá trị khác lần chốt gần nhất: hiển thị chú giải nhỏ *"Lần chốt #K: X,XX"* để đối chiếu ngay tại ô!
     - Cột phải: **Tổng dự kiến** (cập nhật tức thời bằng `grading-form.js` theo công thức nguyên `HALF_UP`, hiển thị `—` nếu còn ô trống).
   - **Thanh hành động dưới ma trận**:
     - Trái: thống kê tiến độ *"Đã nhập X/Y ô"* (và *"Đã rà soát M/Y ô"* nếu `review_required`), nút **`Lưu nháp`** (`btn secondary`, form `POST /projects/{projectId}/grading/draft`).
     - Phải: nút **`Chốt bảng điểm`** (hoặc **`Chốt lại bảng điểm`** nếu đã có lần chốt trước, `btn primary`, `data-confirm="confirm-finalize"`), form `POST /projects/{projectId}/grading/finalize` mang `expectedProjectVersion`, `expectedGradeSheetVersion`, `assignmentId`, `requestKey`. Nếu `grading-form.js` phát hiện người dùng đã chỉnh sửa ô trên trình duyệt mà chưa bấm Lưu nháp, hiển thị thông báo rõ yêu cầu Lưu nháp trước khi chốt.
4. **Trạng thái C · Đã chốt (`GRADED` / `FINALIZED`) hoặc Đã công bố (`COMPLETED` / `PUBLISHED`) — Chế độ chỉ đọc**:
   - Hiển thị thẻ bài khóa, bảng điểm chính thức của lần chốt hiện hành / đã công bố (điểm từng tiêu chí, người nhập từng ô, trọng số, tổng điểm làm tròn `HALF_UP` 2 chữ số), thời điểm chốt / công bố.
   - **Khối lịch sử các lần chốt & trả lại (`fragments/finalization-history.html`)**: liệt kê từng lần chốt `#1, #2...` (người chốt, thời điểm chốt, lý do trả lại nếu bị trả, và bảng so sánh các ô điểm thay đổi giữa lần chốt `#N` và `#N-1` — đáp ứng `AT12.5` & `AT06.9`).

---

## 5. Bản đồ tệp dự kiến (tuân thủ `ARCHITECTURE_MAP.md`)

Toàn bộ tệp nằm trọn trong phạm vi Module 1 (`assessment/`):

| Giai đoạn | Tệp tạo mới / cập nhật tối thiểu | Trách nhiệm |
| --- | --- | --- |
| **T1** | `assessment/grading/domain/GradingPolicy.java`<br>`assessment/grading/application/GradingAccess.java`<br>`assessment/grading/application/GradingFingerprint.java`<br>`assessment/grading/application/GradingProjectScope.java`<br>`assessment/grading/application/dto/{GradeEntryInput,GradingStartReceipt,DraftSaveReceipt,FinalizationReceipt,GradingSheetView,FinalizationHistoryView,ScoreDiffItem}.java` | Quy tắc parse điểm/ghi chú/lý do, tính tổng `BigDecimal HALF_UP`, kiểm tra ma trận & dấu rà soát, phân quyền 5 mức, dấu chống gửi lặp và cổng đọc phạm vi lớp. |
| **T2** | `assessment/grading/infrastructure/persistence/GradingRepository.java`<br>`assessment/grading/application/{GradingStartWriter,GradingDraftWriter,GradingFinalizeWriter,GradingService}.java`<br>`assessment/grading/infrastructure/GradingConfiguration.java` | JDBC/SQL với khóa `FOR UPDATE` + advisory lock trên `grade_sheets`, `grade_items`, `grade_finalizations`, `grade_finalization_items`, `grade_returns`, `request_deduplications`; 3 giao dịch ghi `UC-039..041`; cấu hình bean có điều kiện không `@Primary`. |
| **T3** | `assessment/grading/application/{GradingAssignmentService,GradingQueryService}.java`<br>*(nối vào `GradingConfiguration.java`)* | Triển khai đầy đủ hợp đồng công khai `GradingAssignmentCommand` (`transferGradingResponsibility`) và `GradingQuery` (`getGradingStatus`, `getClassGradingSummary`, `getGradingAssignmentContext`). |
| **T4** | `assessment/grading/application/GradingViewService.java`<br>`assessment/grading/application/GradingNavigation.java` *(cổng 1 chiều nhẹ)* | Tổng hợp View Model cho `UI09` (bài khóa, ma trận điểm, người nhập, trạng thái rà soát, lý do trả lại, đối chiếu điểm giữa các lần chốt, tải tệp đã khóa). |
| **T5** | `assessment/grading/presentation/GradingController.java`<br>`assessment/grading/presentation/form/{StartGradingForm,DraftGradeForm,FinalizeGradeForm}.java`<br>`assessment/grading/presentation/viewmodel/GradingPage.java`<br>`templates/assessment/grading/detail.html`<br>`templates/assessment/grading/fragments/{locked-submission,grade-matrix,finalization-history}.html`<br>`static/js/assessment/grading-form.js`<br>*Cập nhật tối thiểu trong M1*: `SupervisedProjectController.java`, `SubmissionController.java`, `templates/assessment/feedback/project-detail.html`, `templates/assessment/submission/detail.html` *(thêm tab Chấm điểm qua `ObjectProvider`, không phá test cũ)* | Điểm vào MVC `UI09`, kiểm tra quyền trước lỗi nhập liệu, CSRF, escape `th:text`, JS tính tổng dự kiến `HALF_UP` + cảnh báo chưa lưu nháp + chống kẹt `pageshow`/bfcache, liên kết 2 chiều với `UI07`. |
| **T6** | `src/test/java/vn/edu/ptit/courseproject/assessment/grading/`<br>`support/GradingTestSupport.java`<br>`domain/GradingPolicyTest.java`<br>`application/{GradingAccessTest,GradingWorkflowIntegrationTest,GradingHandoverIntegrationTest,GradingConcurrencyIntegrationTest,GradingQueryIntegrationTest,GradingSeedIntegrationTest}.java`<br>`presentation/GradingWebMvcTest.java` | Bộ test đơn vị, tích hợp PostgreSQL 18.7 thật (cả 2 luồng khóa thật & rollback), cạnh tranh đa luồng, dữ liệu seed `CPM01` thật, MockMvc/Security/XSS/CSRF, kiểm thử hợp đồng & hồi quy toàn M1. |

---

## 6. Trình tự thực hiện sau khi phê duyệt (`T1`–`T6`)

Áp dụng kiểm thử dẫn dắt (viết test xác nhận hành vi → cài đặt tối thiểu đạt chuẩn → kiểm chứng lại trên PostgreSQL 18.7 thật):

- **T1 · Miền nghiệp vụ & quyền (`GradingPolicy`, `GradingAccess`, `GradingFingerprint`)**: viết và chạy đạt `GradingPolicyTest` (định dạng điểm biên, 3 chữ số thập phân, `AT10.2–3`, `AT23.1`, ma trận thiếu/thừa cặp `AT11.1–2`, dấu rà soát) và `GradingAccessTest` (đủ 5 mức quyền, GV kiêm nhiệm, GVHD cuối cùng, tài khoản bị khóa).
- **T2 · Lưu trữ & 3 giao dịch chấm điểm (`UC-039`, `UC-040`, `UC-041`)**: dựng `GradingTestSupport` (PostgreSQL 18.7 Testcontainers + fake M2/M3 có khóa thực và mô phỏng lỗi `AuditLogWriter` / `ProjectCommand`); viết và chạy đạt `GradingWorkflowIntegrationTest` (bắt đầu chấm đúng/sai biên giờ đóng `AT09.3–4`, mở lại bảng Nháp, lưu nháp từng phần, chốt lần 1, mô phỏng trả lại và chốt lại lần 2 `AT12.5`, kiểm chứng tương tác khóa thật với `SubmissionService` & `MilestoneService` `AT07.9`/`AT12.4`, kiểm chứng rollback).
- **T3 · Bàn giao GVHD đặc biệt, hợp đồng `GradingQuery` & cạnh tranh đa luồng**: viết và chạy đạt `GradingHandoverIntegrationTest` (`AT06.3`, `AT06.7`, `AT06.8`, `AT06.9`, 2 lần thay liên tiếp, chặn thay trên bảng đã chốt), `GradingQueryIntegrationTest` (`getGradingStatus`, `getClassGradingSummary` có kiểm tra số câu SQL chống N+1, `getGradingAssignmentContext`), và `GradingConcurrencyIntegrationTest` (2 giao dịch song song: bắt đầu chấm vs nộp bài sát giờ đóng, bắt đầu chấm vs thay GVHD thông thường `AT06.2`, lưu nháp/chốt của GVHD cũ vs thay GVHD đặc biệt, gửi lặp `BEGIN_GRADING` & `FINALIZE_GRADE`).
- **T4 · Dịch vụ đọc `UI09` & đối chiếu `CPM01`**: cài đặt `GradingViewService`, viết và chạy `GradingSeedIntegrationTest` đọc dữ liệu `CPM01` thật (lớp `L05` Nhóm 3–8 và lớp `L06` Nhóm 1–6).
- **T5 · Controller, giao diện `UI09`, JavaScript và liên kết `UI07`**: viết và chạy `GradingWebMvcTest` (CSRF, kiểm tra quyền trước lỗi `400`, giữ dữ liệu nhập khi còn quyền, xóa dữ liệu khi mất quyền, escape XSS, ẩn điểm nháp khỏi PGV/GV phụ trách/Sinh viên, hiển thị lý do trả lại & diff lần chốt, kiểm tra liên kết tab sang `UI07`); biên dịch CSS (`npm run build:css`) và kiểm tra JS (`node --check`).
- **T6 · Hồi quy toàn M1, kiểm tra hợp đồng & cập nhật nhật ký**: chạy toàn bộ test của `milestone`, `submission`, `feedback`, `grading`, `ContractSurfaceTest` (`jdeps` + `public-api.txt`), `ProviderSelectionTest`, `AssessmentConsumerTest`, `DatabaseStartupTest`, `ConsumerSeedParityTest` và `WebSecurityTest`; đối chiếu từng mục `4.1`–`4.6` trong `REQUIREMENTS.md` và ghi nối kết quả vào [MODULE1.md](../MODULE1.md).

---

## 7. Ma trận kiểm chứng (`K1`–`K9`) và đối chiếu độ phủ yêu cầu

| Mã K | Truy vết `REQUIREMENTS.md` & AT | Tình huống và kết quả bắt buộc chứng minh |
| --- | --- | --- |
| **K1 · Phân quyền & chống lộ điểm nháp** | `4.1.1–4.1.3`, `4.6.2`, `BR24`, `AT13`, `AT17`, `AT22.2` | GVHD hiện hành mở & thao tác `UI09`; GVHD cuối cùng mở `COMPLETED` chỉ đọc và thấy thông báo không có bảng điểm ở `NOT_COMPLETED` (bị chặn `403` mọi lệnh ghi); GVHD bị thay bị chặn `403` cả đọc và ghi; PGV, GV phụ trách không kiêm GVHD, Sinh viên nhóm, Sinh viên ngoài nhóm, tài khoản khóa, khách bị chặn `403` trên `UI09` và mọi lệnh ghi; GV kiêm nhiệm mất quyền phụ trách vẫn chấm bình thường nếu còn phân công hướng dẫn; gửi dữ liệu sai kèm thiếu quyền luôn trả `403` trước `400`. |
| **K2 · Bắt đầu chấm & khóa cuối kỳ** | `4.2.1–4.2.3`, `UC-039`, `BR14–15`, `AT07.9`, `AT09.3–4`, `AT12.4` | Từ chối `DEADLINE_VIOLATION` tại `effectiveClose - 1 µs` và đúng `effectiveClose`; cho phép tại `effectiveClose + 1 µs` (gồm cả mốc đã gia hạn riêng/chung); chọn đúng bản cuối kỳ mới nhất kể cả bản nộp đúng lúc đóng; từ chối `INVALID_STATE` khi thiếu bài cuối kỳ, sai trạng thái hồ sơ/lớp, chưa khóa rubric hoặc thiếu tiêu chí; mở lại hồ sơ `GRADING` trả đúng bảng hiện có; ngay sau khi bắt đầu chấm, thử nộp thêm bài qua `SubmissionService` hoặc gia hạn qua `MilestoneService` xác nhận bị khóa chấm thật. |
| **K3 · Nhập, lưu nháp & quy tắc làm tròn** | `4.3.1–4.3.2`, `4.4.2`, `UC-040`, `BR16`, `AT10.2–3`, `AT23.1` | Lưu nháp từng phần (chưa đủ ô), sửa điểm, xóa ô điểm khi `!review_required`; từ chối `VALIDATION_FAILED` cho `-0.01`, `10.01`, `8.125`, `1e1`, `abc`, comment 2.001 code points hoặc chứa `\0`, cặp Sinh viên/tiêu chí ngoài phạm vi; từ chối `VERSION_CONFLICT` khi `expectedGradeSheetVersion` cũ; từ chối `INVALID_STATE` khi bảng đã `FINALIZED`/`PUBLISHED`; kiểm tra chính xác `8/9/7` với `20/50/30 → 8.20` (`AT10.2`), `30/40/30 → 8.10` (`AT10.3`), `8.00/8.01/8.00` với `20/50/30 → 8.01` (`AT23.1`) và nhiều tổ hợp phần lẻ tích lũy khác. |
| **K4 · Chốt & chốt lại bảng điểm** | `4.4.1–4.4.4`, `UC-041`, `BR16–17`, `BR20`, `AT11.1–2`, `AT12.5` | Nhóm 2 người: thiếu 1/6 điểm bị từ chối, đủ 6/6 cặp hợp lệ chốt thành công (`AT11.1`); nhóm 3 người: 8/9 điểm hoặc 9 bản ghi nhưng có 1 cặp không hợp lệ bị từ chối, đủ 9/9 cặp hợp lệ chốt thành công (`AT11.2`); kiểm tra `grade_finalizations`, `grade_finalization_items` (đủ `score`, `weight_percent`, `entered_by`), `grade_sheets` (`FINALIZED`, `current_finalization_id`, `finalized_at`, `review_required = false`), `ProjectCommand.recordGradeFinalization` và `audit_logs`; sau trả lại bảng điểm (chèn `grade_returns` + đưa về `DRAFT`), sửa điểm và chốt lại lần 2 bảo toàn nguyên vẹn lần chốt 1 và đối chiếu được chính xác ô thay đổi (`AT12.5`). |
| **K5 · Thay GVHD đặc biệt & rà soát từng cặp** | `4.3.3`, `4.4.1`, `4.5.4`, `BR09`, `AT06.3`, `AT06.7–9` | Thay đặc biệt trên bảng `DRAFT` (nhập một phần hoặc đủ điểm): giữ bài khóa, điểm cũ, `entered_by` cũ, cập nhật `grading_assignment_id`, tăng `version`, bật `review_required = true`; từ chối xóa trắng điểm cũ; thử chốt khi chưa rà đủ bị từ chối; xác nhận giữ nguyên 1 điểm → giữ `entered_by` cũ và ghi `reviewed_assignment_id = A2`; điều chỉnh 1 điểm → cập nhật `entered_by = GV2` và `reviewed_assignment_id = A2`; thay tiếp lần nữa sang `A3` → dấu `A2` không còn hiệu lực, phải rà lại dưới `A3`, request trễ từ `A1`/`A2` bị chặn (`AT06.8`); trả lại rồi thay đặc biệt rồi chốt lại truy đúng người chốt/phân công/người nhập (`AT06.9`); chặn thay trên bảng `FINALIZED`/`PUBLISHED` (`INVALID_STATE`) và lệch version/phân công (`VERSION_CONFLICT`). |
| **K6 · Đồng thời, gửi lặp & rollback** | `4.2.3`, `4.4.3`, `BR20`, `NFR03`, `NFR08`, `AT06.2` | Hai giao dịch song song trên PostgreSQL 18.7: (1) bắt đầu chấm vs thay GVHD thông thường → chỉ 1 thắng theo trạng thái nhất quán (`AT06.2`); (2) bắt đầu chấm vs nộp bài cuối kỳ sát biên → nhất quán; (3) lưu nháp/chốt của GVHD cũ vs thay GVHD đặc biệt → chặn bản ghi trễ; (4) gửi lặp tuần tự & song song `BEGIN_GRADING` và `FINALIZE_GRADE` cùng `requestKey` + cùng nội dung → 1 kết quả duy nhất, khác nội dung → `DUPLICATE_REQUEST_CONFLICT`; (5) gây lỗi ở `ProjectCommand` hoặc `AuditLogWriter` → rollback sạch toàn bộ `grade_sheets`, `grade_items`, `grade_finalizations`, `grade_finalization_items`, `request_deduplications`. |
| **K7 · Hợp đồng `GradingQuery`** | `4.5.1–4.5.3`, `AT13`, `NFR04` | `getGradingStatus`: kiểm tra đủ 4 vai trò hợp lệ (kể cả khi chưa có bảng điểm trả `status = null`) và chặn sai quyền; `getClassGradingSummary`: kiểm tra lọc phạm vi PGV/GV phụ trách/GVHD, chặn Sinh viên, lọc `ReportFilter`, đếm đúng `countsByStatus`, `waitingForGrading` (`FINAL_SUBMITTED`), `waitingForPublication` (`FINALIZED`) và không N+1; `getGradingAssignmentContext`: kiểm tra quyền, không có điểm nháp, trả `INVALID_STATE` khi chưa có bảng. |
| **K8 · Giao diện `UI09`, CSRF, XSS & `CPM01`** | `4.6.1–4.6.2`, `NFR01`, `NFR05`, `UI09` | MockMvc + Spring Security: thiếu/sai CSRF trả `403`; nội dung tên/ghi chú/lý do trả lại chứa `<script>` bị escape hoàn toàn; lỗi trường `400` giữ lại điểm/ghi chú hợp lệ đã nhập kèm `error-summary` trỏ đúng ID ô; mất quyền giữa chừng xóa sạch dữ liệu khỏi phản hồi; hiển thị đúng lý do trả lại và diff điểm trên `CPM01` lớp `L05` (Nhóm 3–8) và lớp `L06` (Nhóm 1–6); xác nhận liên kết 2 chiều `UI07 ↔ UI09`. |
| **K9 · Ranh giới kiến trúc & hồi quy M1** | `4.6.3`, `AGENTS.md` | `ContractSurfaceTest` (`jdeps` + `public-api.txt`) đạt 100%, `ProviderSelectionTest` đạt 100%, toàn bộ 177 ca kiểm thử cũ của `milestone`, `submission`, `feedback` và nền tảng tiếp tục đạt 100%, `npm run build:css` và `node --check` trên `grading-form.js` đạt 0 lỗi. |

---

## 8. Lệnh kiểm chứng dự kiến và tiêu chí bàn giao

Áp dụng sau khi kế hoạch được duyệt (Docker Desktop bật Linux containers / WSL 2, `-Duser.timezone=Asia/Ho_Chi_Minh`):

| Nhóm | Lệnh chạy từ gốc repository |
| --- | --- |
| **A** (Domain & Access) | `.\mvnw.cmd -B -ntp "-Dtest=GradingPolicyTest,GradingAccessTest" test` |
| **B** (Workflow & Handover PostgreSQL) | `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=GradingWorkflowIntegrationTest,GradingHandoverIntegrationTest" test` |
| **C** (Concurrency, Queries & Seed) | `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=GradingConcurrencyIntegrationTest,GradingQueryIntegrationTest,GradingSeedIntegrationTest" test` |
| **D** (CSS, JS & WebMvc) | `npm run build:css`; `node --check src/main/resources/static/js/assessment/grading-form.js`; `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=GradingWebMvcTest,FeedbackWebMvcTest,SubmissionWebMvcTest,WebSecurityTest" test` |
| **E** (Hồi quy toàn M1 & Hợp đồng) | `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=Milestone*Test,Submission*Test,Feedback*Test,Grading*Test,ContractSurfaceTest,ProviderSelectionTest,AssessmentConsumerTest,ConsumerSeedParityTest,DatabaseStartupTest,WebSecurityTest" test` |

**Điểm chờ phối hợp khi tích hợp với M2 & M3 (ngoài phạm vi độc lập M1)**:
- **Với M2 (Nguyễn Đức Vinh)**: ghép `ProjectCommand` thật (`beginGrading`, `recordGradeFinalization`), kiểm tra luồng 6 thật (`UC-027` thay GVHD đặc biệt gọi `GradingAssignmentCommand.transferGradingResponsibility` trên PostgreSQL cùng thứ tự khóa đảo chiều), và cấp tập hồ sơ lớp cho `GradingProjectScope`.
- **Với M3 (Trần Thảo Nhi)**: ghép `RubricQuery.getLockedRubric`, `LecturerQuery`, `ClassQuery`, `AccountQuery`, `AuditLogWriter` thật; kiểm tra mở `UI09` từ `UI02` / `UC-045`, và kiểm thử trình duyệt thủ công trên `UI01` + `UI09`.

**Mốc dừng (Giai đoạn 12 — Chờ phê duyệt bắt buộc)** — Bản kế hoạch **1.0 (`G1`–`G6`)** chưa thay đổi bất kỳ tệp mã nguồn, test, migration hay cấu hình nào. Chỉ bắt đầu triển khai `T1`–`T6` sau khi bạn xác nhận phê duyệt rõ ràng phiên bản kế hoạch này.
