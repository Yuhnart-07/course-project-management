# M1 Assessment · Kế hoạch khắc phục Sub-module 4 (`grading`)

**Phiên bản 1.0 · 29/12/2026 · Sau rà soát độc lập Giai đoạn 16**

**Mục tiêu** — Khắc phục trọn vẹn **5 vấn đề kỹ thuật/UX (`H1`–`H5`)** và lấp đầy **2 khoảng trống kiểm thử (`T_K4`, `T_K7`)** phát hiện qua rà soát độc lập sau đợt triển khai ban đầu của Sub-module 4 (`assessment/grading`), bảo toàn tuyệt đối ranh giới Module 1 và toàn bộ 175/175 ca kiểm thử hiện có.

**Căn cứ** — [Kế hoạch gốc v1.0](2026-12-29-submodule-4-grading.md) (`D0C8C11382E7AB80060D9A89318EEABD7C8FC082EA75723EF878812F16A0422C`) · [Yêu cầu M1 (mục 4.x)](../REQUIREMENTS.md) · [Nghiệm thu M1 (`AT11.2`, `K1`–`K9`)](../../../testing/assessment.md) · [AGENTS.md](../../../../AGENTS.md).

---

## 1. Năm cụm khắc phục mã nguồn & giao diện (`H1`–`H5`)

| Mã | Mức độ | Tệp chịu ảnh hưởng | Vấn đề hiện tại | Phương án khắc phục cụ thể |
| --- | --- | --- | --- | --- |
| **H1** | Trung bình | `assessment/grading/application/GradingViewService.java` | Khi chưa có bảng điểm (`sheetOpt.isEmpty()`), `buildSubmissionInfo` lấy `effectiveClose` từ `sub.closesAt()` (lịch chụp tại lúc nhóm nộp) thay vì `EffectiveSchedule.closesAt()` hiện hành của mốc `FINAL`. Nếu mốc `FINAL` được gia hạn sau khi nhóm nộp bài, thẻ bài nộp hiển thị giờ đóng cũ mâu thuẫn với thông báo chặn bắt đầu chấm. | Trong `buildSubmissionInfo`, khi `sheetOpt.isEmpty()`, truyền và dùng `finalSchedule.closesAt()` hiện hành từ `MilestoneQuery.getEffectiveSchedule(projectId, finalMilestoneId)` (chỉ dùng `sheet.finalEffectiveClosesAt()` sau khi đã khóa chấm). |
| **H2** | Trung bình | `src/main/resources/static/js/assessment/grading-form.js` | `initGradingForm()` gọi `updateRowTotals()` ngay lúc `DOMContentLoaded` và gán `input.setAttribute('aria-invalid', valid ? 'false' : 'true')`. Với ô rỗng đã bị server gắn `aria-invalid="true"` (do thiếu điểm khi chốt hoặc cố xóa trắng ô cũ lúc `review_required = true`), `isStrictScore('') === true` khiến JS xóa mất dấu lỗi a11y/viền đỏ của server. | Tách tham số `updateRowTotals({ preserveServerInvalid: true })` cho lần chạy khởi tạo ban đầu (chỉ tính tổng dự kiến, không ghi đè `aria-invalid="true"` đã có sẵn từ server); chỉ cập nhật lại `aria-invalid` cho chính ô mà người dùng đang nhập trong sự kiện `input`. |
| **H3** | Trung bình | `assessment/grading/presentation/GradingController.java` | Khi `review_required = true` và GVHD mới cố xóa trắng một ô điểm cũ, `GradingDraftWriter` chặn đúng (`VALIDATION_FAILED`) theo quy tắc `G1`, nhưng `GradingController.saveDraft` chưa gắn thông báo lỗi vào đúng `fieldErrors`/`invalidCellIds` của ô bị xóa trắng nên người dùng chỉ thấy banner chung. | Trong `GradingController.saveDraft`, đọc trạng thái hiện hành của bảng điểm (khi `sheet != null && sheet.reviewRequired()`); với từng ô đã có điểm cũ trong DB mà người dùng gửi chuỗi rỗng, gắn `fieldErrors.put("score_" + cellKey, "Không được xóa trắng điểm đã nhập trước khi thay GVHD; hãy xác nhận giữ nguyên hoặc nhập điểm mới.")` và đánh dấu `invalidCellIds.add("score_" + cellKey)` trước khi trả `400`. |
| **H4** | Nhỏ | `assessment/grading/presentation/GradingController.java` | Trên `GET /projects/{projectId}/grading`, hai cờ `?started=1` và `?reopened=1` chưa đối chiếu `view.sheet() != null`, nên mở URL giả mạo trước khi bắt đầu chấm vẫn hiển thị banner thành công. | Chỉ hiển thị banner cho `started=1` và `reopened=1` khi `view.sheet() != null` (đồng bộ với cơ chế đối chiếu của `?saved` và `?finalized`). |
| **H5** | Nhỏ | `assessment/grading/application/GradingDraftWriter.java` | Khi `review_required = true`, nếu GVHD mới đã tích xác nhận rà soát một ô ở lần lưu nháp trước (`reviewed_assignment_id = A_hiện_hành`) rồi bỏ tích ở lần lưu nháp kế tiếp (khi bảng vẫn đang `DRAFT`), backend vẫn giữ `A_hiện_hành` thay vì gỡ dấu rà soát. | Trong nhánh giữ nguyên điểm (`newScore.compareTo(existing.score()) == 0`) của `GradingDraftWriter.save`: nếu `reviewRequired && entry.confirmedReview()` thì đặt `reviewedBy = assignmentId`; ngược lại nếu `reviewRequired && !entry.confirmedReview() && assignmentId.equals(existing.reviewedAssignmentId())` thì đặt `reviewedBy = null` (cho phép GVHD bỏ xác nhận để suy nghĩ lại khi bảng còn `DRAFT`, đồng thời bảo toàn dấu của phân công trước nếu ô đó chưa từng được phân công hiện hành xác nhận). |

---

## 2. Hai nhóm bổ sung kiểm thử (`T_K4`, `T_K7`)

| Mã | Tệp kiểm thử cập nhật | Ca kiểm thử bổ sung |
| --- | --- | --- |
| **T_K4** | `GradingWorkflowIntegrationTest.java` | **Bổ sung `AT11.2` phần 2 trên PostgreSQL thật**: với nhóm 3 thành viên (cần 9 cặp), chèn 8 cặp hợp lệ + 1 bản ghi `grade_items` mang `student_id` của sinh viên ngoài nhóm (`SV_OUTSIDE_ID`, tổng đúng 9 dòng trong `grade_items`) → xác nhận `finalizeGradeSheet` từ chối `VALIDATION_FAILED`, không sinh `grade_finalizations` và giữ nguyên trạng thái `GRADING`/`DRAFT`. |
| **T_K7** | `GradingQueryIntegrationTest.java` | **1) Đo số câu SQL chống N+1 bằng `pg_stat_statements`**: gọi `getClassGradingSummary` khi lớp có 2 hồ sơ so với khi mở rộng lên 20 hồ sơ → xác nhận số câu `SELECT` không tăng theo số lượng hồ sơ.<br>**2) Kiểm tra đầy đủ `ReportFilter`**: lọc theo `status` (`DRAFT`, `FINALIZED`, `PUBLISHED`, chuỗi sai → `VALIDATION_FAILED`), lọc theo `assignmentId` hợp lệ và `assignmentId` ngoài phạm vi (`ACCESS_DENIED`). |
| **T_H1–H5** | `GradingWorkflowIntegrationTest.java`, `GradingHandoverIntegrationTest.java`, `GradingWebMvcTest.java` | - `H1`: gia hạn mốc `FINAL` sau khi nhóm nộp bài, xác nhận `GradingViewService.view()` trả `submissionInfo.effectiveCloseAt()` theo giờ đóng mới sau gia hạn và `canStartGrading == false`.<br>- `H3` & `H4`: trong `GradingWebMvcTest`, thử `POST /draft` xóa trắng điểm cũ khi `review_required = true` → `400`, có lỗi trường chỉ rõ ô `score_{sid}_{cid}` và `aria-invalid="true"`; thử `GET /grading?started=1` khi chưa có bảng điểm → không hiển thị banner thành công.<br>- `H5`: trong `GradingHandoverIntegrationTest`, GVHD mới tích xác nhận 1 ô, lưu nháp 1 (`reviewed_assignment_id = a2`), sau đó bỏ tích ở lần lưu nháp 2 → `reviewed_assignment_id` về `null` và bị chặn chốt cho đến khi xác nhận lại. |

---

## 3. Ranh giới và lệnh kiểm chứng sau khi được phê duyệt

- **Ranh giới**: Chỉ sửa các tệp thuộc `assessment/grading/` (`src/main` và `src/test`), `static/js/assessment/grading-form.js` và ghi nối `docs/modules/assessment/MODULE1.md`. Không chạm `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung hay dấu checkbox trong `REQUIREMENTS.md`.
- **Lệnh kiểm chứng**:
  1. `npm run build:css`; `node --check src/main/resources/static/js/assessment/grading-form.js`
  2. `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=Grading*Test" test`
  3. Hồi quy toàn M1 & hợp đồng: `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=Milestone*Test,Submission*Test,Feedback*Test,SupervisedProjectQueryIntegrationTest,Grading*Test,ContractSurfaceTest,ProviderSelectionTest,AssessmentConsumerTest,ConsumerSeedParityTest,DatabaseStartupTest,WebSecurityTest" test`

**Mốc dừng (Giai đoạn 12 — Chờ phê duyệt)** — Chưa thay đổi bất kỳ tệp mã nguồn, JS hay kiểm thử nào. Chỉ thực thi sau khi bạn xác nhận phê duyệt kế hoạch khắc phục bản **1.0** này.
