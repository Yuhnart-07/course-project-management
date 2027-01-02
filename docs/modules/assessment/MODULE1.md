# Nhật ký tiến độ · Module 1 (`assessment`)

- **Phụ trách**: Trần Huy (`N23DCCN095`)
- **Phạm vi**: xem [đặc tả UC](../../business/modules/assessment.md) và [ca AT](../../testing/assessment.md)
- **Quy tắc ghi**: Nếu tệp này đã tồn tại thì **chỉ ghi nối thêm mục mới, không tạo lại hay ghi đè lịch sử cũ**. Không ghi mật khẩu, token hoặc nội dung `.env`. Xem [AGENTS.md](../../../AGENTS.md).

## Mẫu mục ghi

```markdown
### YYYY-MM-DD HH:mm (+07:00) · <Nhánh/Người thực hiện>
- **Công việc / Mã liên quan**: <Mô tả ngắn · UC-xxx, FRxx, BRxx, ATxx>
- **Tệp tạo/sửa/xóa**: <Đường dẫn và tóm tắt>
- **Ảnh hưởng liên module**: <Không / nêu rõ contracts, V017+, vùng dùng chung hoặc gỡ stub>
- **Kết quả kiểm thử**: <Lệnh đã chạy, số ca đạt/lỗi/bỏ qua hoặc ghi rõ chưa chạy>
- **Việc tiếp theo / cần phối hợp**: <Nội dung>
```

---

## Lịch sử thay đổi

### 2026-12-29 14:20 (+07:00) · Khởi tạo khung nhật ký (Trần Huy)
- **Công việc / Mã liên quan**: Khởi tạo tệp theo dõi tiến độ sau khi hoàn tất nền tảng dùng chung M1–M3 trên máy Huy (Công việc 01–10).
- **Tệp tạo/sửa/xóa**: Tạo `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (nền tảng chung xem tại [biên bản 10 / M3](../../testing/2026-12-29-nen-tang-v1.0-10.md)).
- **Kết quả kiểm thử**: Chưa có mã nghiệp vụ module 1; nền tảng M3 đạt `verify` 26 lớp / 159 ca, Chrome 210/210.
- **Việc tiếp theo / cần phối hợp**: Chờ bắt đầu quy trình yêu cầu và kế hoạch cho các chức năng nghiệp vụ `assessment`.

### 2026-12-29 15:42 (+07:00) · Lập kế hoạch Sub-module 1 `milestone` (Trần Huy)
- **Công việc / Mã liên quan**: Phân tích và chốt kế hoạch triển khai Sub-module 1 `assessment/milestone` · `UC-028`, `UC-029`, `UC-030`, `UC-064`, `UC-069`, `FR08`, `BR11–BR13`, `BR19–BR20`, `AT07`, `AT12.4`, `AT13`, `AT22.13–14`, hợp đồng `MilestoneQuery`.
- **Tệp tạo/sửa/xóa**: Tạo `docs/modules/assessment/plans/2026-12-29-submodule-1-milestone.md`; cập nhật nối thêm `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (giữ nguyên `public-api.txt`, `V001`–`V016`, vùng dùng chung và `DevStubConfiguration`; ghi nhận đề xuất sau này phối hợp Vinh bổ sung query liệt kê hồ sơ lớp vào `ProjectQuery`).
- **Kết quả kiểm thử**: Chưa chạy (mới lập kế hoạch tài liệu, chưa sửa mã nguồn).
- **Việc tiếp theo / cần phối hợp**: Huy xác nhận bắt đầu triển khai Giai đoạn 1 (Domain & Persistence) của Sub-module 1 `milestone`.

### 2026-12-29 16:16 (+07:00) · Hoàn tất triển khai Sub-module 1 `milestone` (Trần Huy)
- **Công việc / Mã liên quan**: Triển khai xuyên suốt cả 5 giai đoạn của kế hoạch `2026-12-29-submodule-1-milestone.md` · `UC-028`, `UC-029`, `UC-030`, `UC-064`, `UC-069`, `FR08`, `BR11–BR13`, `BR19–BR20`, `AT07.1–2`, `AT07.5–11`, `AT07.13–14`, `AT07.16`, `AT12.4`, `AT13.1`, `AT13.3`, hợp đồng `MilestoneQuery`.
- **Tệp tạo/sửa/xóa**:
  - Domain & Persistence (`src/main/java/vn/edu/ptit/courseproject/assessment/milestone/`): `domain/{ExtensionKind,MilestoneEntity,MilestoneExtensionEntity,MilestoneSchedulePolicy}.java`, `infrastructure/persistence/{JpaMilestoneRepository,JpaMilestoneExtensionRepository,AssessmentMilestoneReadDao,JdbcClassProjectDirectory}.java`, `infrastructure/MilestoneConfiguration.java`.
  - Application: `application/{ClassProjectDirectory,MilestoneQueryService,MilestoneService}.java`, `application/dto/{InvalidMilestoneFields,MilestoneInput,MilestoneExtensionInput,MilestoneView,MilestoneExtensionView,MilestoneTrackingView,ProjectMilestoneView,ProjectBrief}.java`.
  - Presentation & UI: `presentation/{MilestoneController,ProjectMilestoneController}.java`, `presentation/form/{MilestoneForm,MilestoneExtensionForm}.java`, `src/main/resources/templates/assessment/milestone/{list,form,detail,extend,project-schedule}.html`, `fragments/extension-history.html`, `src/main/resources/static/js/assessment/milestone-form.js`.
  - Tests (`src/test/java/vn/edu/ptit/courseproject/assessment/milestone/`): `support/MilestoneTestSupport.java`, `domain/MilestoneSchedulePolicyTest.java`, `application/{MilestoneQueryIntegrationTest,MilestoneServiceIntegrationTest}.java`, `presentation/MilestoneWebMvcTest.java`.
  - Nhật ký: ghi nối thêm `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không. Giữ nguyên `V001`–`V016`, `public-api.txt`, `DevStubConfiguration` và toàn bộ vùng dùng chung (`config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`). `MilestoneConfiguration` dùng `DeferredImportSelector` + `@ConditionalOnBean` cho các hợp đồng M2/M3 và `RegisteredViaBeansOnly` cho 2 controller; không dùng `@Primary`. Ghi nhận đề xuất sau này phối hợp Vinh bổ sung query liệt kê hồ sơ theo lớp vào `ProjectQuery` (để thay adapter `JdbcClassProjectDirectory`).
- **Kết quả kiểm thử**:
  - `npm run build:css` → Tailwind v4.3.5 hoàn tất (68 ms).
  - `.\mvnw.cmd -B -ntp "-Dtest=MilestoneSchedulePolicyTest,MilestoneQueryIntegrationTest,MilestoneServiceIntegrationTest,MilestoneWebMvcTest,ContractSurfaceTest,ProviderSelectionTest,AssessmentConsumerTest,DatabaseStartupTest,WebSecurityTest,SemesterExampleTest" test` → **49/49 đạt (0 lỗi, 0 bỏ qua)**:
    - `MilestoneSchedulePolicyTest`: 7/7
    - `MilestoneQueryIntegrationTest`: 3/3
    - `MilestoneServiceIntegrationTest`: 7/7
    - `MilestoneWebMvcTest`: 2/2
    - `ContractSurfaceTest` (`jdeps` + `public-api.txt`): 2/2
    - `ProviderSelectionTest`: 2/2
    - `AssessmentConsumerTest`: 3/3
    - `DatabaseStartupTest` (`ddl-auto=validate`, PostgreSQL 18.7): 2/2
    - `WebSecurityTest`: 16/16
    - `SemesterExampleTest`: 5/5
  - Lưu ý giới hạn: chưa chạy kiểm thử trình duyệt thủ công trên profile `dev` do `DevStubConfiguration` chưa có đủ `AccountQuery`, `AuditLogWriter`, `BusinessExceptionCommand` từ M2/M3; toàn bộ luồng MVC/CSRF/XSS/phân quyền đã được kiểm chứng qua `MilestoneWebMvcTest`.
- **Việc tiếp theo / cần phối hợp**:
  - Chuyển sang Sub-module 2 của Module 1 (`submission` — nộp bài, phiên bản, kiểm tra điều kiện nộp, tải tệp, `SubmissionQuery`).
  - Khi M2/M3 hoàn thành provider thật (hoặc thống nhất bổ sung method vào `ProjectQuery`), thay `JdbcClassProjectDirectory` và gỡ `MilestoneQueryStub` trong `DevStubConfiguration`.

### 2026-12-29 16:55 (+07:00) · Khắc phục milestone M1 theo kế hoạch 1.0 (Trần Huy, nhánh main)

- **Công việc** · Thực hiện năm giai đoạn trong [kế hoạch đã duyệt](plans/2026-12-29-milestone-khac-phuc-m1.md). Đối chiếu lịch chung/riêng theo giá trị hiệu lực, kiểm tra hạn và giờ đóng sau thay đổi, đánh giá từng mốc khi xử lý phân công muộn và thêm thao tác xác minh lịch hiện hành trên UI08. Kiểm tra lại hồ sơ, phân công, ngoại lệ và lịch mà giảng viên vừa xem trước khi ghi. Gia hạn đúng hạn còn thiếu căn cứ được lưu, ngoại lệ tiếp tục mở.
- **Mã liên quan** · UC-028, UC-029, UC-030, UC-064, UC-069, FR08, BM08, BR11–BR13, BR19–BR20, NFR05, NFR08. Đối chiếu AT07, AT12.4, AT13 và phần việc M1 của AT18, AT22.13–14. Kiểm thử phục hồi lịch, phân quyền, nhất quán và rollback theo mức ghi bên dưới.
- **Tệp sửa** · Trong Java M1, `domain/MilestoneSchedulePolicy.java`, `application/MilestoneService.java`, `application/MilestoneQueryService.java`, `application/dto/MilestoneExtensionInput.java`, `infrastructure/persistence/AssessmentMilestoneReadDao.java`, `presentation/MilestoneController.java`, `presentation/form/MilestoneExtensionForm.java`. Trong giao diện, `detail.html`, `extend.html` dưới `templates/assessment/milestone/` và `static/js/assessment/milestone-form.js`. Trong cây test M1, `MilestoneSchedulePolicyTest.java`, `MilestoneServiceIntegrationTest.java`, `MilestoneWebMvcTest.java`, `MilestoneTestSupport.java`.
- **Tệp mới** · `application/dto/OpportunityReview.java`, `presentation/form/OpportunityVerificationForm.java`, `templates/assessment/milestone/verify-opportunity.html` và `templates/assessment/milestone/fragments/opportunity-evidence.html`. Ghi nối nhật ký này.
- **Ảnh hưởng liên module** · Không thay đổi `contracts/`, migration, vùng dùng chung hoặc stub. Vẫn dùng hợp đồng hiện có để đọc dữ liệu và ghi ngoại lệ/audit. Fake test khóa lớp và kiểm tra đúng một dòng cập nhật ngoại lệ. Cần xác minh cơ chế khóa của provider thật khi tích hợp.
- **Kết quả kiểm thử** · Ca hồi quy ban đầu tái hiện lỗi bỏ qua gia hạn chung, sửa cuối kỳ xuống dưới lịch nhóm và giải quyết ngoại lệ chỉ sau khi kéo dài cuối kỳ. `npm run build:css` thành công. Lượt cuối `.\mvnw.cmd -B -ntp "-Dtest=MilestoneSchedulePolicyTest,MilestoneServiceIntegrationTest,MilestoneQueryIntegrationTest,MilestoneWebMvcTest,AssessmentConsumerTest,ContractSurfaceTest,ProviderSelectionTest" test` đạt **38/38, 0 lỗi, 0 bỏ qua**. Phân bố 9 miền, 16 ghi/giao dịch PostgreSQL 18.7, 3 truy vấn, 3 MockMvc và 7 kiểm thử hợp đồng. Hai thứ tự ghi đã được thử trên PostgreSQL với fake M2/M3. Nhật ký lệnh tại `target/milestone-m1-fix-final.log`.
- **Việc tiếp theo / cần phối hợp** · Thử UI07/UI08 trong trình duyệt khi có UI01 và các provider thật. Kiểm tra cạnh tranh với xác nhận Không hoàn thành và khóa hồ sơ theo AT07.4, AT22.13–14 trên bản tích hợp. Thời điểm bắt đầu phân công hiện hành chưa chứng minh lần đầu có quyền nộp nếu từng thay GVHD. Khi lịch và bài đã ghi chưa đủ căn cứ, giữ ngoại lệ mở và phối hợp M2 xác nhận nguồn thời điểm. Thay adapter đọc hồ sơ và xử lý stub ở đợt phối hợp riêng.

### 2026-12-29 17:28 (+07:00) · Submission M1, phiên bản 1.1 (Codex, nhánh main)

- **Căn cứ** · Người dùng xác nhận duyệt bản 1.1 trong phiên này. SHA-256 kế hoạch `51BAB779DB23DE31EBF366682B83D2F81FF005D9B4562ABB4C11384B44761D89`. Thực hiện trên checkout hiện tại theo giới hạn §2 của kế hoạch.
- **Công việc** · Triển khai UC-031–034, UC-049–051, FR09, BM09, UI07, BR11–BR14, BR19–BR20, BR24. Đối chiếu AT07–09, AT12.4, AT13–14, AT17, AT21 và AT22. Tách kiểm tra quyền, dịch vụ chuẩn bị tệp, giao dịch, lịch sử và thống kê. Dùng khóa giao dịch theo định danh yêu cầu để bảo vệ cùng khóa giữa hai phạm vi lớp.
- **Tệp mới** · Dưới `assessment/submission`, tạo `application/{SubmissionAccess,SubmissionFingerprint,SubmissionHistoryService,SubmissionProjectScope,SubmissionQueryService,SubmissionService,SubmissionWriter}.java`, `application/dto/{SubmissionInput,SubmissionReceipt}.java`, `domain/SubmissionPolicy.java`, `infrastructure/SubmissionConfiguration.java`, `infrastructure/persistence/{SubmissionReadDao,SubmissionRepository}.java`, `presentation/SubmissionController.java`, `presentation/form/SubmissionForm.java` và `presentation/viewmodel/SubmissionPage.java`. Tạo `templates/assessment/submission/detail.html`, hai fragment biểu mẫu/lịch sử và `static/js/assessment/submission-form.js`.
- **Tệp sửa** · Hai lớp kho tệp `LocalSubmissionStorage`, `SubmissionPublication` xác minh tệp trước tải và kiểm tra bằng chứng giao dịch chưa rõ trước ghi lại. `ProjectMilestoneController` và `project-schedule.html` thêm liên kết theo khả dụng. Test tạo dưới `assessment/submission/{application,domain,presentation,support}`. Bổ sung đọc nhóm trong fake `MilestoneTestSupport`.
- **Ảnh hưởng liên module** · Không đổi `contracts/`, cấp migration, vùng dùng chung hoặc cấu hình stub. Dùng hợp đồng M2 cho trạng thái và M3 cho nhật ký. Provider công khai của `SubmissionQuery` trong lượt kiểm chứng được ghép qua fake tập hồ sơ ở test.
- **Kiểm thử đến thời điểm ghi** · Hai lớp `SubmissionAccessTest,SubmissionPolicyTest` đạt 5/5, 0 lỗi, 0 bỏ qua. Build CSS thành công. Lượt ghép PostgreSQL đầu phát hiện thứ tự nạp bean kiểm thử. Sau khi điều chỉnh, `SubmissionQueryIntegrationTest` đạt 2/2 trong lượt đầu; các lớp kế tiếp cho thấy context cũ giữ cổng container đã dừng. Đã sửa vòng đời context và đang chạy lại nhóm bị ảnh hưởng.
- **Cần phối hợp** · M2 cung cấp tập hồ sơ được phép thống kê, xác minh phiên bản và khóa hồ sơ/phân công. M3 cung cấp UI01 và điều kiện khóa lớp, tài khoản, nhật ký. Đối chiếu stub, AT16 và các ca qua provider thật khi tích hợp.

### 2026-12-29 17:32 (+07:00) · Submission M1, kiểm chứng và đối chiếu (Codex, nhánh main)

- **Công việc** · Đối chiếu UC-031–034, UC-049–051, FR09, BM09, UI07, BR11–BR14, BR19–BR20, BR24 với kế hoạch 1.1. Hoàn thiện thông báo rỗng và biên nhận UI07, trả ID bài dạng chuỗi để trình duyệt giữ đúng giá trị bigint. Bổ sung và sửa ca quyền GVHD bị thay, gia hạn riêng, rollback audit, thiếu mốc cuối kỳ, chuyển danh tính trong MockMvc và vòng đời Testcontainers.
- **Tệp sửa** · `SubmissionController.java`, `detail.html`, `SubmissionTestSupport.java`, `SubmissionAccessTest.java`, `SubmissionServiceIntegrationTest.java`, `SubmissionQueryIntegrationTest.java`, `SubmissionWebMvcTest.java` và `SubmissionHttpIntegrationTest.java`. Ghi nối nhật ký này.
- **Ảnh hưởng liên module** · Không đổi `contracts/`, cấp migration, sửa vùng dùng chung hoặc gỡ stub. Giá trị thống kê thực tế còn phụ thuộc tập hồ sơ đã lọc của M2. M1 giữ cổng đọc nội bộ và xác minh `SubmissionQuery` bằng fixture PostgreSQL.
- **Kết quả kiểm thử** · `npm run build:css`, `node --check src/main/resources/static/js/assessment/submission-form.js` và `git diff --check` đạt. Maven Wrapper chạy với `-o -B -ntp -Dmaven.repo.local=C:/Users/tiger/.m2/repository -Duser.timezone=Asia/Ho_Chi_Minh` cùng PostgreSQL 18.7 qua Docker WSL 2. Lượt nhóm A–F và `DockerStorageStartupTest` tại `target/submission-m1-verify.log` chạy 98 ca, đạt 97, lỗi 1, bỏ qua 0 do fixture MockMvc mất danh tính khi chuyển sang gọi service. Lượt kiểm tra lại `SubmissionServiceIntegrationTest,SubmissionWebMvcTest,SubmissionHttpIntegrationTest,ContractSurfaceTest` đạt 8/8 tại `target/submission-m1-recheck.log`. Lượt `SubmissionAccessTest,SubmissionServiceIntegrationTest` đạt 6/6 tại `target/submission-m1-domain-final.log`. Lượt `SubmissionQueryIntegrationTest,ConsumerSeedParityTest,SeedStorageTest` đạt 9/9 tại `target/submission-m1-query-seed.log`. Lấy kết quả cuối của từng lớp, qua 25 lớp có **107 ca đạt, 0 lỗi, 0 bỏ qua**.
- **Đối chiếu yêu cầu** · Nhóm 2.1 và 2.3 có bằng chứng quyền đối tượng, tải bản cũ, escape, CSRF và HTTP 413. Nhóm 2.2 có bằng chứng biên lịch, gia hạn riêng và chuyển trạng thái cuối kỳ. Nhóm 2.4 có bằng chứng gửi lặp, hai người cùng nộp và rollback audit. Ca nền tảng kho kiểm tra thêm phục hồi theo bằng chứng giao dịch. Nhóm 2.5 có bằng chứng ba phương thức qua interface với fake phạm vi, số nhóm chưa nộp, bản mới nhất, lọc, giờ đóng và mốc cuối kỳ bị thiếu. Nhóm 2.6 có bằng chứng build, HTTP thật, khởi động và dữ liệu seed. Tự rà soát giai đoạn 16 trên phạm vi đã kiểm thử.
- **Còn chờ** · Chưa đủ bằng chứng cho nghiệm thu trọn bộ K1–K11. Cần ghép provider thật và tập hồ sơ M2, xác minh thứ tự khóa của chủ dữ liệu, chạy các nhánh cạnh tranh với bắt đầu chấm và xác nhận Không hoàn thành, UI01/UI07 trên trình duyệt theo vai trò và AT16 phục hồi cả hai kho. Mẫu nguồn chỉ dẫn đối chiếu thực tế tại bản kế hoạch đã duyệt. Trạng thái hiện tại là triển khai và có bằng chứng độc lập M1, đang chờ nghiệm thu tích hợp.

### 2026-12-29 20:58 (+07:00) · Lập kế hoạch Sub-module 3 `feedback` (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Phân tích hệ thống, bổ sung đặc tả yêu cầu mục `3.x` và lập kế hoạch triển khai phiên bản 1.0 cho Sub-module 3 `assessment/feedback` (Hướng dẫn và phản hồi) · `UC-035`, `UC-036`, `UC-048`, `FR10`, `FR12`, `BM10`, `BM12`, `UI07`, `BR09`, `BR11`, `BR13`, `BR19–BR20`, `BR24`, `AT12.4`, `AT13`, `AT17`, `AT21`.
- **Tệp tạo/sửa/xóa**:
  - Tạo [2026-12-29-submodule-3-feedback.md](plans/2026-12-29-submodule-3-feedback.md).
  - Nối thêm mục `3.x` (`assessment/feedback`) vào [REQUIREMENTS.md](REQUIREMENTS.md) (giữ nguyên toàn bộ mục `2.x` và trạng thái checkbox cũ).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không. Giữ nguyên `contracts/`, `public-api.txt`, migration `V001`–`V016`, vùng dùng chung và `DevStubConfiguration`; chỉ gọi hợp đồng đã công khai (`AccountQuery`, `ClassQuery`, `AuditLogWriter`, `ProjectQuery`, `GroupQuery`, `AssignmentQuery`) và tái dùng bảng `feedbacks`, `request_deduplications` (`V011`). Ghi nhận đề xuất sau này phối hợp Vinh nếu cần mở rộng `AssignmentQuery` để hiện chuỗi nhiều lượt thay GVHD cũ trên `UC-048`.
- **Kết quả kiểm thử**: Chưa chạy (mới lập tài liệu yêu cầu và kế hoạch, chưa thay đổi mã nguồn thực thi).
- **Việc tiếp theo / cần phối hợp**: Chờ Trần Huy duyệt kế hoạch phiên bản 1.0 và 4 quyết định thiết kế (`F1`–`F4`) trước khi bắt đầu triển khai giai đoạn `T1`.

### 2026-12-29 21:08 (+07:00) · Cập nhật kế hoạch Sub-module 3 `feedback` bản 1.1 sau đối chiếu hệ thống đại học (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Tra cứu thực tế cổng đồ án/LMS các trường đại học (Moodle, Canvas SpeedGrader tại Iowa State/UIUC, Gradescope, Edinburgh EUCLID & HPP, Manchester eProg, Open University PGR Manager, NUS/NTU FYP Portal, PTIT/UIT/UEF) để thẩm định và chốt `F1`–`F4` · `UC-035`, `UC-036`, `UC-048`, `FR10`, `FR12`, `BM10`, `UI07`, `BR24`, `AT13`, `AT21`.
- **Tệp tạo/sửa/xóa**:
  - Cập nhật [2026-12-29-submodule-3-feedback.md](plans/2026-12-29-submodule-3-feedback.md) lên phiên bản 1.1 (thêm bảng đối chiếu thực tế, bổ sung banner bản mới hơn + bộ chuyển nhanh phiên bản cùng mốc ở `F1`, và nhãn `Giảng viên hướng dẫn trước đó` khi `feedback.lecturerId` khác phân công hiện hành/cuối cùng ở `F4`).
  - Cập nhật mục chốt `F1`–`F4` trong [REQUIREMENTS.md](REQUIREMENTS.md) (giữ nguyên toàn bộ checkbox).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không. Toàn bộ bổ sung từ đối chiếu thực tế đều tính từ dữ liệu M1 và hợp đồng `AssignmentQuery` hiện có; không đổi `contracts/`, `V001`–`V016`, vùng dùng chung hay `DevStubConfiguration`.
- **Kết quả kiểm thử**: Chưa chạy (mới cập nhật tài liệu kế hoạch bản 1.1).
- **Việc tiếp theo / cần phối hợp**: Chờ Trần Huy xác nhận bắt đầu triển khai `T1`–`T6` theo kế hoạch phiên bản 1.1.

### 2026-12-29 21:17 (+07:00) · Hoàn tất triển khai Sub-module 3 `feedback` theo kế hoạch v1.1 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Triển khai xuyên suốt `T1`–`T6` của kế hoạch [2026-12-29-submodule-3-feedback.md](plans/2026-12-29-submodule-3-feedback.md) phiên bản 1.1 (`F1`–`F4`) · `UC-035`, `UC-036`, `UC-048`, `FR10`, `FR12`, `BM10`, `BM12`, `UI07`, `BR09`, `BR11`, `BR13`, `BR19–BR20`, `BR24`, `AT12.4`, `AT13`, `AT17`, `AT21`.
- **Tệp tạo mới**:
  - Domain & Application (`src/main/java/vn/edu/ptit/courseproject/assessment/feedback/`): `domain/FeedbackPolicy.java`, `application/{FeedbackAccess,FeedbackFingerprint,FeedbackWriter,FeedbackService,FeedbackQueryService,SupervisedProjectQueryService}.java`, `application/dto/{FeedbackInput,FeedbackItem,FeedbackReceipt,SubmissionFeedbackView,SupervisedProjectView}.java`.
  - Infrastructure & Presentation (`assessment/feedback/`): `infrastructure/persistence/FeedbackRepository.java`, `infrastructure/FeedbackConfiguration.java`, `presentation/{FeedbackController,SupervisedProjectController}.java`, `presentation/form/FeedbackForm.java`, `presentation/viewmodel/{FeedbackPage,SupervisedProjectPage}.java`.
  - Cổng một chiều tại `submission`: `src/main/java/vn/edu/ptit/courseproject/assessment/submission/application/SubmissionFeedbackCounter.java`.
  - Template & JS: `src/main/resources/templates/assessment/feedback/{project-detail,version-feedbacks}.html`, `fragments/{feedback-list,feedback-form,registration-history}.html`, `src/main/resources/static/js/assessment/feedback-form.js`.
  - Kiểm thử (`src/test/java/vn/edu/ptit/courseproject/assessment/feedback/`): `support/FeedbackTestSupport.java`, `domain/FeedbackPolicyTest.java`, `application/{FeedbackAccessTest,FeedbackServiceIntegrationTest,FeedbackConcurrencyIntegrationTest,SupervisedProjectQueryIntegrationTest}.java`, `presentation/FeedbackWebMvcTest.java`.
- **Tệp sửa (trong phạm vi M1)**:
  - `assessment/submission/presentation/{SubmissionController,viewmodel/SubmissionPage}.java`, `templates/assessment/submission/{detail,fragments/version-history}.html` (nối liên kết hai chiều `Hồ sơ & nhóm` và cột `Phản hồi (N)` qua `ObjectProvider<SubmissionFeedbackCounter>` tương thích ngược).
  - `src/test/java/vn/edu/ptit/courseproject/assessment/milestone/support/MilestoneTestSupport.java` (cài đặt `getLockedMembers`, `getProjectHistory`, `getFinalAssignment` và quyền đọc lịch sử cho GVHD cuối cùng).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không. `git status` xác nhận không có tệp nào ngoài `assessment/` bị chạm. Giữ nguyên `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung (`config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`), không dùng `@Primary`, không thay đổi checkbox trong `REQUIREMENTS.md`.
- **Kết quả kiểm thử**:
  - `npm run build:css` → Tailwind v4.3.5 hoàn tất (64 ms).
  - `node --check src/main/resources/static/js/assessment/feedback-form.js` → đạt (0 lỗi).
  - `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=MilestoneSchedulePolicyTest,MilestoneQueryIntegrationTest,MilestoneServiceIntegrationTest,MilestoneWebMvcTest,SubmissionAccessTest,SubmissionPolicyTest,SubmissionServiceIntegrationTest,SubmissionQueryIntegrationTest,SubmissionWebMvcTest,SubmissionHttpIntegrationTest,FeedbackPolicyTest,FeedbackAccessTest,FeedbackServiceIntegrationTest,FeedbackConcurrencyIntegrationTest,SupervisedProjectQueryIntegrationTest,FeedbackWebMvcTest,ContractSurfaceTest,ProviderSelectionTest,AssessmentConsumerTest,DatabaseStartupTest,WebSecurityTest,ConsumerSeedParityTest" test` → **100/100 đạt (0 lỗi, 0 bỏ qua)** qua 22 lớp:
    - `feedback` (25/25): `FeedbackPolicyTest` 4/4, `FeedbackAccessTest` 6/6, `FeedbackServiceIntegrationTest` 6/6, `FeedbackConcurrencyIntegrationTest` 3/3, `SupervisedProjectQueryIntegrationTest` 3/3, `FeedbackWebMvcTest` 3/3.
    - `milestone` (31/31): `MilestoneSchedulePolicyTest` 9/9, `MilestoneQueryIntegrationTest` 3/3, `MilestoneServiceIntegrationTest` 16/16, `MilestoneWebMvcTest` 3/3.
    - `submission` (15/15): `SubmissionPolicyTest` 3/3, `SubmissionAccessTest` 3/3, `SubmissionServiceIntegrationTest` 3/3, `SubmissionQueryIntegrationTest` 3/3, `SubmissionWebMvcTest` 2/2, `SubmissionHttpIntegrationTest` 1/1.
    - Hợp đồng & tích hợp nền tảng (29/29): `ContractSurfaceTest` 2/2, `ProviderSelectionTest` 2/2, `AssessmentConsumerTest` 3/3, `ConsumerSeedParityTest` 4/4, `DatabaseStartupTest` 2/2, `WebSecurityTest` 16/16.
  - Lưu ý giới hạn: chưa chạy kiểm thử trình duyệt thủ công trên profile `dev` do chưa có `UI01` và các provider thật từ M2/M3.
- **Việc tiếp theo / cần phối hợp**:
  - Chuyển sang **Sub-module 4 (`assessment/grading` · Chấm điểm · `UC-039`–`UC-041`, `FR11`, `UI09`)** và **Sub-module 5 (`assessment/publication` · Kiểm tra & công bố · `UC-038`, `UC-055`, `UC-056`, `FR11`, `UI10`)**.
  - Khi tích hợp M2/M3: kiểm tra luồng mở `UC-048` từ `UI02`/`UC-045` của M3, xác minh khóa thật từ provider M2/M3, và thống nhất nếu cần mở rộng `AssignmentQuery` để liệt kê chuỗi nhiều lượt thay GVHD cũ trên `UC-048`.

### 2026-12-29 21:46 (+07:00) · Lập kế hoạch khắc phục Sub-module 3 `feedback` bản 1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Rà soát độc lập mã nguồn và độ phủ kiểm thử Sub-module 3, lập kế hoạch khắc phục 5 điểm kỹ thuật/giao diện và 3 khoảng trống kiểm thử so với ma trận `K1`–`K8` · `UC-035`, `UC-036`, `UC-048`, `FR10`, `FR12`, `BM10`, `UI07`, `AT13`, `AT21`.
- **Tệp tạo/sửa/xóa**:
  - Tạo [2026-12-29-feedback-khac-phuc-m1.md](plans/2026-12-29-feedback-khac-phuc-m1.md).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (chỉ lập kế hoạch khắc phục trong phạm vi nội bộ `assessment/feedback`).
- **Kết quả kiểm thử**: Chưa chạy thêm (chưa sửa mã nguồn thực thi, chờ duyệt kế hoạch khắc phục).
- **Việc tiếp theo / cần phối hợp**: Chờ Trần Huy duyệt kế hoạch khắc phục bản 1.0 để triển khai 5 cụm sửa & kiểm chứng trước khi chốt Sub-module 3.

### 2026-12-29 21:52 (+07:00) · Hoàn tất khắc phục Sub-module 3 `feedback` theo kế hoạch v1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Thực hiện đủ 5 cụm công việc trong [2026-12-29-feedback-khac-phuc-m1.md](plans/2026-12-29-feedback-khac-phuc-m1.md) · `UC-035`, `UC-036`, `UC-048`, `FR10`, `FR12`, `BM10`, `UI07`, `K1`–`K8`, `AT13`, `AT17`, `AT21`.
- **Tệp sửa / tạo mới (chỉ trong phạm vi M1)**:
  - Java: `assessment/feedback/application/{FeedbackWriter,SupervisedProjectQueryService}.java`, `application/dto/SupervisedProjectView.java`, `presentation/{FeedbackController,SupervisedProjectController}.java`.
    - Đồng bộ `FeedbackWriter.write` khóa & kiểm tra `request_deduplications` trước `assignmentId` (§16.8).
    - Cấp lại `requestKey` UUID hợp lệ trong `FeedbackController` khi `requestKey` gửi lên bị hỏng sau `400`; áp dụng nhất quán cờ `submissionAvailable` cho `tabs`, `navLinks`, `crumbs` và các nút tải/quay lại.
    - Tách rõ `latestFeedbackCount` (số phản hồi của bản mới nhất) và `feedbackCount` (tổng phản hồi toàn mốc) trong `SupervisedProjectView` & `SupervisedProjectQueryService` (1 truy vấn gộp `countBySubmissionIds`, không N+1).
    - Bỏ dòng `"Trạng thái hồ sơ"` lặp lại trong `projectDetails` trên `SupervisedProjectController`.
  - Template & JS: `templates/assessment/feedback/{version-feedbacks,project-detail}.html` (bỏ banner trùng của GVHD cuối cùng, ẩn nút tải/danh sách khi `!submissionAvailable`, tách rõ hiển thị `vN: X phản hồi` và `Tổng mốc: Y phản hồi`), `static/js/assessment/feedback-form.js` (đổi `.text-danger` → `.error`/`.muted`, thêm `pageshow` chống kẹt nút gửi khi Back/bfcache).
  - Kiểm thử: cập nhật `FeedbackWebMvcTest.java` (ca `409` cho `VERSION_CONFLICT`, `DUPLICATE_REQUEST_CONFLICT`, `DEADLINE_VIOLATION`; ca `400` tham số thừa & `requestKey` 101 ký tự; khẳng định banner chỉ đọc xuất hiện đúng 1 lần; ca `?page=1` trên `UC-048` + `v2: 0 phản hồi` / `Tổng mốc: 1 phản hồi`), `FeedbackConcurrencyIntegrationTest.java` (3 ca cạnh tranh 2 giao dịch khóa thật trên PostgreSQL 18.7: thay GVHD, khóa chấm, gia hạn mốc + replay sau thay rồi gán lại), và tạo mới `FeedbackSeedIntegrationTest.java` (đọc dữ liệu `CPM01` thật ở lớp `L05` và `L06`).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không. `git status` xác nhận không có tệp nào ngoài `assessment/` bị chạm, `git diff --check` sạch. Giữ nguyên `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung, không dùng `@Primary`, không đổi checkbox trong `REQUIREMENTS.md`.
- **Kết quả kiểm thử**:
  - `npm run build:css` → Tailwind v4.3.5 hoàn tất (70 ms).
  - `node --check src/main/resources/static/js/assessment/feedback-form.js` → đạt (0 lỗi).
  - Hồi quy 29 lớp (`-Duser.timezone=Asia/Ho_Chi_Minh`, PostgreSQL 18.7 Testcontainers + MockMvc): lượt đầu 145/146 (chỉ `FeedbackWebMvcTest` lỗi fixture do thiếu `expectedAssignmentId = 502L` và tiền tố `v2.` của `SubmissionService.submit`); sau khi cập nhật fixture và chạy lại `FeedbackWebMvcTest` đạt **4/4**. Kết quả cuối cùng qua 29 lớp: **146/146 đạt (0 lỗi, 0 bỏ qua)**:
    - `feedback` (**30/30**): `FeedbackAccessTest` 6/6, `FeedbackConcurrencyIntegrationTest` 5/5, `FeedbackSeedIntegrationTest` 2/2, `FeedbackServiceIntegrationTest` 6/6, `SupervisedProjectQueryIntegrationTest` 3/3, `FeedbackPolicyTest` 4/4, `FeedbackWebMvcTest` 4/4.
    - `milestone` (**31/31**): `MilestoneQueryIntegrationTest` 3/3, `MilestoneServiceIntegrationTest` 16/16, `MilestoneSchedulePolicyTest` 9/9, `MilestoneWebMvcTest` 3/3.
    - `submission` (**48/48**): `SubmissionAccessTest` 3/3, `SubmissionFailureIntegrationTest` 4/4, `SubmissionQueryIntegrationTest` 4/4, `SubmissionRaceIntegrationTest` 7/7, `SubmissionReplayIntegrationTest` 3/3, `SubmissionServiceIntegrationTest` 15/15, `SubmissionPolicyTest` 3/3, `SubmissionHttpIntegrationTest` 5/5, `SubmissionWebMvcTest` 4/4.
    - Hợp đồng & nền tảng (**37/37**): `AcademicConsumerTest` 2/2, `AssessmentConsumerTest` 3/3, `ContractSurfaceTest` 2/2, `ProviderSelectionTest` 2/2, `RegistrationConsumerTest` 2/2, `SharedTypesTest` 4/4, `ConsumerSeedParityTest` 4/4, `DatabaseStartupTest` 2/2, `WebSecurityTest` 16/16.
  - Giới hạn còn chờ tích hợp: kiểm thử trình duyệt thật `UI07` sau khi M3 có `UI01`/`UI02`, xác minh cơ chế khóa thật từ provider M2/M3, và phối hợp mở rộng `AssignmentQuery` nếu cần hiện chuỗi nhiều lượt thay GVHD cũ trên `UC-048`.
- **Việc tiếp theo / cần phối hợp**: Sub-module 3 (`feedback`) đã đủ điều kiện chốt độc lập M1; sẵn sàng chuyển sang lập kế hoạch cho **Sub-module 4 (`assessment/grading` · Chấm điểm · `UC-039`–`UC-041`, `UI09`)**.


### 2026-12-29 22:02 (+07:00) · Hoàn tất khắc phục Sub-module 2 `submission` theo kế hoạch v1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Khép lại toàn bộ 5 giai đoạn của [2026-12-29-submission-khac-phuc-m1.md](plans/2026-12-29-submission-khac-phuc-m1.md), xử lý `S01`–`S06` và đối chiếu `K1`–`K11` · `UC-031`–`UC-034`, `UC-049`–`UC-051`, `FR09`, `BR11`–`BR14`, `BR19`–`BR20`, `BR24`, `BM09`, `BM12`, `UI07`, `AT01`, `AT09`–`AT12`, `AT16`, `AT20`.
- **Tệp tạo mới / cập nhật (chỉ trong phạm vi M1)**:
  - **Khắc phục `S01`–`S06` trong `src/main/java/vn/edu/ptit/courseproject/assessment/submission/`**:
    - `S01` (căn cứ phân công): cập nhật `application/dto/SubmissionInput.java`, `presentation/form/SubmissionForm.java`, `domain/SubmissionPolicy.java`, `application/{SubmissionFingerprint,SubmissionHistoryService,SubmissionService,SubmissionWriter}.java`, `presentation/SubmissionController.java`, `templates/assessment/submission/fragments/submission-form.html` — truyền và kiểm tra `expectedAssignmentId` dưới khóa kết hợp khóa chống lặp `v2.<UUID>` (giữ tương thích đọc/replay cho khóa cũ hợp lệ đã ghi).
    - `S02` (cô lập bằng chứng hỏng): tạo `infrastructure/storage/SubmissionPendingEvidence.java` và cập nhật `infrastructure/storage/{LocalSubmissionStorage,SubmissionPublication}.java` — định vị bằng chứng mới theo dấu phạm vi (`actor`, `operation`, `key`) dạng `.pending-v2`, bảo toàn khả năng phục hồi `recover(String)` và không xóa bằng chứng chưa rõ kết quả.
    - `S03` (chống sai biên nhận): cập nhật `application/SubmissionService.java` và `infrastructure/persistence/SubmissionRepository.java` — kiểm chứng chặt quyền, dấu yêu cầu, metadata hàng lưu, `version_no`, checksum đầu vào và tệp trên đĩa trước khi trả receipt.
    - `S04` (log an toàn): loại `storageKey`/khóa kho và dữ liệu nhận dạng khỏi các cảnh báo kho trong `LocalSubmissionStorage` và `SubmissionPublication`.
    - `S05` (đọc lịch theo tập): tạo `application/SubmissionScheduleReader.java`, nối vào `SubmissionHistoryService`, `SubmissionQueryService`, `infrastructure/SubmissionConfiguration.java` để tránh truy vấn lặp theo từng mốc/hồ sơ.
    - `S06` (UI07 & hoàn thiện cuối Giai đoạn 4.2): cập nhật `templates/assessment/submission/detail.html` (dùng `tabs`, `badge`, phân biệt bản vừa tiếp nhận và bản mới nhất của mốc), `fragments/submission-form.html` (`expectedAssignmentId`), và `src/main/resources/static/js/assessment/submission-form.js` (bổ sung listener `pageshow` khi `event.persisted` để gọi `resetState()` chống kẹt trạng thái gửi/bfcache; giữ nguyên cơ chế `403`/`404` xóa `main`, `413`, `error.focus()` và retry cùng `requestKey`).
  - **Kiểm thử trong `src/test/java/vn/edu/ptit/courseproject/assessment/submission/`**:
    - Tạo mới: `infrastructure/storage/SubmissionPendingEvidenceTest.java`, `application/{SubmissionReplayIntegrationTest,SubmissionFailureIntegrationTest,SubmissionClassReportIntegrationTest,SubmissionScheduleReadIntegrationTest,SubmissionSeedIntegrationTest}.java`, và `presentation/SubmissionNavigationIntegrationTest.java` (4 ca: điều hướng `Mốc nộp của nhóm` + chặn đổi loại/xóa trên `UI08`, tab `Hồ sơ hướng dẫn` + số phản hồi từng phiên bản cho GVHD, banner phân biệt v1 đã tiếp nhận vs v2 mới nhất, ẩn liên kết `/supervision` & `/feedbacks` khi thiếu `SubmissionFeedbackCounter`).
    - Cập nhật: `StorageTest.java`, `domain/SubmissionPolicyTest.java`, `support/SubmissionTestSupport.java`, `application/{SubmissionQueryIntegrationTest,SubmissionRaceIntegrationTest,SubmissionServiceIntegrationTest}.java`, `presentation/{SubmissionWebMvcTest,SubmissionHttpIntegrationTest}.java`.
    - Bổ sung phép đo SQL 2 vs 40 hồ sơ vào `SubmissionClassReportIntegrationTest.countsReadsForTwoAndFortyProjects` (đã sửa giá trị `kind` trong fixture sang `'ON_TIME'` khớp ràng buộc `ck_milestone_extensions_2`).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không. `git status --short` xác nhận không có tệp nào ngoài `assessment/` bị chỉnh sửa, `git diff --check` trả mã thoát `0`. Không chạm `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung (`config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`), không dùng `@Primary`, không đổi checkbox trong `REQUIREMENTS.md`.
- **Kết quả kiểm thử thực tế**:
  - Tiền điều kiện: `docker info --format '{{.OSType}}'` → `linux`; `npm run build:css` → Tailwind v4.3.5 (70 ms); `node --check src/main/resources/static/js/assessment/submission-form.js` → đạt (0 lỗi).
  - Lệnh chung: `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=<DANH_SACH>" test` (PostgreSQL 18.7 Testcontainers):
    - **Nhóm A+B+C** (`target/submission-verify-abc.log`): **66/66 đạt (0 lỗi, 0 bỏ qua)** qua 13 lớp (`MilestoneQueryIntegrationTest` 3/3, `SubmissionAccessTest` 3/3, `SubmissionClassReportIntegrationTest` 2/2, `SubmissionFailureIntegrationTest` 4/4, `SubmissionQueryIntegrationTest` 4/4, `SubmissionRaceIntegrationTest` 7/7, `SubmissionReplayIntegrationTest` 3/3, `SubmissionServiceIntegrationTest` 15/15, `DockerStorageStartupTest` 3/3, `SubmissionPolicyTest` 3/3, `SubmissionPendingEvidenceTest` 1/1, `StorageTest` 8/8, `StorageTransactionTest` 10/10).
    - **Nhóm D** (`target/submission-verify-d.log`): **58/58 đạt (0 lỗi, 0 bỏ qua)** qua 12 lớp (`FeedbackWebMvcTest` 4/4, `MilestoneWebMvcTest` 3/3, `SubmissionAccessTest` 3/3, `SubmissionQueryIntegrationTest` 4/4, `SubmissionScheduleReadIntegrationTest` 1/1, `SubmissionPolicyTest` 3/3, `SubmissionHttpIntegrationTest` 5/5, `SubmissionNavigationIntegrationTest` 4/4, `SubmissionWebMvcTest` 4/4, `StorageTest` 8/8, `MultipartUploadTest` 3/3, `WebSecurityTest` 16/16).
    - **Nhóm E** (`target/submission-verify-e.log`): **84/84 đạt (0 lỗi, 0 bỏ qua)** qua 21 lớp (`FeedbackAccessTest` 6/6, `FeedbackConcurrencyIntegrationTest` 5/5, `FeedbackSeedIntegrationTest` 2/2, `FeedbackServiceIntegrationTest` 6/6, `SupervisedProjectQueryIntegrationTest` 3/3, `FeedbackPolicyTest` 4/4, `FeedbackWebMvcTest` 4/4, `MilestoneQueryIntegrationTest` 3/3, `MilestoneServiceIntegrationTest` 16/16, `MilestoneSchedulePolicyTest` 9/9, `MilestoneWebMvcTest` 3/3, `SubmissionSeedIntegrationTest` 1/1, `DockerStorageStartupTest` 3/3, `AcademicConsumerTest` 2/2, `AssessmentConsumerTest` 3/3, `ContractSurfaceTest` 2/2, `ProviderSelectionTest` 2/2, `RegistrationConsumerTest` 2/2, `ConsumerSeedParityTest` 4/4, `DatabaseStartupTest` 2/2, `SeedStorageTest` 2/2).
    - **Tổng duy nhất (không cộng trùng lớp chạy lặp giữa các nhóm)**: **177/177 ca đạt qua 38 lớp (0 lỗi, 0 bỏ qua)**.
  - **Số đo SQL (`pg_stat_statements`, S05)**:
    - `SubmissionScheduleReadIntegrationTest`: 1 và 20 mốc → `history=18`, `summary=10` (không tăng theo số mốc).
    - `SubmissionClassReportIntegrationTest`: 2 và 40 hồ sơ → `classSummary=11` (không tăng theo số hồ sơ).
  - **Trình duyệt tự động (`SubmissionHttpIntegrationTest` · `browser.mjs`)**: **5/5 đạt**, mô phỏng mất phản hồi và gửi lại thành công cùng khóa, đã xuất 7 ảnh kiểm tra `target/submission-browser/ui07-{390,767,768,1023,1024,1279,1280}.png` (37–87 KB, không tràn ngang).
  - **Bảng đối chiếu K1–K11 (phạm vi M1)**:

| Mã K | Lớp / bằng chứng chính | Kết quả M1 | Phần chờ tích hợp |
| --- | --- | --- | --- |
| K1 | `SubmissionAccessTest`, `SubmissionWebMvcTest`, `SubmissionNavigationIntegrationTest`, `WebSecurityTest` | Đạt | Xác minh `UI01`/mật khẩu tạm/phiên thật từ M3 |
| K2 | `SubmissionServiceIntegrationTest`, `SubmissionPolicyTest`, `SubmissionRaceIntegrationTest` | Đạt | Khóa và `ProjectCommand` thật từ M2 |
| K3 | `SubmissionServiceIntegrationTest`, `SubmissionScheduleReadIntegrationTest`, `MilestoneQueryIntegrationTest` | Đạt | Khóa chấm thật từ sub-module `grading` |
| K4 | `SubmissionServiceIntegrationTest`, `SubmissionPolicyTest`, `StorageTest`, `SubmissionHttpIntegrationTest`, `MultipartUploadTest` | Đạt | — |
| K5 | `SubmissionReplayIntegrationTest`, `SubmissionServiceIntegrationTest` | Đạt | — |
| K6 | `SubmissionRaceIntegrationTest` | Đạt (với fake M2) | Hai thứ tự cạnh tranh với provider M2/M3 thật |
| K7 | `SubmissionFailureIntegrationTest`, `SubmissionPendingEvidenceTest`, `StorageTest`, `StorageTransactionTest`, `DockerStorageStartupTest` | Đạt | — |
| K8 | `SubmissionQueryIntegrationTest`, `SubmissionClassReportIntegrationTest`, `SubmissionScheduleReadIntegrationTest` | Đạt (với `SubmissionProjectScope` fixture) | Tập hồ sơ D2 đủ quyền từ M2 |
| K9 | `SubmissionQueryIntegrationTest` | Đạt | Quyết định `UC-065` thực tế của M2 |
| K10 | `SubmissionWebMvcTest`, `SubmissionHttpIntegrationTest`, `SubmissionNavigationIntegrationTest`, `MultipartUploadTest`, `WebSecurityTest` | Đạt (`browser.mjs` + 7 ảnh breakpoint) | Kiểm tra thủ công `UI01`/`UI07` sau ghép M3 |
| K11 | `SubmissionSeedIntegrationTest` (`pg_dump`/`pg_restore` + kiểm tra tệp kho), `DatabaseStartupTest`, `ConsumerSeedParityTest`, `SeedStorageTest` | Đạt (bản sao `CPM01`) | Diễn tập `AT16` toàn hệ thống gồm cả công bố điểm |

- **Việc tiếp theo / cần phối hợp**:
  - **M2 (`registration`)**: cung cấp tập hồ sơ lớp đủ quyền và lịch sử D2 cho `SubmissionProjectScope`, xác minh khóa thật và `ProjectCommand`/`UC-065`.
  - **M3 (`academic`)**: xác minh `UI01`, phiên/mật khẩu tạm, `AccountQuery`, khóa lớp và `AuditLogWriter` thật; phối hợp gỡ stub theo quy định khi ghép.
  - Sub-module 2 (`submission`) và Sub-module 3 (`feedback`) đều đã chốt độc lập M1; sẵn sàng lập kế hoạch cho **Sub-module 4 (`assessment/grading` · Chấm điểm · `UC-039`–`UC-041`, `UI09`)**.

### 2026-12-29 22:16 (+07:00) · Lập kế hoạch Sub-module 4 `grading` bản 1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Khảo sát toàn bộ đặc tả, CSDL `V012`–`V014`, hợp đồng liên module, mã nguồn M1 hiện có và đối chiếu thực tế hệ thống đại học (Moodle Marking Workflow, Canvas SpeedGrader/Gradebook, Gradescope, quy trình handover/moderation đại học Anh, SIS Banner/PeopleSoft/Workday) để bổ sung yêu cầu mục `4.x` và lập kế hoạch triển khai phiên bản 1.0 (`G1`–`G6`) cho Sub-module 4 `assessment/grading` · `UC-039`, `UC-040`, `UC-041`, `FR11`, `BM11.2`, `UI09`, `BR09`, `BR14–BR17`, `BR19–BR20`, `BR24`, `GradingQuery`, `GradingAssignmentCommand`, `AT06.2–3`, `AT06.7–9`, `AT09.3–4`, `AT10.2–3`, `AT11.1–2`, `AT12.4–5`, `AT13`, `AT17`, `AT23.1`.
- **Tệp tạo/sửa/xóa**:
  - Tạo [2026-12-29-submodule-4-grading.md](plans/2026-12-29-submodule-4-grading.md).
  - Nối thêm mục `4.x` (`assessment/grading`) vào [REQUIREMENTS.md](REQUIREMENTS.md) (bảo toàn nguyên vẹn toàn bộ mục `2.x`, `3.x` và trạng thái checkbox hiện có).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không. Chỉ tạo/cập nhật tài liệu yêu cầu và kế hoạch; chưa chỉnh sửa mã nguồn, kiểm thử, hợp đồng `contracts/`/`public-api.txt`, migration `V001`–`V016`, vùng dùng chung hay `DevStubConfiguration`.
- **Kết quả kiểm thử**: Chưa chạy (đang ở Giai đoạn 12 — chờ phê duyệt kế hoạch trước khi viết mã nguồn hoặc test).
- **Việc tiếp theo / cần phối hợp**: Chờ Trần Huy xem xét và phê duyệt rõ ràng bản kế hoạch `2026-12-29-submodule-4-grading.md` phiên bản 1.0 (`G1`–`G6`) trước khi bắt đầu triển khai `T1`–`T6`.

### 2026-12-29 22:33 (+07:00) · Hoàn tất triển khai Sub-module 4 `grading` theo kế hoạch v1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Thực thi trọn vẹn `T1`–`T6` của kế hoạch [2026-12-29-submodule-4-grading.md](plans/2026-12-29-submodule-4-grading.md) phiên bản 1.0 (SHA-256 `D0C8C11382E7AB80060D9A89318EEABD7C8FC082EA75723EF878812F16A0422C`, quyết định `G1`–`G6`) · `UC-039`, `UC-040`, `UC-041`, `FR11`, `BM11.2`, `UI09`, `BR09`, `BR14–BR17`, `BR19–BR20`, `BR24`, `GradingQuery`, `GradingAssignmentCommand`, `AT06.2–3`, `AT06.7–9`, `AT07.9`, `AT09.3–4`, `AT10.2–3`, `AT11.1–2`, `AT12.4–5`, `AT13`, `AT17`, `AT23.1`.
- **Tệp tạo mới (chỉ trong phạm vi M1)**:
  - Domain & Application (`src/main/java/vn/edu/ptit/courseproject/assessment/grading/`): `domain/GradingPolicy.java`, `application/{GradingAccess,GradingFingerprint,GradingProjectScope,GradingStartWriter,GradingDraftWriter,GradingFinalizeWriter,GradingService,GradingAssignmentService,GradingQueryService,GradingViewService}.java`, `application/dto/{GradeEntryInput,GradingStartReceipt,DraftSaveReceipt,FinalizationReceipt,ScoreDiffItem,FinalizationHistoryView,GradingSheetView}.java`.
  - Infrastructure & Presentation (`assessment/grading/`): `infrastructure/persistence/GradingRepository.java`, `infrastructure/GradingConfiguration.java`, `presentation/GradingController.java`, `presentation/viewmodel/GradingPage.java`.
  - Template & JS: `src/main/resources/templates/assessment/grading/detail.html`, `fragments/{locked-submission,grade-matrix,finalization-history}.html`, `src/main/resources/static/js/assessment/grading-form.js`.
  - Kiểm thử (`src/test/java/vn/edu/ptit/courseproject/assessment/grading/`): `support/{GradingTestDependencies,GradingTestSupport}.java`, `domain/GradingPolicyTest.java`, `application/{GradingAccessTest,GradingWorkflowIntegrationTest,GradingHandoverIntegrationTest,GradingQueryIntegrationTest,GradingConcurrencyIntegrationTest,GradingSeedIntegrationTest}.java`, `presentation/GradingWebMvcTest.java`.
- **Tệp sửa tối thiểu (trong phạm vi M1)**:
  - `assessment/feedback/presentation/SupervisedProjectController.java` và `assessment/submission/presentation/SubmissionController.java`: thêm tab/liên kết một chiều `Chấm điểm` (`/projects/{projectId}/grading`) cho GVHD qua `@Autowired ObjectProvider<GradingQuery>` (giữ nguyên constructor tương thích ngược).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không. Đã xác nhận không có `@Primary` trong `src/main/java`; không chạm `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung (`config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`), `registration/`, `academic/` hay dấu checkbox trong `REQUIREMENTS.md`.
- **Kết quả kiểm thử thực tế**:
  - `docker info --format '{{.OSType}}'` → `linux`; `npm run build:css` → Tailwind v4.3.5 (`62 ms`); `node --check src/main/resources/static/js/assessment/grading-form.js` → đạt (`0` lỗi).
  - Hồi quy tổng (`-Duser.timezone=Asia/Ho_Chi_Minh`, PostgreSQL 18.7 Testcontainers + MockMvc): **`172/172` đạt (`0` lỗi, `0` bỏ qua) qua 39 tệp/lớp trừ `SupervisedProjectQueryIntegrationTest`**; chạy riêng `SupervisedProjectQueryIntegrationTest` đạt **`3/3`**. **Tổng duy nhất: `175/175` ca đạt qua 39 lớp (`0` lỗi, `0` bỏ qua)**:
    - `grading` (**28/28**): `GradingPolicyTest` 6/6, `GradingAccessTest` 4/4, `GradingWorkflowIntegrationTest` 5/5, `GradingHandoverIntegrationTest` 2/2, `GradingQueryIntegrationTest` 2/2, `GradingConcurrencyIntegrationTest` 4/4, `GradingSeedIntegrationTest` 2/2 (`CPM01` lớp `L05` Nhóm 3–8 & `L06` Nhóm 1–6), `GradingWebMvcTest` 3/3.
    - `feedback` (**30/30**): `FeedbackAccessTest` 6/6, `FeedbackConcurrencyIntegrationTest` 5/5, `FeedbackSeedIntegrationTest` 2/2, `FeedbackServiceIntegrationTest` 6/6, `FeedbackPolicyTest` 4/4, `FeedbackWebMvcTest` 4/4, `SupervisedProjectQueryIntegrationTest` 3/3.
    - `milestone` (**31/31**): `MilestoneQueryIntegrationTest` 3/3, `MilestoneServiceIntegrationTest` 16/16, `MilestoneSchedulePolicyTest` 9/9, `MilestoneWebMvcTest` 3/3.
    - `submission` (**57/57**): `SubmissionAccessTest` 3/3, `SubmissionClassReportIntegrationTest` 2/2, `SubmissionFailureIntegrationTest` 4/4, `SubmissionQueryIntegrationTest` 4/4, `SubmissionRaceIntegrationTest` 7/7, `SubmissionReplayIntegrationTest` 3/3, `SubmissionScheduleReadIntegrationTest` 1/1, `SubmissionSeedIntegrationTest` 1/1, `SubmissionServiceIntegrationTest` 15/15, `SubmissionPolicyTest` 3/3, `SubmissionPendingEvidenceTest` 1/1, `SubmissionHttpIntegrationTest` 5/5, `SubmissionNavigationIntegrationTest` 4/4, `SubmissionWebMvcTest` 4/4.
    - Hợp đồng & nền tảng (**29/29**): `AssessmentConsumerTest` 3/3, `ContractSurfaceTest` 2/2, `ProviderSelectionTest` 2/2, `ConsumerSeedParityTest` 4/4, `DatabaseStartupTest` 2/2, `WebSecurityTest` 16/16.
  - **Đối chiếu `K1`–`K9` (phạm vi độc lập M1)**:
    - `K1` (phân quyền & chống lộ điểm nháp): đạt (`GradingAccessTest`, `GradingWebMvcTest`).
    - `K2` (bắt đầu chấm, biên nghiêm ngặt `now > closesAt`, khóa nộp/gia hạn thật): đạt (`GradingPolicyTest`, `GradingWorkflowIntegrationTest`).
    - `K3` (parse điểm nghiêm ngặt, lưu nháp, `BigDecimal HALF_UP` `AT10.2–3`, `AT23.1`): đạt (`GradingPolicyTest`, `GradingWorkflowIntegrationTest`).
    - `K4` (ma trận đủ cặp `AT11.1–2`, chốt/trả lại/chốt lại & diff `AT12.5`): đạt (`GradingWorkflowIntegrationTest`, `GradingSeedIntegrationTest`).
    - `K5` (thay GVHD đặc biệt, giữ `entered_by` khi xác nhận, cập nhật khi sửa, 2 lần thay liên tiếp `AT06.3`, `AT06.7–9`): đạt (`GradingHandoverIntegrationTest`).
    - `K6` (đồng thời `AT06.2`, bắt đầu chấm vs nộp bài, lưu nháp vs thay GVHD, gửi lặp `BEGIN_GRADING`/`FINALIZE_GRADE`, rollback khi `ProjectCommand`/`AuditLogWriter` lỗi): đạt (`GradingConcurrencyIntegrationTest`, `GradingWorkflowIntegrationTest`).
    - `K7` (`GradingQuery`: `getGradingStatus`, `getClassGradingSummary`, `getGradingAssignmentContext`): đạt (`GradingQueryIntegrationTest`, `GradingSeedIntegrationTest`).
    - `K8` (`UI09`, CSRF, 403 trước 400, XSS escape, giữ nhập liệu khi lỗi 400, lý do trả lại & tab 2 chiều `UI07 ↔ UI09`): đạt (`GradingWebMvcTest`).
    - `K9` (ranh giới kiến trúc & hồi quy toàn M1): đạt (`ContractSurfaceTest`, `ProviderSelectionTest`, toàn bộ 175/175 ca đạt).
  - *Giới hạn còn chờ tích hợp*: kiểm thử trình duyệt thủ công `UI01`/`UI09` và cạnh tranh đảo chiều trên provider thật từ M2 (`ProjectCommand`, `UC-027` gọi `GradingAssignmentCommand`, `GradingProjectScope`) và M3 (`RubricQuery`, `LecturerQuery`, `ClassQuery`, `AccountQuery`, `AuditLogWriter`).
- **Việc tiếp theo / cần phối hợp**:
  - Chuyển sang lập kế hoạch và triển khai **Sub-module 5 (`assessment/publication` · Kiểm tra & công bố · `UC-038`, `UC-055`, `UC-056`, `PublishedResultQuery`, `UI10`)** để hoàn thiện 5/5 sub-module của Module 1 trước đợt tích hợp liên module với M2 & M3.

### 2026-12-29 22:36 (+07:00) · Lập kế hoạch khắc phục Sub-module 4 `grading` bản 1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Rà soát độc lập mã nguồn, giao diện `UI09`, JS và độ phủ kiểm thử Sub-module 4, lập kế hoạch khắc phục 5 điểm kỹ thuật/UX (`H1`–`H5`) và 2 khoảng trống kiểm thử (`T_K4`, `T_K7`) · `UC-039`–`UC-041`, `FR11`, `BM11.2`, `UI09`, `AT06.7–8`, `AT11.2`, `GradingQuery`.
- **Tệp tạo/sửa/xóa**:
  - Tạo [2026-12-29-grading-khac-phuc-m1.md](plans/2026-12-29-grading-khac-phuc-m1.md).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (chỉ lập kế hoạch khắc phục nội bộ `assessment/grading`, chưa chỉnh sửa mã nguồn hay kiểm thử).
- **Kết quả kiểm thử**: Chưa chạy thêm (đang chờ phê duyệt kế hoạch khắc phục bản 1.0).
- **Việc tiếp theo / cần phối hợp**: Chờ Trần Huy duyệt kế hoạch khắc phục bản 1.0 (`H1`–`H5`, `T_K4`, `T_K7`) để thực thi và chốt sạch Sub-module 4.

### 2026-12-29 22:42 (+07:00) · Hoàn tất khắc phục Sub-module 4 `grading` theo kế hoạch v1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Thực thi trọn vẹn kế hoạch [2026-12-29-grading-khac-phuc-m1.md](plans/2026-12-29-grading-khac-phuc-m1.md) (SHA-256 `47CC3D7565F40B73F34A6133CE6DB0D33365F767A2442A4EB7A2E702A3F8CE53`) — khắc phục 5 điểm kỹ thuật/UX (`H1`–`H5`) và lấp 2 khoảng trống kiểm thử (`T_K4`, `T_K7`) · `UC-039`–`UC-041`, `FR11`, `BM11.2`, `UI09`, `AT06.7–8`, `AT11.2`, `GradingQuery`.
- **Tệp sửa (chỉ trong phạm vi M1)**:
  - `assessment/grading/application/GradingViewService.java` (`H1`): dùng `EffectiveSchedule.closesAt()` hiện hành của mốc `FINAL` khi chưa có bảng điểm thay vì `sub.closesAt()` chụp lúc nộp bài.
  - `src/main/resources/static/js/assessment/grading-form.js` (`H2`): thêm tham số `preserveServerInvalid` để không xóa `aria-invalid="true"` do server gắn khi vừa tải trang; chỉ cập nhật lại cho ô đang gõ trong sự kiện `input`.
  - `assessment/grading/presentation/GradingController.java` (`H3`, `H4`): chỉ hiện banner `?started=1`/`?reopened=1` khi `view.sheet() != null`; khi `review_required = true`, gắn `fieldErrors`/`invalidCellIds` chi tiết cho từng ô điểm cũ bị xóa trắng trước khi trả `400`.
  - `assessment/grading/application/GradingDraftWriter.java` (`H5`): khi bảng còn `DRAFT` và `review_required = true`, bỏ tích checkbox xác nhận ở ô mà chính phân công hiện hành đã xác nhận trước đó sẽ đặt lại `reviewed_assignment_id = null`.
  - Kiểm thử: `GradingWorkflowIntegrationTest.java` (+`H1`, +`T_K4` `AT11.2` phần 2 với 9 dòng `grade_items` chứa `SV_OUTSIDE_ID`), `GradingHandoverIntegrationTest.java` (+`H5`), `GradingQueryIntegrationTest.java` (+`T_K7` lọc `ReportFilter` & đo `pg_stat_statements` 3 vs 20 hồ sơ không N+1), `GradingWebMvcTest.java` (+`H3`, +`H4`).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (giữ nguyên `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung, không dùng `@Primary`, không sửa checkbox trong `REQUIREMENTS.md`).
- **Kết quả kiểm thử thực tế**:
  - `npm run build:css` → Tailwind v4.3.5 (`61 ms`); `node --check src/main/resources/static/js/assessment/grading-form.js` → đạt (`0` lỗi).
  - Hồi quy toàn bộ M1 & hợp đồng (`-Duser.timezone=Asia/Ho_Chi_Minh`, PostgreSQL 18.7 Testcontainers + MockMvc): **`180/180` đạt qua 39 lớp (`0` lỗi, `0` bỏ qua)**:
    - `grading` (**33/33**): `GradingAccessTest` 4/4, `GradingConcurrencyIntegrationTest` 4/4, `GradingHandoverIntegrationTest` 3/3, `GradingQueryIntegrationTest` 3/3, `GradingSeedIntegrationTest` 2/2, `GradingWorkflowIntegrationTest` 7/7, `GradingPolicyTest` 6/6, `GradingWebMvcTest` 4/4.
    - `feedback` (**30/30**), `milestone` (**31/31**), `submission` (**57/57**), hợp đồng & nền tảng (**29/29**, gồm `ContractSurfaceTest` 2/2, `ProviderSelectionTest` 2/2, `WebSecurityTest` 16/16).
- **Việc tiếp theo / cần phối hợp**:
  - Sub-module 4 (`assessment/grading`) đã chốt sạch độc lập M1; sẵn sàng lập kế hoạch cho **Sub-module 5 (`assessment/publication` · Kiểm tra & công bố · `UC-038`, `UC-055`, `UC-056`, `PublishedResultQuery`, `UI10`)** — sub-module cuối cùng của Module 1 trước đợt tích hợp liên module với M2 & M3.

### 2026-12-29 22:51 (+07:00) · Lập yêu cầu và kế hoạch triển khai Sub-module 5 `publication` bản 1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Thực hiện Giai đoạn 01–11 (khảo sát hợp đồng `PublishedResultQuery`, CSDL `V012`–`V014`, dữ liệu `CPM01`, ma trận quyền §3.3 & §3.14, luồng 9 §16.10, §16.12; đối chiếu quy trình kiểm tra/trả/công bố bảng điểm đại học thực tế Banner/PeopleSoft/EUCLID và PTIT/HCMUT/UIT/HUST) và dừng tại cổng phê duyệt Giai đoạn 12 · `UC-038`, `UC-055`, `UC-056`, `FR11`–`FR12`, `BM11.3`–`BM11.5`, `BM12`, `UI10`, `BR17`, `BR20`, `BR24`, `AT12.1–10`, `AT13.2`, `AT15`, `AT21.1`.
- **Tệp tạo/sửa/xóa**:
  - Cập nhật [REQUIREMENTS.md](REQUIREMENTS.md): bổ sung mục `5.x` (`5.1`–`5.6`, `P1`–`P6`), bảo toàn nguyên trạng toàn bộ checkbox mục `2.x`, `3.x`, `4.x`.
  - Tạo [2026-12-29-submodule-5-publication.md](plans/2026-12-29-submodule-5-publication.md) (v1.0, SHA-256 `F8787A4F1B3B546E31D01EB34B3B775A8BC58CF9A409D1F981AD8AEF0DAB389A`).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (chỉ lập tài liệu yêu cầu và kế hoạch nội bộ `docs/modules/assessment/`, chưa viết hay sửa bất kỳ tệp mã nguồn, giao diện, cấu hình hay kiểm thử nào).
- **Kết quả kiểm thử**: Chưa chạy thêm (đang dừng ở cổng phê duyệt Giai đoạn 12 trước khi triển khai).
- **Việc tiếp theo / cần phối hợp**: Chờ Trần Huy xem xét, xác nhận các điểm mở nhỏ trong `P1`–`P6` (nếu cần điều chỉnh) và phê duyệt kế hoạch bản 1.0 để triển khai Sub-module 5 — hoàn thiện 5/5 sub-module của Module 1.

### 2026-12-30 11:29 (+07:00) · Cập nhật kế hoạch Sub-module 5 `publication` lên bản 1.1 sau đối chiếu thực tế 3 điểm mở (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Đối chiếu thêm thực tế hệ thống đại học cho 3 điểm mở (`P1` ngưỡng chênh lệch điểm trong nhóm theo quy chế PTIT/HCMUT/HUST/UIT & Manchester/Westminster; `P1` tách bạch quyền tệp bài làm giữa SIS PeopleSoft/Banner và LMS Canvas/Moodle; `P4` bộ chỉ số thống kê mô tả Gradescope/Canvas/Moodle) và cập nhật bản nháp kế hoạch lên **v1.1** · `UC-038`, `UC-055`, `UC-056`, `FR11`–`FR12`, `BM11.3`–`BM11.5`, `BM12`, `UI10`, `PublishedResultQuery`.
- **Tệp tạo/sửa/xóa**:
  - Cập nhật [2026-12-29-submodule-5-publication.md](plans/2026-12-29-submodule-5-publication.md) lên **v1.1** (SHA-256 `8C97AB0BD70CB83F0699DB93499CF5C8D2BB35956EBCF9F8B5C3C6AD823F8C8B`): chốt ngưỡng `INTRA_GROUP_SPREAD >= 2,00`, giữ siêu dữ liệu bài chấm (không tải tệp nhị phân cho `ADMIN`), bổ sung `medianTotal` vào bộ 7 chỉ tiêu `PublishedSummary.aggregates`.
  - Cập nhật [REQUIREMENTS.md](REQUIREMENTS.md): đồng bộ mục `5.5.4` và tóm tắt `P1`, `P4` (giữ nguyên 86/86 checkbox `[ ]`).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (chỉ cập nhật tài liệu lập kế hoạch nội bộ `docs/modules/assessment/`, chưa viết hay sửa mã nguồn/kiểm thử).
- **Kết quả kiểm thử**: Chưa chạy thêm (đang dừng ở cổng phê duyệt Giai đoạn 12 chờ xác nhận kế hoạch v1.1).
- **Việc tiếp theo / cần phối hợp**: Chờ Trần Huy phê duyệt kế hoạch **v1.1** để bắt đầu triển khai theo trình tự `T1`–`T7`.

### 2026-12-30 11:49 (+07:00) · Hoàn tất triển khai và kiểm chứng Sub-module 5 `publication` theo kế hoạch v1.1 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Thực thi trọn vẹn kế hoạch [2026-12-29-submodule-5-publication.md](plans/2026-12-29-submodule-5-publication.md) (**v1.1**, SHA-256 `8C97AB0BD70CB83F0699DB93499CF5C8D2BB35956EBCF9F8B5C3C6AD823F8C8B`) — hoàn thiện **5/5 sub-module** của Module 1 (`assessment`) ở chế độ độc lập M1 · `UC-038`, `UC-055`, `UC-056`, `FR11`–`FR12`, `BM11.3`–`BM11.5`, `BM12`, `UI10`, `PublishedResultQuery`, `BR17`, `BR20`, `BR24`, `AT12.1–10`, `AT13.2`, `AT15`, `AT21.1`.
- **Tệp tạo mới (chỉ trong phạm vi `assessment/publication`)**:
  - Java chính (`src/main/java/vn/edu/ptit/courseproject/assessment/publication/`):
    - `domain/PublicationPolicy.java` (6 kiểm tra toàn vẹn bắt buộc, 6 nhóm dấu hiệu bất thường gồm `INTRA_GROUP_SPREAD >= 2,00` và `UNCHANGED_AFTER_RETURN`, tính tổng `BigDecimal HALF_UP`, 7 chỉ tiêu `PublishedSummary` gồm `medianTotal`).
    - `application/`: `PublicationAccess.java`, `PublicationFingerprint.java`, `PublicationProjectScope.java`, `PublicationReturnWriter.java` (gia cố đọc lại `project` & `classState` sau khóa), `PublicationPublishWriter.java` (gia cố đọc lại `project` & `classState` sau khóa), `PublicationService.java`, `PublishedResultQueryService.java`, `PublicationViewService.java`.
    - `application/dto/`: `ReturnReceipt.java`, `PublicationReceipt.java`, `PublicationQueueItem.java`, `PublicationQueueView.java`, `PublicationDetailView.java`.
    - `infrastructure/`: `PublicationConfiguration.java` (`DeferredImportSelector` + `@ConditionalOnBean`, không `@Primary`), `infrastructure/persistence/PublicationRepository.java` (**0** câu SQL truy vấn `grade_items`).
    - `presentation/`: `PublicationController.java` (`/publications`, `/projects/{id}/publication`, `POST /return`, `POST /publish` với whitelist chặt chặn công bố một phần `studentId`), `presentation/viewmodel/PublicationPage.java`.
  - Giao diện & JS: `templates/assessment/publication/{list.html,detail.html,fragments/{verification-summary,finalization-matrix,publication-history,decision-forms}.html}`, `static/js/assessment/publication-form.js` (tương thích `shared/confirm.js`, đếm code point Unicode, giữ `aria-invalid` server, chống kẹt bfcache).
  - Kiểm thử (`9` lớp dưới `src/test/java/vn/edu/ptit/courseproject/assessment/publication/`): `support/{PublicationTestDependencies,PublicationTestSupport}.java`, `domain/PublicationPolicyTest.java`, `application/{PublicationAccessTest,PublicationWorkflowIntegrationTest,PublicationConcurrencyIntegrationTest,PublishedResultQueryIntegrationTest,PublicationSeedIntegrationTest}.java`, `presentation/PublicationWebMvcTest.java`.
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (không sửa `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung `config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml` hay 4 sub-module đã chốt; không dùng `@Primary`; không sửa checkbox trong `REQUIREMENTS.md`).
- **Kết quả kiểm thử thực tế**:
  - `npm run build:css` → Tailwind v4.3.5 (`80 ms`); `node --check src/main/resources/static/js/assessment/publication-form.js` → đạt (`0` lỗi).
  - Biên dịch: `203` tệp Java chính + `95` tệp test → `0` lỗi.
  - Sub-module 5 (`publication`, PostgreSQL 18.7 Testcontainers + MockMvc): **`21/21` đạt qua 7 lớp (`0` lỗi, `0` bỏ qua)**: `PublicationPolicyTest` 5/5, `PublicationAccessTest` 1/1, `PublicationWorkflowIntegrationTest` 4/4, `PublicationConcurrencyIntegrationTest` 3/3, `PublishedResultQueryIntegrationTest` 3/3 (gồm `pg_stat_statements` 1 vs 20 đồ án không N+1), `PublicationSeedIntegrationTest` 2/2 (đọc seed `CPM01` thật `L05`/`L06`), `PublicationWebMvcTest` 3/3.
  - Hồi quy toàn bộ M1 + hợp đồng + nền tảng (`-Duser.timezone=Asia/Ho_Chi_Minh`, tổng hợp từ `target/surefire-reports` sau khi sửa 3 lỗi fixture ở `PublishedResultQueryIntegrationTest` và chạy lại xanh 3/3): **`216/216` đạt qua 50 lớp (`0` lỗi, `0` bỏ qua)**:
    - `milestone`: **31/31** (4 lớp) · `submission`: **68/68** (16 lớp) · `feedback`: **30/30** (7 lớp) · `grading`: **33/33** (8 lớp) · `publication`: **21/21** (7 lớp) · `contracts`: **15/15** (6 lớp, gồm `ContractSurfaceTest` + `jdeps` 2/2, `ProviderSelectionTest` 2/2) · `platform`: **18/18** (`DatabaseStartupTest` 2/2, `WebSecurityTest` 16/16).
  - Ranh giới: `PRIMARY_ANNOTATIONS=0` trong `src/main/java`, `GRADE_ITEMS_SQL=0` trong `assessment/publication`, giữ nguyên `86/86` checkbox `[ ]` trong `docs/modules/assessment/REQUIREMENTS.md`.
- **Việc tiếp theo / cần phối hợp**:
  - Module 1 (`assessment`) đã hoàn thiện độc lập **5/5 sub-module** (`milestone`, `submission`, `feedback`, `grading`, `publication`). Chờ M2 (Nguyễn Đức Vinh) và M3 (Trần Thảo Nhi) hoàn thiện provider thật & `UI01`/`UI02`/`UI10` (phần tra cứu, xuất CSV, xem điểm cá nhân) để phối hợp tích hợp 1 lần (nối `PublicationProjectScope`, `GradingProjectScope`, `SubmissionProjectScope`, gỡ stub trong `DevStubConfiguration` không dùng `@Primary`, kiểm tra trình duyệt thủ công và diễn tập `AT16` toàn hệ thống).

### 2026-12-30 11:53 (+07:00) · Lập kế hoạch khắc phục Sub-module 5 `publication` bản 1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Phân tích nguyên nhân gốc sau rà soát độc lập Giai đoạn 16 và lập kế hoạch khắc phục **5 vấn đề kỹ thuật/UX (`K_P1`–`K_P5`)** cùng **5 khoảng trống kiểm thử (`T_P1`–`T_P5`)** · `UC-038`, `UC-055`, `UC-056`, `FR11`–`FR12`, `UI10`, `PublishedResultQuery`, `AT12.1–10`, `AT15`, `AT21.1`.
- **Tệp tạo/sửa/xóa**:
  - Tạo [2026-12-30-publication-khac-phuc-m1.md](plans/2026-12-30-publication-khac-phuc-m1.md) (v1.0, SHA-256 `708F17B191A83326FD03E745A5307F750C4BFACECBB01D5306F9E9530B97CEEB`).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (chỉ lập kế hoạch khắc phục nội bộ `assessment/publication`, chưa sửa mã nguồn, template hay kiểm thử nào).
- **Kết quả kiểm thử**: Chưa chạy thêm (đang dừng ở cổng phê duyệt Giai đoạn 12).
- **Việc tiếp theo / cần phối hợp**: Chờ Trần Huy phê duyệt kế hoạch khắc phục bản **1.0** để thực thi `K_P1`–`K_P5`, bổ sung `T_P1`–`T_P5`, chạy lại toàn bộ hồi quy 5/5 Module 1 và chốt sạch Sub-module 5.

### 2026-12-30 11:58 (+07:00) · Hoàn tất khắc phục Sub-module 5 `publication` theo kế hoạch v1.0 (Trần Huy, nhánh main)
- **Công việc / Mã liên quan**: Thực thi trọn vẹn kế hoạch [2026-12-30-publication-khac-phuc-m1.md](plans/2026-12-30-publication-khac-phuc-m1.md) (SHA-256 `708F17B191A83326FD03E745A5307F750C4BFACECBB01D5306F9E9530B97CEEB`) — khắc phục 5 lỗi (`K_P1`–`K_P5`) và bổ sung 5 nhóm kiểm thử (`T_P1`–`T_P5`) · `UC-038`, `UC-055`, `UC-056`, `FR11`–`FR12`, `UI10`, `PublishedResultQuery`, `AT12.1–10`, `AT15`, `AT21.1`.
- **Tệp sửa (chỉ trong phạm vi `assessment/publication`)**:
  - `PublicationController.java` (`K_P1`, `K_P4`): đổi `page`/`size` sang `String` và parse sau `access.requireAdmin()` (`403` trước `400`); tách lỗi tham số cấu trúc trên `POST /return` (`errorBanner`, `reasonInvalid = false`) khỏi lỗi trường `return-reason`.
  - `PublicationConfiguration.java` (`K_P2`, `K_P4`): `resolveScope(...)` trả `null` khi thiếu bean scope (không nuốt im thành danh sách rỗng); tiêm `ProjectQuery` vào `PublicationService`.
  - `PublicationService.java` (`K_P4`): `replayReturn` và `replayPublish` trả `projects.getProject(projectId).version()` thay vì `0`.
  - `PublicationDetailView.java` & `PublicationViewService.java` (`K_P2`, `K_P5`): `queue(...)` ném `INVALID_STATE` khi lọc `classId != null && scope == null`; `MatrixRow.weightedTotal` cho phép `@Nullable BigDecimal` để `UC-055` vẫn mở được khi snapshot lệch trọng số (báo lỗi kiểm tra toàn vẹn, chặn công bố, vẫn cho trả lại).
  - `templates/assessment/publication/list.html` (`K_P3`): đổi 3 icon `stat-card` sang mã thực thể Font Awesome Solid (`&#xf328;`, `&#xf00c;`, `&#xf0e2;`) và ẩn `pagination` khi `queue.rows.empty`.
  - `templates/assessment/publication/fragments/{finalization-matrix,publication-history}.html` (`K_P5`): hiển thị `'—'` khi `weightedTotal == null`.
  - Kiểm thử (`T_P1`–`T_P5`): `PublicationWebMvcTest.java` (+3 ca), `PublishedResultQueryIntegrationTest.java` (+1 ca `AT21.1` GVHD bị thay), `PublicationWorkflowIntegrationTest.java` (+1 ca lớp `CLOSED` & snapshot lệch trọng số), `PublicationConcurrencyIntegrationTest.java` (+kiểm tra `newProjectVersion > 0` khi replay).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không (giữ nguyên `contracts/`, `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung, 4 sub-module đã chốt; `PRIMARY_ANNOTATIONS=0`; `GRADE_ITEMS_SQL=0`; giữ nguyên `86/86` checkbox `[ ]` trong `REQUIREMENTS.md`).
- **Kết quả kiểm thử thực tế**:
  - `npm run build:css` → Tailwind v4.3.5 (`64 ms`); `node --check src/main/resources/static/js/assessment/publication-form.js` → đạt (`0` lỗi).
  - Hồi quy trọn bộ 1 lượt sạch (`-Duser.timezone=Asia/Ho_Chi_Minh`, PostgreSQL 18.7 Testcontainers + MockMvc): **`221/221` đạt qua `50` lớp (`0` lỗi, `0` bỏ qua, `2m 53s`)**:
    - `publication` (**26/26** · 7 lớp): `PublicationAccessTest` 1/1, `PublicationConcurrencyIntegrationTest` 3/3, `PublicationPolicyTest` 5/5, `PublicationSeedIntegrationTest` 2/2, `PublicationWebMvcTest` 6/6, `PublicationWorkflowIntegrationTest` 5/5, `PublishedResultQueryIntegrationTest` 4/4.
    - `milestone`: **31/31** (4 lớp) · `submission`: **68/68** (16 lớp) · `feedback`: **30/30** (7 lớp) · `grading`: **33/33** (8 lớp) · `contracts`: **15/15** (6 lớp, gồm `ContractSurfaceTest` + `jdeps` 2/2, `ProviderSelectionTest` 2/2) · `platform`: **18/18** (`DatabaseStartupTest` 2/2, `WebSecurityTest` 16/16).
- **Việc tiếp theo / cần phối hợp**:
  - Toàn bộ **5/5 sub-module của Module 1 (`assessment`)** đã chốt sạch ở chế độ độc lập M1. Chờ M2 (Nguyễn Đức Vinh) và M3 (Trần Thảo Nhi) hoàn thiện provider thật & `UI01`/`UI02`/`UI10` (tra cứu, xuất CSV, xem điểm cá nhân) để tích hợp toàn hệ thống 1 lần và diễn tập `AT16`.


### 2026-12-31 12:41 (+07:00) · Nhánh `Huy` (Trần Huy) · Tích hợp M1 (`assessment`) ↔ M2 (`registration`)
- **Công việc / Mã liên quan**: Thực thi trọn vẹn kế hoạch tích hợp M1 ↔ M2 (`D1`–`D4`) trên nền merge `6c60e70` · `UC-025`, `UC-026`, `UC-027`, `UC-028`–`UC-041`, `UC-048`–`UC-056`, `UC-063`–`UC-066`, `UC-069`, `AT03`–`AT07`, `AT09`–`AT12`, `AT14`, `AT20`–`AT23`, `AT06.2–4`, `AT07.4`, `AT07.14–15`, `AT12.8`, `AT21.1`, `AT22.2`, `AT22.13–14`.
- **Tệp tạo mới**:
  - Khóa toàn cục phía M1: `assessment/milestone/infrastructure/persistence/AssessmentProjectLock.java`.
  - Adapter phạm vi hồ sơ lớp (chỉ đọc JDBC, 100% qua `jdeps`): `assessment/submission/infrastructure/persistence/JdbcSubmissionProjectScope.java`, `assessment/publication/infrastructure/persistence/JdbcPublicationProjectScope.java`.
  - Tách 6 lớp top-level package-private `*ProviderBeans.java` để tránh bị `ConfigurationClassParser.processMemberClasses()` đánh giá sớm `@ConditionalOnBean` trước `@Import` và `DeferredImportSelector`: `assessment/{milestone,submission,feedback,grading,publication}/infrastructure/*ProviderBeans.java` và `registration/registrationrequest/infrastructure/RegistrationProviderBeans.java` (kèm `RegistrationConfiguration.java` có `@Order(Ordered.HIGHEST_PRECEDENCE + 100)` và cờ `courseproject.integration.registration-providers.enabled`, không dùng `@Primary`).
  - Kiểm thử tích hợp thật M1 ↔ M2 trên PostgreSQL 18.7 (`src/test/java/vn/edu/ptit/courseproject/assessment/integration/`): `M1M2IntegrationTestSupport.java`, `M1M2EndToEndFlowIntegrationTest.java`, `M1M2ConcurrencyIntegrationTest.java`, `M1M2SeedCpm01IntegrationTest.java`.
- **Tệp sửa đổi**:
  - Chuẩn hóa thứ tự khóa toàn cục `(0) request lock → (1) lockClass → (2) projects → (3) supervisor_assignments → (4) milestones → (5) submissions → (6) grade_sheets → (7) business_exceptions`: `MilestoneService.java`, `SubmissionWriter.java`, `FeedbackWriter.java`, `GradingStartWriter.java`, `GradingFinalizeWriter.java`, `PublicationReturnWriter.java`, `PublicationPublishWriter.java`.
  - Đồng bộ ngữ nghĩa biên M1 ↔ M2: `SubmissionQueryService.java` (trả `List.of()` trong `FinalEvidence.opportunityEvidence()` khi `unresolved` hoặc thiếu phân công), `ClosureService.java` (kiểm tra kép `FinalEvidence`, `AssignmentQuery` và `MilestoneQuery`), `ProjectTransitions.java` (đảo kiểm tra quyền vai trò lên trước lỗi trạng thái; giữ tăng `projects.version + 1` ở mọi lần nộp cuối kỳ), `AssignmentService.java` (ném `INVALID_STATE` thay `VERSION_CONFLICT` khi thay GVHD trên hồ sơ `GRADED`/bảng không phải `DRAFT`).
  - Cập nhật 5 lớp `*Configuration.java` M1 trỏ sang `*ProviderBeans` (bổ sung `@Bean SubmissionQuery` và `@ConditionalOnMissingBean` cho 2 adapter scope).
  - Liên kết sidebar chéo cho GV phụ trách lớp: `StaffPages.java` (thêm `Lịch nộp` `/classes/{id}/milestones`) và `MilestoneController.java` (thêm nhóm `Đồ án` trỏ về `topic`, `review/queue`, `assignment`, `closure`).
  - Tắt bean M2 tự động bằng `courseproject.integration.registration-providers.enabled=false` trong 11 lớp `@SpringBootTest` độc lập cũ và gỡ `@Bean SubmissionQuery` trùng trong `SubmissionTestSupport.Dependencies`: `GroupFlowTest`, `MilestoneQueryIntegrationTest`, `MilestoneServiceIntegrationTest`, `MilestoneWebMvcTest`, `SubmissionTestSupport`, `SubmissionHttpIntegrationTest`, `FeedbackSeedIntegrationTest`, `GradingTestSupport`, `GradingSeedIntegrationTest`, `PublicationTestSupport`, `PublicationSeedIntegrationTest`.
- **Ảnh hưởng liên module**: Không chạm `public-api.txt` (18 interface / 57 phương thức), migration `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung (`config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`, `docker-compose.yml`), hay `docs/modules/registration/MODULE2.md`. Có chỉnh sửa trực tiếp các tệp biên `registration/` đã được Huy phê duyệt theo quyết định `D1`. `PRIMARY_ANNOTATIONS=0` trong `src/main/java`.
- **Kết quả kiểm thử thực tế**:
  - `npm run build:css` (Tailwind v4.3.5, `90 ms`) và `node --check src/main/resources/static/js/assessment/*.js`: đạt (`0` lỗi).
  - Biên dịch: `241` tệp Java chính + `102` tệp Java kiểm thử: đạt (`0` lỗi).
  - `git diff --check`: đạt (mã thoát `0`).
  - `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=M1M2EndToEndFlowIntegrationTest,GroupFlowTest,GroupSizePolicyTest,ResubmissionWindowTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,DatabaseStartupTest,ConsumerSeedParityTest,WebSecurityTest" test`: **91/91 đạt (0 lỗi, 0 bỏ qua)**.
  - Hồi quy toàn dự án `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" test` (PostgreSQL 18.7 Testcontainers + MockMvc): **401/401 đạt qua 72 lớp kiểm thử (0 lỗi, 0 bỏ qua, 03:37 min)**, gồm:
    - Tích hợp M1 ↔ M2 thật (`assessment/integration/`): **10/10** (`M1M2EndToEndFlowIntegrationTest` 4/4, `M1M2ConcurrencyIntegrationTest` 5/5 gồm đua `finalize ↔ thay đặc biệt` 0 deadlock, đua `AT07.4` riêng & toàn lớp, `AT06.2`, `AT12.8`, `M1M2SeedCpm01IntegrationTest` 1/1).
    - Module 2 (`registration`): **54/54** (`GroupFlowTest` 44/44, `GroupSizePolicyTest` 7/7, `ResubmissionWindowTest` 3/3).
    - Hợp đồng (`ContractSurfaceTest` + `jdeps`, `ProviderSelectionTest`, 3 `*ConsumerTest`, `SharedTypesTest`), toàn bộ 5 sub-module M1 và kiểm thử nền tảng: đạt 100%.
- **Việc tiếp theo / cần phối hợp**:
  - Sẵn sàng chờ **M3 (`academic` · Trần Thảo Nhi)** hoàn thiện `AccountQuery`, `ClassQuery`, `LecturerQuery`, `RubricQuery`, `AuditLogWriter`, `UI01`/`UI02` và chức năng kết thúc lớp.
  - Khi ghép M3: gỡ stub tương ứng trong `DevStubConfiguration` (không dùng `@Primary`), cập nhật `ProviderSelectionTest`/`ConsumerExpectations`, chạy E2E trình duyệt từ đăng nhập đến kết thúc lớp và diễn tập `AT16`. Đồng thời thống nhất với Nhi 3 điểm ngữ nghĩa hợp đồng đã ghi nhận: quyền gọi `getRelevantExceptions`, `getProject().supervisorId` khi `COMPLETED/NOT_COMPLETED`, và idempotent cho `resolveRegistrationOpeningBlock`.


### 2026-12-31 12:54 (+07:00) · Nhánh `Huy` (Trần Huy) · Hoàn thiện 4 điểm sau rà soát tích hợp M1 ↔ M2
- **Công việc / Mã liên quan**: Xử lý trọn bộ 4 điểm rà soát sau tích hợp M1 ↔ M2 (`ProjectTransitions` kiểm tra quyền GVHD trước lỗi trạng thái, lược truy vấn dư ở `ClosureService`, nối điều hướng 2 chiều Phòng Giáo vụ `UI03` ↔ `UI10`, bổ sung kiểm thử MockMvc chéo M1 + M2) · `UC-010`, `UC-038`, `UC-040`, `UC-055`, `UC-056`, `UC-065`, `AT20`, `AT21.1`, `AT22`.
- **Tệp tạo/sửa/xóa**:
  - Sửa `registration/registrationrequest/infrastructure/ProjectTransitions.java`: bổ sung kiểm tra phân công đang hoạt động (`supervisor_assignments` `ended_at is null`) trong `roleAllowed` cho nhánh GVHD trước khi xét `ClassStatus.ACTIVE`, giúp GV không được phân công luôn nhận `ACCESS_DENIED` kể cả khi lớp `CLOSED` hoặc hồ sơ chưa phân công.
  - Sửa `registration/closure/application/ClosureService.java`: bỏ `Optional<AssignmentQuery>` và `Optional<MilestoneQuery>` cùng 2 truy vấn lặp ở nhánh `basis="missing"` (dựa trực tiếp trên `SubmissionQueryService.getFinalSubmissionEvidence()` đã lọc `!opportunity.unresolved()`).
  - Sửa `registration/review/presentation/StaffPages.java` và `assessment/publication/presentation/PublicationController.java`: nối điều hướng 2 chiều cho Phòng Giáo vụ giữa `UI03` (`/registration/classes/{id}/enrollment`) và `UI10` (`/publications` khi lọc theo lớp hoặc xem chi tiết đồ án).
  - Tạo `src/test/java/vn/edu/ptit/courseproject/assessment/integration/M1M2WebMvcIntegrationTest.java` (3 ca: điều hướng chéo GV phụ trách & Phòng Giáo vụ, hồi quy `ACCESS_DENIED` trên `ProjectTransitions`, hồi quy `ClosureService` `basis="missing"` sau phân công muộn).
  - Ghi nối thêm nhật ký tại `docs/modules/assessment/MODULE1.md`.
- **Ảnh hưởng liên module**: Không chạm `public-api.txt`, `V001`–`V016`, `DevStubConfiguration`, vùng dùng chung hay `docs/modules/registration/MODULE2.md`; `0` annotation `@Primary` trong `src/main/java`.
- **Kết quả kiểm thử thực tế**:
  - `git diff --check`: đạt (mã thoát `0`).
  - `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=M1M2WebMvcIntegrationTest,M1M2EndToEndFlowIntegrationTest,M1M2ConcurrencyIntegrationTest,M1M2SeedCpm01IntegrationTest,GroupFlowTest,MilestoneWebMvcTest,PublicationWebMvcTest,PublicationSeedIntegrationTest,ContractSurfaceTest,ProviderSelectionTest" test`: **72/72 đạt qua 10 lớp (0 lỗi, 0 bỏ qua, 01:25 min)**, gồm `M1M2WebMvcIntegrationTest` 3/3.
  - `.\mvnw.cmd -B -ntp -Pdev "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ContractSurfaceTest,ProviderSelectionTest" test`: **4/4 đạt (0 lỗi, 0 bỏ qua)**.
- **Việc tiếp theo / cần phối hợp**:
  - Sẵn sàng commit trên nhánh `Huy` hoặc chờ ghép Module 3 (`academic` · Trần Thảo Nhi) để chạy E2E trình duyệt đầy đủ.

### 01/01/2027 12:18 (Asia/Ho_Chi_Minh) · Huy · Tích hợp bản 2 trên 4e25966

**M1 · UC-028–030, UC-038, UC-044, UC-046, FR07–12, BR11, BR14, BR17, BR24, AT07, AT12, AT15, AT21.** MilestoneQueryService nhận ngữ cảnh kiểm tra lịch đúng lớp. PublishedResultQueryService, PublicationRepository lọc theo bài cuối kỳ đã khóa và dùng mã tiêu chí lịch sử. ASSESSMENT_CONTRACTS.md mô tả BM12. Thêm AssessmentTestContext và sửa các lớp kiểm thử MilestoneWebMvcTest, SubmissionTestSupport, SubmissionHttpIntegrationTest, FeedbackSeedIntegrationTest, MilestoneQueryIntegrationTest, MilestoneServiceIntegrationTest, PublicationSeedIntegrationTest, PublicationTestSupport, GradingSeedIntegrationTest, GradingTestSupport, MilestoneTestSupport, M1M2IntegrationTestSupport, PublicationTestDependencies, PublishedResultQueryIntegrationTest để tách phạm vi, cập nhật hợp đồng và kiểm tra lọc.

- Phạm vi chung đã được Huy đồng ý. SecurityConfig mở GET và POST /login, giữ CSRF. DevStubConfiguration bỏ đăng ký 9 stub. Sửa WebSecurityTest, UiResourceTest, ProviderSelectionTest, ConsumerExpectations, ContractSurfaceTest và public-api.txt (18 interface, 63 phương thức). Thêm ThreeModuleContextTest chạy web thật bằng MockMvc và PostgreSQL 18.7. Không đổi migration.
- Đã chạy `npm run build:css`. Lượt đầu 13 ca M1–M2 lỗi trùng AccountQuery, sau tách context đạt 13/13. Các lượt Maven theo mẫu `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=..." test`. Nhóm `ThreeModuleContextTest,GroupFlowTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,TopicAndRegistrationLookupServiceTest,M1M2EndToEndFlowIntegrationTest,M1M2ConcurrencyIntegrationTest,M1M2SeedCpm01IntegrationTest,M1M2WebMvcIntegrationTest,AccountManagementIntegrationTest` đạt 80/80, 0 lỗi, 0 bỏ qua. Trước đó `-Pdev` nhóm `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,AssessmentConsumerTest,RegistrationConsumerTest,PublishedResultQueryIntegrationTest,ConsumerSeedParityTest,RubricIntegrationTest,M1M2EndToEndFlowIntegrationTest` đạt 31/31. Hai lượt có ca trùng. Ca mới tạo lớp từ đầu ở lượt sau thất bại khi đọc stamp rỗng của danh sách chưa có người, đang kiểm tra lại.
- Còn đối chiếu luồng từ lớp mới qua công bố, đóng lớp, giao dịch, trình duyệt, hai môi trường và phục hồi. Chưa tính đạt toàn bộ 130 AT.

### 01/01/2027 12:45 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Tích hợp bản 2

**M1 · UC-028–041, UC-048–052, UC-055–058, FR07–11, BR11, BR14, BR17, BR24, AT06.10, AT07, AT09, AT12, AT21.** M1M2IntegrationTestSupport, M1M2EndToEndFlowIntegrationTest thêm điểm dùng lại kịch bản, tách AcademicDoubles bằng profile. Thêm ThreeModuleProjectFlowTest, ThreeModuleConcurrencyTest với bean thật, đồng hồ thử, lỗi ghi audit, tranh khóa và kiểm chứng kết thúc lớp. Thêm AssessmentEvidenceQuery, JdbcAssessmentEvidence kiểm tra chứng cứ trong giao dịch M2. AssessmentProjectLock, JdbcClassProjectDirectory, JdbcSubmissionProjectScope, JdbcPublicationProjectScope dùng hợp đồng M2/M3. Sửa MilestoneProviderBeans, SubmissionProviderBeans, PublicationProviderBeans, MilestoneTestSupport và ASSESSMENT_CONTRACTS.md.

- Huy đã duyệt cả ba module, Security, kiểm thử chung, hợp đồng và gỡ 9 stub. Đợt này không gỡ thêm bean, không sửa migration. Sửa ThreeModuleContextTest, ContractSurfaceTest và public-api.txt từ 18 interface/64 phương thức sau khi bổ sung phân công lên 20/70 sau khi chuyển SQL. Kiểm tra phiên thật bằng MockMvc và PostgreSQL 18.7, tách khỏi nhóm kiểm thử dùng phiên dựng sẵn.
- Dùng `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=..." test`. Sau sửa stamp rỗng, `-Pdev ThreeModuleContextTest#newClassToStudentGroup` 1/1. Các nhóm sau có ca trùng nhau, mỗi nhóm 0 lỗi và 0 bỏ qua.
  - `ThreeModuleContextTest,ThreeModuleProjectFlowTest,M1M2EndToEndFlowIntegrationTest,LookupReportDashboardIntegrationTest,CatalogAndClassIntegrationTest` 19 ca đạt.
  - `ThreeModuleProjectFlowTest,ThreeModuleContextTest,ClassLifecycleIntegrationTest,GroupFlowTest` 64 ca đạt.
  - `ThreeModuleConcurrencyTest,ThreeModuleContextTest,LookupReportDashboardIntegrationTest,ResultReportServiceTest,MilestoneWebMvcTest` 19 ca đạt.
  - `-Pdev ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest` 21 ca đạt.
  - `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,GroupFlowTest,TopicAndRegistrationLookupServiceTest` 66 ca đạt.
- `ThreeModuleContextTest` với `-Pdev -Dspring.profiles.active=dev` và `-Pdemo -Dspring.profiles.active=docker` đạt 6/6 mỗi lượt trước đợt tách SQL. `npm run test:ui` đạt 160 kiểm tra bản xem trước. `mvnw.cmd clean`, `npm ci`, `npm run build:css`, `mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify` chạy 474 ca, 468 đạt, 1 thất bại, 5 lỗi, không bỏ qua. LoginTemplateTest sửa kỳ vọng GET /login khi không có datasource, đạt lại 3/3. SemesterExampleConfig tách bộ ghi thử và quét đủ repository JPA sau khi phát hiện thiếu JpaMilestoneRepository, SemesterExampleTest đạt lại 5/5.
- Sau tách SQL, `ThreeModuleContextTest,ContractSurfaceTest,ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,LookupReportDashboardIntegrationTest,GroupFlowTest,TopicAndRegistrationLookupServiceTest,ThreeModuleProjectFlowTest,ThreeModuleConcurrencyTest,M1M2EndToEndFlowIntegrationTest,MilestoneServiceIntegrationTest,SubmissionQueryIntegrationTest` đạt 100/100. Bộ chọn có thêm tên PublicationServiceIntegrationTest không khớp lớp nào, kiểm tra riêng PublicationWorkflowIntegrationTest ở lượt tiếp. Tiếp tục kiểm tra lịch chạy nền, gói Docker và lượt verify bổ sung Huy đã đồng ý.

### 01/01/2027 12:56 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Kết quả xác minh

**M1 · UC-028–041, UC-048–052, FR07–11, BR11, BR14, BR17, AT07–09, AT12, AT14, AT16.**

- Cập nhật ThreeModuleContextTest chờ Spring chạy lịch trên luồng nền, chu kỳ thử 500 ms. Nhóm `-Pdev -Dtest=ThreeModuleContextTest,ThreeModuleProjectFlowTest,PublicationWorkflowIntegrationTest,PublicationSeedIntegrationTest,SubmissionClassReportIntegrationTest,ProviderSelectionTest,ContractSurfaceTest,RegistrationConsumerTest,AssessmentConsumerTest,AcademicConsumerTest test` đạt 31/31. Lượt toàn bộ bổ sung sau clean và dựng CSS đạt 471/474, 2 thất bại và 1 lỗi ở DockerStorageStartupTest, không bỏ qua. Sửa MilestoneProviderBeans và JdbcAssessmentEvidence để đăng ký bộ kiểm chứng khi đủ phụ thuộc, kể cả context không có web, tránh tạo trong chế độ tắt datasource. `-Pdev -Dtest=DockerStorageStartupTest test` đạt 3/3.
- Sau sửa, `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=DockerStorageStartupTest,DatabaseStartupTest,SeedModeTest,ProviderSelectionTest,ContractSurfaceTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,WebSecurityTest,ThreeModuleContextTest,ThreeModuleProjectFlowTest,ThreeModuleConcurrencyTest,M1M2EndToEndFlowIntegrationTest,MilestoneQueryIntegrationTest,SemesterExampleTest,LoginTemplateTest" verify` đạt 65/65, 0 lỗi, 0 bỏ qua. Gói JAR chính thức có JdbcAssessmentEvidence và JdbcProjectLocks, không thấy seed, stub hay dữ liệu CPM01 trong BOOT-INF/classes. Tổng hợp báo cáo mới nhất của 95 lớp đạt 474/474 qua nhiều lượt. Theo yêu cầu của Huy không chạy lại toàn bộ lần thứ ba.
- AT01, AT15–17, NFR04–05. Chạy `docker compose up -d --build --wait` với project riêng, Development dùng `docker compose up -d --wait postgres` và `.\mvnw.cmd -B -ntp -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"`. Chrome 390 px kiểm tra đăng nhập theo vai trò, điều hướng, lịch sử, CSV, tải bài và chặn phiên đổi mật khẩu. Trên lớp thử, Esc/Hủy trả tiêu điểm không POST, xác nhận tạo đúng một POST được chặn tại trình duyệt. Phục hồi pg_dump và kho tệp ở bộ Docker riêng với seed tắt, Flyway 016, 6 bảng đã công bố, SHA-256 khớp 26/26 tệp, tải lại một bài qua HTTP khớp. Trước lần thay đổi đăng ký bean cuối, đo trang 20 đề tài với 20 phiên, 10 lớp × 50 sinh viên, 200 lượt đọc sau làm nóng, p95 397 ms. Docker Linux 8 CPU, khoảng 15,5 GiB. Đây là số đo tham khảo. Đã dừng các container thử, giữ volume.
- Thay đổi chung đã duyệt, không thêm migration, hợp đồng hoặc gỡ thêm stub trong đợt xác minh. Giữ checkbox. Cần tiếp tục nghiệm thu trọn hành trình UI01–UI11 từ lớp mới tới đóng lớp, toàn bộ nhánh của 130 AT và kiểm tra đầy đủ sau phục hồi.


### 2027-01-01 14:18 (+07:00) · Trần Huy · Khắc phục sau kiểm tra tích hợp 3 module (M1)
- **Công việc / Mã liên quan**: Đồng bộ nhóm menu `Tổng quan` và menu tài khoản (`/profile`, `/change-password`) trên toàn bộ controller giao diện M1 (`UI07`–`UI10`); bổ sung kiểm tra quyền trước chuyển kiểu ID (`403` trước `400`) cho `MilestoneController` và `ProjectMilestoneController` · `UC-028`–`UC-041`, `UC-048`–`UC-056`, `UC-064`, `UC-069`, `AT13`, `AT17`.
- **Tệp tạo/sửa/xóa**:
  - Sửa `assessment/milestone/application/{MilestoneService,MilestoneQueryService}.java` (bổ sung `requireLecturerActor`, `requireStudentActor`).
  - Sửa `assessment/milestone/presentation/{MilestoneController,ProjectMilestoneController}.java` (chuyển `@PathVariable`/`@RequestParam` ID sang `String`, kiểm tra quyền actor trước `parsePositiveId`, bổ sung nhóm `Tổng quan` + menu tài khoản).
  - Sửa `assessment/publication/presentation/PublicationController.java`, `assessment/submission/presentation/SubmissionController.java`, `assessment/feedback/presentation/{FeedbackController,SupervisedProjectController}.java`, `assessment/grading/presentation/GradingController.java` (bổ sung nhóm `Tổng quan` quay về `/dashboard`, `/reports/results` và menu tài khoản; giữ nguyên điều kiện ẩn `/supervision` khi thiếu `SubmissionFeedbackCounter` và ẩn `/registration/classes/{id}/enrollment` khi `classId == null`).
  - Sửa kiểm thử `assessment/milestone/presentation/MilestoneWebMvcTest.java` (bổ sung ca `403` trước `400` với ID không phải số) và `integration/ThreeModuleContextTest.java`.
- **Ảnh hưởng liên module**: Không đổi `contracts/`, `public-api.txt` (20 interface / 70 phương thức), migration `V001`–`V016`, `DevStubConfiguration`, `shared/`, `layouts/` hay `fragments/`; `0` annotation `@Primary` trong `src/main/java`. Đã đồng bộ 1 dòng `GET /` trong `config/SecurityConfig.java` và kiểm thử `ProviderSelectionTest.java` / `WebSecurityTest.java` (được người dùng duyệt trong kế hoạch khắc phục).
- **Kết quả kiểm thử**:
  - `npm run build:css` (Tailwind v4.3.5, `73 ms`), `node --check` toàn bộ JS, `git diff --check`: đạt (0 lỗi).
  - Bộ kiểm thử chuẩn (22 lớp, PostgreSQL 18.7 Testcontainers, `-Duser.timezone=Asia/Ho_Chi_Minh`): **131/131 đạt (0 lỗi, 0 bỏ qua)** gồm `ContractSurfaceTest`, `ProviderSelectionTest`, `ThreeModuleContextTest` (7/7), `ThreeModuleProjectFlowTest`, `ThreeModuleConcurrencyTest`, `M1M2WebMvcIntegrationTest`, `MilestoneWebMvcTest`, `SubmissionNavigationIntegrationTest`, `PublicationWebMvcTest`, `WebSecurityTest`, `UiResourceTest`, `LoginTemplateTest`, `DatabaseStartupTest`, `DockerStorageStartupTest`, `LookupReportDashboardIntegrationTest`, `ResultReportServiceTest`, `AuthenticationIntegrationTest`, `PasswordPolicyTest`, `GroupFlowTest` và 3 `*ConsumerTest`.
  - Bộ kiểm thử `-Pdev -Dspring.profiles.active=dev`: `ContractSurfaceTest`, `ProviderSelectionTest`, `ThreeModuleContextTest` → **11/11 đạt (0 lỗi, 0 bỏ qua)**.
- **Việc tiếp theo / cần phối hợp**: Sẵn sàng kiểm tra thủ công trên trình duyệt toàn hành trình `UI01`–`UI11` từ tạo lớp tới kết thúc lớp và hoàn tất các nhánh `AT` còn lại.


### 2027-01-01 17:12 (+07:00) · Trần Huy · Hoàn thiện M4 (dọn stub cũ, sửa tràn ngang UI10, tích checkbox, biên bản nghiệm thu)
- **Công việc / Mã liên quan**: Hoàn thiện mốc M4 tích hợp 3 module — dọn 10 tệp stub dev không còn dùng, sửa lỗi tràn ngang `390×844` trên `UI10`, cập nhật hướng dẫn (`README.md`, `GETTING_STARTED.md`, `BACKEND_GUIDE.md`), tích 83/86 checkbox thỏa điều kiện trong `docs/modules/assessment/REQUIREMENTS.md`, lập biên bản nghiệm thu `docs/testing/2027-01-01-tich-hop-3-module-v1.0.md` · `UC-028`–`041`, `UC-048`–`052`, `UC-055`–`056`, `NFR05`, `AT01`–`AT23`.
- **Tệp tạo/sửa/xóa**:
  - Xóa 10 tệp stub cũ không còn dùng trong `src/dev/java/vn/edu/ptit/courseproject/support/stubs/` (giữ nguyên `DevStubConfiguration.java` và `support/seed/*`).
  - Sửa 4 vị trí `class="table-wrap"` → `class="scroll"` (Base UI `components.css`): `templates/assessment/publication/list.html`, `fragments/finalization-matrix.html`, `fragments/publication-history.html` (2 chỗ).
  - Cập nhật `docs/modules/assessment/REQUIREMENTS.md` (`83/86` `[x]`; giữ `[ ]` cho `3.6.2`, `4.6.3`, `5.6.3` vì đợt tích hợp 3 module có chủ đích mở rộng `public-api.txt`, cập nhật `DevStubConfiguration` và `SecurityConfig`).
  - Cập nhật `README.md`, `docs/guides/GETTING_STARTED.md`, `docs/guides/BACKEND_GUIDE.md` và tạo mới `docs/testing/2027-01-01-tich-hop-3-module-v1.0.md`.
- **Ảnh hưởng liên module**: Không thay đổi `contracts/`, `public-api.txt` (20 interface / 70 phương thức), migration `V001`–`V016`, `DevStubConfiguration`, `shared/`, `layouts/` hay `fragments/`. `0` annotation `@Primary` và `0` import `Primary` trong `src/main/java`.
- **Kết quả kiểm thử thực tế**:
  - `npm run build:css` (Tailwind v4.3.5): đạt (`71 ms`).
  - Base UI Chrome (`UI_CHECK_08=1 npm run test:ui`): **210/210 viewport checks OK**, `errors: []`.
  - E2E Chrome thực tế (`ThreeModuleBrowserScenario`, 46 trang × 2 viewport `1280×800`, `390×844`): **92/92 checks OK**, `errors: []`.
  - `-Pdev -Dspring.profiles.active=dev` (`ContractSurfaceTest,ProviderSelectionTest,ThreeModuleContextTest`): **11/11 đạt**.
  - `-Pdemo -Dspring.profiles.active=docker` (`ContractSurfaceTest,ThreeModuleContextTest`): **9/9 đạt**.
  - `.\mvnw.cmd -B -ntp "-Duser.timezone=Asia/Ho_Chi_Minh" verify`: **95 lớp · 480/480 đạt** (0 lỗi, 0 thất bại, 0 bỏ qua), `BUILD SUCCESS`.
  - Kiểm kê JAR `prod`: **0** tệp seed/stub/`CPM01`; **16** migration; **1** CSS nén; **97** template.
- **Việc tiếp theo / cần phối hợp**: Sẵn sàng để cả nhóm rà soát, commit/gắn thẻ phát hành v1.0 và trình diễn bảo vệ (không tự động `git commit`/`push`).

## 01/01/2027 20:14 +07:00 · Trần Huy · Huy · Bổ sung nghiệm thu xuyên module

- UC-028–041, UC-048–052, FR07–FR12, BR11–BR17, BR24, AT06.4/9, AT07.15, AT09.2, AT14.2, AT21.1, AT22.3. Trước M4 sửa verification-summary.html và decision-forms.html của publication dùng #lists.size để tránh HTTP 500 khi có cảnh báo và hai thành viên. Thêm ca trong PublicationWebMvcTest, mở rộng ThreeModuleProjectFlowTest về hạn riêng, hồ sơ được bảo vệ, đề tài đã duyệt và lớp chưa mở.
- Thêm src/test/java/vn/edu/ptit/courseproject/integration/ThreeModuleBrowserScenario.java. Chạy Java với PostgreSQL tạm và Playwright Chrome headless. ATLIVE qua tạo lớp, nộp hai bản, thay GVHD, trả, chốt lại, công bố và đóng. Hai lần nạp lại ứng dụng giữ cùng DB. CSV hai dòng đúng 8,60 và 8,10.
- Maven test với -Dtest=PublicationWebMvcTest#rendersWarningsAndMemberCountAfterReturnAndRefinalization đạt 1/1. Nhóm `-Dtest=ThreeModuleProjectFlowTest#at07_15PrivateDeadlineAndAt22_3ProtectedSubmission+at05_5ApprovedTopicCannotBeChanged+at22_11NoAbsenceBeforeActualOpening,GroupFlowTest#at19_1AndAt19_3LockedMembersSurviveWithdrawal` đạt 3/4, sửa JOIN trong kiểm thử và chạy riêng at05_5ApprovedTopicCannotBeChanged đạt 1/1, không bỏ qua.
- Sau M4 thêm ca ThreeModuleProjectFlowTest kiểm tra lỗi luồng tệp, từ chối nộp sau khóa, chặn đóng khi chấm, đã chốt và đã công bố, chặn đổi GVHD sau công bố.
- Sau M4 chạy riêng `.\mvnw.cmd -B -ntp -Pdev "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=ThreeModuleProjectFlowTest#at14_2BrokenUploadAndAt09_2At22_3At06_4AfterGrading,GroupFlowTest#at22_2MissingFinalReleasesOneSlotAtCapacity" test`. M1 đạt 1, M2 lỗi thiết lập Mockito gọi đồng hồ trong khi khai báo mock. Tách thời điểm và chạy riêng GroupFlowTest#at22_2MissingFinalReleasesOneSlotAtCapacity đạt 1/1. Không bỏ qua.
- Không đổi hợp đồng, migration, stub hay vùng dùng chung sản xuất trong đợt nghiệm thu. Có dùng kiểm thử tích hợp chung. Dùng lại báo cáo 480/480 prod của Huy trước các ca mới, không chạy lại toàn bộ. Không cần phối hợp thêm cho các lỗi đã sửa. Giữ nguyên checkbox.

## 02/01/2027 00:13 +07:00 · Trần Huy · Huy · Giao diện Đánh giá theo kế hoạch 1.3

- UC-028–041, UC-048, UC-055, UC-056, UC-064, UC-069. FR07–FR12, BR11–BR17, BR24. Đối chiếu AT07.1–2, AT09.1, nhóm AT10, AT11 và AT12.
- Sửa hiển thị lần chốt theo số thứ tự và thêm kiểm thử khi chốt lại. Giữ nguyên khóa giao dịch. Tách cụm nút khỏi ô bảng, dùng ba thẻ thống kê, trình bày lịch nhóm theo từng mốc, cập nhật nội dung và bố cục biểu mẫu, phản hồi, chấm điểm và công bố. Hỗ trợ kéo thả một tệp, giữ nút chọn và kiểm tra ở máy chủ.
- Các tệp sửa trong module (không thêm hoặc xóa tệp nguồn), cùng mục ghi nối này trong docs/modules/assessment/MODULE1.md
  - src/main/java/vn/edu/ptit/courseproject/assessment/grading/presentation/GradingController.java
  - src/main/java/vn/edu/ptit/courseproject/assessment/milestone/presentation/MilestoneController.java
  - src/main/java/vn/edu/ptit/courseproject/assessment/publication/domain/PublicationPolicy.java
  - src/main/java/vn/edu/ptit/courseproject/assessment/publication/presentation/PublicationController.java
  - src/main/resources/static/js/assessment/submission-form.js
  - src/main/resources/templates/assessment/feedback/fragments/feedback-list.html
  - src/main/resources/templates/assessment/feedback/fragments/registration-history.html
  - src/main/resources/templates/assessment/feedback/project-detail.html
  - src/main/resources/templates/assessment/feedback/version-feedbacks.html
  - src/main/resources/templates/assessment/grading/detail.html
  - src/main/resources/templates/assessment/grading/fragments/finalization-history.html
  - src/main/resources/templates/assessment/grading/fragments/grade-matrix.html
  - src/main/resources/templates/assessment/grading/fragments/locked-submission.html
  - src/main/resources/templates/assessment/milestone/detail.html
  - src/main/resources/templates/assessment/milestone/extend.html
  - src/main/resources/templates/assessment/milestone/form.html
  - src/main/resources/templates/assessment/milestone/fragments/opportunity-evidence.html
  - src/main/resources/templates/assessment/milestone/list.html
  - src/main/resources/templates/assessment/milestone/project-schedule.html
  - src/main/resources/templates/assessment/milestone/verify-opportunity.html
  - src/main/resources/templates/assessment/publication/detail.html
  - src/main/resources/templates/assessment/publication/fragments/decision-forms.html
  - src/main/resources/templates/assessment/publication/fragments/publication-history.html
  - src/main/resources/templates/assessment/publication/fragments/verification-summary.html
  - src/main/resources/templates/assessment/publication/list.html
  - src/main/resources/templates/assessment/submission/detail.html
  - src/main/resources/templates/assessment/submission/fragments/submission-form.html
  - src/test/java/vn/edu/ptit/courseproject/assessment/publication/presentation/PublicationWebMvcTest.java

- Ảnh hưởng liên module không có. Không đổi vùng chung, hợp đồng, migration hay stub.
- npm.cmd run build:css đạt. Lần đầu Maven bị giới hạn tải thư viện, chạy lại ngoài sandbox với Docker Linux WSL2. .\mvnw.cmd -B -ntp -Pdev -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=PublicationPolicyTest,PublicationWebMvcTest,GradingWebMvcTest,MilestoneWebMvcTest test đạt 19/19. Thay danh sách bằng SubmissionWebMvcTest,FeedbackWebMvcTest,PublicationWebMvcTest,GradingWebMvcTest,MilestoneWebMvcTest đạt 22/22 và chạy lại sau khi sửa bảng, bố cục đạt 22/22. Không lỗi hoặc bỏ qua trong các lần hoàn tất. Tổng 27 ca riêng biệt.
- Chrome headless trên thành phần cô lập với Playwright, 5 ca thả tệp và kiểm tra 3 dòng lịch nộp có đủ 4 nút ở 320, 390, 768, 1024, 1280, 1440 px đều đạt. Chưa nghiệm thu trên toàn ứng dụng hoặc chạy toàn bộ kiểm thử.
- Tiếp theo cần phối hợp vùng chung và hai module còn lại trước khi áp dụng màu và khung đồng bộ, kiểm tra lại giao diện thật theo vai trò, đối chiếu ảnh và nghiệm thu liên module.

## 02/01/2027 01:18 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Giao diện máy tính

- Đồng bộ màu đỏ, nền, bố cục, điều hướng, trang lỗi và hướng dẫn dùng chung. Chỉnh lịch nộp, nộp tệp, chấm và công bố. Hiển thị thời điểm công bố thay mã nội bộ, giữ nguyên định danh khi gửi.
- Phạm vi đối chiếu UC-028–041, UC-048, UC-055–056, UC-064, UC-069, FR07–12, BR11–17, BR24, AT07.1–2, AT09.1, AT10–12.
- Người dùng đã duyệt phối hợp cả ba module và phần chung, sau đó giới hạn nghiệm thu trên máy tính. Giữ bản gốc 1.3 trong plan/. Danh sách dùng chung ghi ở MODULE1.md. Không thay đổi hợp đồng, migration, stub hoặc xác thực.
- Tệp thay đổi trong đợt này, không xóa tệp
  - design-system/assets/preview.js
  - design-system/check.mjs
  - design-system/MASTER.md
  - docs/guides/FRONTEND_GUIDE.md
  - docs/guides/UI_COMPONENTS.md
  - src/main/frontend/css/base.css
  - src/main/frontend/css/components.css
  - src/main/frontend/css/layout.css
  - src/main/frontend/css/tokens.css
  - src/main/java/vn/edu/ptit/courseproject/assessment/grading/presentation/GradingController.java
  - src/main/java/vn/edu/ptit/courseproject/assessment/milestone/domain/MilestoneSchedulePolicy.java
  - src/main/java/vn/edu/ptit/courseproject/assessment/milestone/presentation/MilestoneController.java
  - src/main/java/vn/edu/ptit/courseproject/assessment/publication/domain/PublicationPolicy.java
  - src/main/java/vn/edu/ptit/courseproject/assessment/publication/presentation/PublicationController.java
  - src/main/java/vn/edu/ptit/courseproject/shared/web/PageShell.java
  - src/main/resources/static/js/assessment/submission-form.js
  - src/main/resources/static/js/shared/sidebar.js
  - src/main/resources/templates/assessment/feedback/fragments/feedback-list.html
  - src/main/resources/templates/assessment/feedback/fragments/registration-history.html
  - src/main/resources/templates/assessment/feedback/project-detail.html
  - src/main/resources/templates/assessment/feedback/version-feedbacks.html
  - src/main/resources/templates/assessment/grading/detail.html
  - src/main/resources/templates/assessment/grading/fragments/finalization-history.html
  - src/main/resources/templates/assessment/grading/fragments/grade-matrix.html
  - src/main/resources/templates/assessment/grading/fragments/locked-submission.html
  - src/main/resources/templates/assessment/milestone/detail.html
  - src/main/resources/templates/assessment/milestone/extend.html
  - src/main/resources/templates/assessment/milestone/form.html
  - src/main/resources/templates/assessment/milestone/fragments/opportunity-evidence.html
  - src/main/resources/templates/assessment/milestone/list.html
  - src/main/resources/templates/assessment/milestone/project-schedule.html
  - src/main/resources/templates/assessment/milestone/verify-opportunity.html
  - src/main/resources/templates/assessment/publication/detail.html
  - src/main/resources/templates/assessment/publication/fragments/decision-forms.html
  - src/main/resources/templates/assessment/publication/fragments/publication-history.html
  - src/main/resources/templates/assessment/publication/fragments/verification-summary.html
  - src/main/resources/templates/assessment/publication/list.html
  - src/main/resources/templates/assessment/submission/detail.html
  - src/main/resources/templates/assessment/submission/fragments/submission-form.html
  - src/main/resources/templates/error/400.html
  - src/main/resources/templates/error/403.html
  - src/main/resources/templates/error/404.html
  - src/main/resources/templates/error/409.html
  - src/main/resources/templates/error/500.html
  - src/main/resources/templates/fragments/layout/navbar.html
  - src/main/resources/templates/fragments/layout/sidebar.html
  - src/main/resources/templates/layouts/auth.html
  - src/test/java/vn/edu/ptit/courseproject/assessment/publication/presentation/PublicationWebMvcTest.java

- Kiểm tra chung trên môi trường thử riêng. npm.cmd run build:css thành công, npm.cmd run test:ui đạt 160 kiểm tra. Maven theo nhóm có giao nhau, nhóm web và tích hợp đạt 151/151, sau đó các nhóm liên quan đạt 44/44 và 42/42, không bỏ qua.
- .\mvnw.cmd -B -ntp -Pdev -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=MilestoneSchedulePolicyTest,MilestoneWebMvcTest,GradingWebMvcTest,PublicationWebMvcTest,GroupFlowTest,AccountManagementIntegrationTest,LookupReportDashboardIntegrationTest test đạt 78/79, lỗi câu thông báo xác nhận. Sau khi chỉnh, chạy lại với -Dtest=GroupFlowTest#at06_10_verifiedScheduleAndSpecialTransferRollback đạt 1/1, không lỗi, không bỏ qua.
- Chrome qua Playwright ở 1024, 1280, 1366, 1440 và 1920 px. 290 lượt kiểm tra bố cục và 20 thao tác bàn phím đạt. Truy cập trực tiếp lớp ngoài quyền trả 403. Kiểm tra bổ sung bằng sinh viên đúng lớp đạt 65/65, hiển thị hạn riêng của nhóm.
- Chưa chạy toàn bộ bộ kiểm thử hoặc triển khai lên phiên đang dùng. Tiếp theo đối chiếu trực quan trên máy tính khi nghiệm thu cùng nhóm.

## 02/01/2027 11:09 (Asia/Ho_Chi_Minh) · Trần Huy / Huy · Giao diện máy tính

Kế hoạch plan/2027-01-02-ke-hoach-khac-phuc-18-van-de-giao-dien.md · UC-028–041, UC-048, UC-055–056, UC-064, UC-069 · FR08–12 · BR11–17, BR24 · AT07, AT09–13, AT21, AT23

- Mục 4, 16. Sinh viên L05 mở Bài nộp từ mốc cuối kỳ. Mốc tiến độ đã đóng vẫn ghi v1 đúng hạn và một phản hồi. Mốc cuối kỳ ghi chưa nộp và có biểu mẫu. SubmissionNavigationIntegrationTest, SubmissionWebMvcTest, FeedbackWebMvcTest.
- Mục 8, 11. Giáo vụ L05 mở Nhóm 7 từ hàng chờ, xem lần chốt thứ hai, tệp L5-N7-1.zip và lời giải thích làm tròn hai chữ số. Giảng viên L05 thấy v2 nộp trễ khi chấm Nhóm 3. Không sửa công thức. PublicationWebMvcTest, GradingWebMvcTest.
- Mục 2, 17. Quay lại hàng chờ giữ lớp, tab và phân trang. Bổ sung ngữ cảnh lớp cho các liên kết chung. ThreeModuleContextTest.
- Mục 13. Chỉ cập nhật bộ mẫu mới, hồ sơ admin01 hiển thị Trần Minh Anh. SeedDataTest. Tên cũ trên cơ sở dữ liệu đang dùng được giữ nguyên.

Tệp sửa trong đợt này (phần dùng chung và dữ liệu mẫu liệt kê tại MODULE1.md)

- src/dev/java/vn/edu/ptit/courseproject/support/seed/SeedImporter.java
- src/dev/resources/db/seed/01_accounts.sql
- src/dev/resources/db/seed/10_submissions_and_feedbacks.sql
- src/main/frontend/css/components.css
- src/main/java/vn/edu/ptit/courseproject/assessment/feedback/presentation/FeedbackController.java
- src/main/java/vn/edu/ptit/courseproject/assessment/feedback/presentation/SupervisedProjectController.java
- src/main/java/vn/edu/ptit/courseproject/assessment/grading/presentation/GradingController.java
- src/main/java/vn/edu/ptit/courseproject/assessment/milestone/presentation/MilestoneController.java
- src/main/java/vn/edu/ptit/courseproject/assessment/milestone/presentation/ProjectMilestoneController.java
- src/main/java/vn/edu/ptit/courseproject/assessment/publication/domain/PublicationPolicy.java
- src/main/java/vn/edu/ptit/courseproject/assessment/publication/presentation/PublicationController.java
- src/main/java/vn/edu/ptit/courseproject/assessment/submission/presentation/SubmissionController.java
- src/main/java/vn/edu/ptit/courseproject/assessment/submission/presentation/viewmodel/SubmissionPage.java
- src/main/java/vn/edu/ptit/courseproject/shared/web/PageShell.java
- src/main/resources/templates/assessment/publication/detail.html
- src/main/resources/templates/assessment/publication/fragments/finalization-matrix.html
- src/main/resources/templates/assessment/publication/list.html
- src/main/resources/templates/assessment/submission/detail.html
- src/main/resources/templates/assessment/submission/fragments/version-history.html
- src/test/java/vn/edu/ptit/courseproject/assessment/submission/presentation/SubmissionNavigationIntegrationTest.java
- src/test/java/vn/edu/ptit/courseproject/integration/ThreeModuleContextTest.java

- Phối hợp cả ba module và phần giao diện dùng chung theo phê duyệt của Huy. Không đổi contracts, migration, schema, cơ chế xác thực hay stub.
- Kết quả chung, chỉ tính một lần cho cả ba module. .\mvnw.cmd -B -ntp -Pdev -Duser.timezone=Asia/Ho_Chi_Minh -Dtest=<nhóm liên quan> test. Đợt đầu 118/122, đã sửa bốn lỗi và kiểm tra lại nhóm liên quan 37/37. Đợt cuối 97/97. Tổng hợp báo cáo mới nhất của từng lớp trong target/dev/surefire-reports từ 01:43 có 25 lớp, 184 đạt, 0 lỗi, 0 bỏ qua. Chưa chạy toàn bộ bộ kiểm thử.
- npm.cmd run build:css thành công, npm.cmd run test:ui đạt 160 lượt. Chrome với dữ liệu tách biệt ghi nhận 143 lượt mở trang trên 6 tài khoản, không tràn ngang. Sáu màn hình mẫu kiểm tra thêm ở 125% và 150% với giảm chuyển động, 12/12 không tràn ngang.
- Còn nghiệm thu trực quan trên dữ liệu máy hiện tại. Chưa kiểm tra mọi tổ hợp dữ liệu và mức phóng trên từng trang thật. Chỉ thay dữ liệu cũ khi được duyệt riêng.
