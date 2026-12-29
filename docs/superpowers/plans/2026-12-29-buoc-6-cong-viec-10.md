# Bước 6 · Công việc 10 · Bàn giao và kiểm chứng mốc M3

**Bản 2 · 29/12/2026 · Huy đã duyệt**

**Mục tiêu** — Hoàn thiện bộ tài liệu hướng dẫn bàn giao để Vinh và Nhi tự dựng được môi trường từ một bản sao sạch chỉ chứa `course-project-management/`, kiểm chứng sao lưu và phục hồi đồng bộ PostgreSQL + kho tệp (phần kỹ thuật AT16 & NFR06), và thực hiện **một lượt kiểm thử toàn bộ phần nền** (`clean → npm ci → build:css → verify`) chốt **Mốc M3 (Bàn giao nền tảng) trên máy Huy**.

**Căn cứ** — [Kế hoạch nền tảng v1.0 (§1, §3-10, §4, §6)](2026-12-28-nen-tang-dung-chung-v1.0.md), [Điều phối 04–10 (§1 quyết định 1A/2B, §8, §9)](2026-12-29-buoc-6-thuc-hien-04-10.md), [Bản đồ kiến trúc (§6)](../../architecture/ARCHITECTURE_MAP.md), [Migration Guide](../../database/MIGRATION_GUIDE.md), [Seed Data](../../database/SEED_DATA.md), [Ma trận AT (AT01, AT16)](../../testing/ACCEPTANCE_MATRIX.md), [Biên bản M2](../../testing/2026-12-29-nen-tang-v1.0-m2.md) và [Biên bản 09](../../testing/2026-12-29-nen-tang-v1.0-09.md).

**Phạm vi và giới hạn**
- Giữ nguyên `V001`–`V016`, [chữ ký hợp đồng](../../../src/test/resources/contracts/public-api.txt), kế hoạch v1.0 đã duyệt, phân công 5.0 và checkbox của người dùng.
- **Không tự ý** khởi tạo Git, commit, push, merge hay tạo worktree.
- **Bảo toàn tuyệt đối** `.env` cá nhân, volume `cpm-dev_postgres_data` và toàn bộ container/volume dự án Smart Builder (cổng `5433`).
- Chạy **đúng một lượt** `clean → npm ci → build:css → verify` cho mốc **M3** đã duyệt. Nếu phát sinh lỗi, chỉ sửa nguyên nhân rồi chạy nhóm chịu ảnh hưởng; chỉ chạy thêm lượt toàn bộ khi có xác nhận của Huy.
- **Phân tách kết luận**: Công việc 10 trên máy Huy chốt **M3 sẵn sàng bàn giao trên máy Huy**; xác nhận **M1/M2/M3 toàn nhóm** chờ bằng chứng chạy thử từ bản sao sạch trên máy của Vinh và Nhi sau bàn giao theo phương án **2B**; nghiệm thu tích hợp **M4** (đăng nhập thật UI01, 11 luồng giao dịch, 23 nhóm AT / 130 ca) chờ các module nghiệp vụ thật.

---

## 1. Phân tích hiện trạng trước Công việc 10

| Hạng mục | Hiện trạng thực tế | Khoảng trống cần xử lý ở Công việc 10 |
| --- | --- | --- |
| Tài liệu hướng dẫn (`docs/guides/`) | Đã có `BACKEND_GUIDE.md`, `FRONTEND_GUIDE.md`, `UI_COMPONENTS.md`; gốc có `README.md` ngắn (chủ yếu 07–08) và `docker/postgres/README.md` | Còn thiếu **4 tệp** theo `ARCHITECTURE_MAP.md` §6 và kế hoạch v1.0 §3 (10): `GETTING_STARTED.md`, `DOCKER_GUIDE.md`, `GIT_WORKFLOW.md`, `TROUBLESHOOTING.md`. Cần nâng cấp `README.md` thành cổng vào hoàn chỉnh và bổ sung liên kết chéo cho 3 guide cũ. |
| Phụ thuộc tài liệu ngoài repo | Có 3 tệp (`PROJECT_ARCHITECTURE.md`, `REQUIREMENTS.md`, `TECHNOLOGY_PROFILE.md`) dẫn `../RULE_ver12.md` bên ngoài `course-project-management/` | Khi Vinh và Nhi chỉ nhận bản sao dự án, các liên kết ngoài repo sẽ không mở được. Cần chỉ rõ trong `GETTING_STARTED.md` rằng bộ trích đầy đủ đã nằm trong `docs/business/` và `docs/rules/`, đồng thời kiểm tra dựng từ bản sao chỉ có project. |
| Sao lưu & phục hồi đồng bộ (AT16 / NFR06) | Đã kiểm chứng seed CPM01 (05) và volume Full Docker (09), chưa có phép thử `pg_dump` + đóng gói kho tệp cùng mốc rồi `pg_restore` sang cặp mới cô lập | Cần thực hiện đầy đủ trên cặp Compose cô lập (`cpm-bak-src` → `cpm-bak-dst`), đối chiếu toàn bộ bảng chính, riêng lớp `L06` (`CLOSED`, công bố, Không hoàn thành, `sv19` chưa tham gia) và 26/26 SHA-256 tệp. |
| Kiểm thử tự động & bằng chứng `target/` | Có **26 lớp `*Test.java`** (25 lớp M2 / 156 ca + `DockerStorageStartupTest` ở 09 / 3 ca = **159 ca**). `target/` đang chứa 53 file log và `target/ui-evidence/` sẽ mất khi `clean` | Xác nhận mọi biên bản `01`–`09` và `M2` đã lưu bền vững trong `docs/testing/`, sau đó chạy 1 lượt toàn bộ M3 (`clean → npm ci → build:css → verify`), kiểm tra JAR mặc định và chạy lại Chrome (`UI_CHECK_08=1`). |

---

## 2. Các đầu việc triển khai (5 bước)

### 10.1 · Hoàn thiện bộ tài liệu bàn giao (8 tài liệu hướng dẫn)
- [ ] Tạo `docs/guides/GETTING_STARTED.md`:
  - Yêu cầu công cụ đúng phiên bản ([TECHNOLOGY_PROFILE.md](../../../TECHNOLOGY_PROFILE.md)), kiểm tra nhanh trên Windows PowerShell + Docker Desktop (Linux containers / WSL2).
  - Dựng mới từ bản sao sạch: tạo `.env` từ `.env.example`, sinh mật khẩu cục bộ (không chia sẻ), chọn `SUBMISSION_STORAGE_ROOT` ngoài cây mã nguồn và web root.
  - Hướng dẫn chạy nhanh 2 chế độ (Development và Full Docker), nạp dữ liệu mẫu CPM01 (`admin01–02`, `gv01–10`, `sv01–90`, trạng thái hiện chưa có UI01 đăng nhập thật, bắt buộc tắt `DEMO_SEED=false` sau khi nạp).
  - Bảng lệnh chạy kiểm thử riêng theo từng thành viên (Nhi · Academic, Vinh · Registration, Huy · Assessment) và vị trí mã nguồn theo `ARCHITECTURE_MAP.md`.
  - Lưu ý rõ về 3 liên kết `RULE_ver12.md` ngoài repo (khi chỉ có bản sao project, tra cứu trực tiếp tại `docs/business/` và `docs/rules/`).
- [ ] Tạo `docs/guides/DOCKER_GUIDE.md`:
  - Đối chiếu Development (`cpm-dev`) vs Full Docker (`cpm-demo` và `prod`) trên cùng `docker-compose.yml`.
  - Giải thích rõ cơ chế 2 tầng `APP_BUILD_MODE` (`prod`\|`demo`, mặc định `prod`) và `DEMO_SEED` (`false`\|`true`, mặc định `false`), cùng các biến tách biệt `APP_SPRING_PROFILE`, `DOCKER_SUBMISSION_STORAGE_ROOT`, `APP_PORT`.
  - Chuyển chế độ an toàn trên cùng máy (dừng môi trường cũ không `-v` trước khi dùng lại cổng `5432`/`8080`, giữ đúng cặp DB + kho tệp).
  - Quy trình chuẩn **sao lưu và phục hồi đồng bộ** PostgreSQL (`pg_dump -Fc` / `pg_restore`) + volume `submission_storage` (`tar`), dừng ghi trước khi chụp, đối chiếu `flyway_schema_history`, `seed.receipt` và SHA-256 tệp.
- [ ] Tạo `docs/guides/GIT_WORKFLOW.md`:
  - Quy ước nhánh theo 3 module (`academic`, `registration`, `assessment`), nội dung commit/PR, những tệp tuyệt đối không đưa vào Git (`.env`, `target/`, `node_modules/`, volume, dữ liệu cá nhân, bản sao lưu).
  - Quy trình **đề nghị cấp số migration Flyway** từ `V017+` (Huy điều phối số thứ tự, tuyệt đối không sửa migration đã áp dụng và chia sẻ).
  - Quy trình **phối hợp sửa hợp đồng** (`public-api.txt`, `ContractSurfaceTest`, `jdeps`, cách gỡ stub trong `DevStubConfiguration` và chạy lại `ConsumerExpectations` khi có provider thật).
  - Ghi chú tình trạng hiện tại chưa khởi tạo `.git` tại gốc dự án để sẵn sàng khi Huy khởi tạo kho bàn giao.
- [ ] Tạo `docs/guides/TROUBLESHOOTING.md`:
  - Tổng hợp các lỗi thực tế đã gặp và xác minh trong 01–09 cùng cách xử lý theo lỗi gốc: Docker Desktop/WSL2/context, múi giờ `Asia/Saigon` → `Asia/Ho_Chi_Minh`, PostgreSQL `28P01` trên volume cũ, xung đột cổng `5432`/`8080`, thiếu `target/generated-resources/static/css/app.css` sau `clean`, `FILE_STORAGE_FAILED` / `SUBMISSION_STORAGE_ROOT`, `Ambiguous seed mode` / `seed.pending`, cảnh báo `HTTP 401` metadata Maven và `@parcel/watcher`, mã `403` cho khách ở giai đoạn chưa tích hợp UI01.
- [ ] Nâng cấp [README.md](../../../README.md) thành tài liệu cổng vào đầy đủ của dự án (tổng quan Đề tài 33, phân công 5.0, khởi chạy nhanh 2 chế độ, xem Base UI 1.0, bảng lệnh test theo module, trạng thái M3 vs M4, liên kết đầy đủ tới 7 guide trong `docs/guides/` và `docker/postgres/README.md`).
- [ ] Rà soát và cập nhật [BACKEND_GUIDE.md](../../guides/BACKEND_GUIDE.md) (cập nhật tiêu đề từ `· M1` cho phù hợp M3, bổ sung ghi chú kiểm kho khởi động `verifyDockerStorage` ở `@Profile("docker")` từ Công việc 09 và liên kết chéo), [FRONTEND_GUIDE.md](../../guides/FRONTEND_GUIDE.md) và [UI_COMPONENTS.md](../../guides/UI_COMPONENTS.md) (bổ sung liên kết chéo gọn nhẹ, không phá nội dung đã xác minh ở 03–08). Kiểm tra tự động toàn bộ liên kết nội bộ trong `README.md` và `docs/guides/*.md` không có liên kết hỏng.

### 10.2 · Kiểm chứng sao lưu và phục hồi đồng bộ PostgreSQL + kho tệp (kỹ thuật AT16 & NFR06)
Thực hiện trên cặp môi trường Compose hoàn toàn cô lập, **không chạm `cpm-dev`**:
- [ ] Dựng môi trường nguồn `cpm-bak-src` (cổng `5437` / `18093`, `APP_BUILD_MODE=demo`, `DEMO_SEED=true`, `T=2026-12-29T10:00:00+07:00`, mật khẩu ngẫu nhiên sinh tại chỗ không ghi vào log). Chờ nạp xong đủ CPM01 (`16` migration, `102` accounts, `6` classes, `25` projects, `10` grade sheets, `26` tệp + `seed.receipt`).
- [ ] **Dừng ghi** (`docker compose stop app`, giữ `postgres` chạy ở chế độ không có tác vụ ghi).
- [ ] **Chụp đồng bộ cùng mốc**:
  - Chụp PostgreSQL bằng `pg_dump -U course_project -d course_project_management -Fc` ra tệp tạm `cpm-backup.dump`, ghi SHA-256 và phiên bản migration cao nhất (`v016`).
  - Đóng gói volume `cpm-bak-src_submission_storage` (`/var/lib/course-project/storage`) bằng `tar -czf` ra `cpm-storage.tar.gz`, ghi SHA-256 cùng bảng 26 khóa tệp, kích thước byte và SHA-256.
- [ ] **Phục hồi sang cặp mới cô lập** `cpm-bak-dst` (cổng `5438` / `18094`, volume mới `cpm-bak-dst_postgres_data` và `cpm-bak-dst_submission_storage`):
  - Khởi động riêng `postgres` rỗng của `cpm-bak-dst`, nạp `cpm-backup.dump` bằng `pg_restore --exit-on-error` (kiểm exit 0).
  - Giải nén `cpm-storage.tar.gz` vào `cpm-bak-dst_submission_storage` bảo toàn quyền sở hữu `app:app`.
  - Khởi động `app` của `cpm-bak-dst` với `DEMO_SEED=false` và chờ `healthy`.
- [ ] **Đối chiếu sau phục hồi**:
  - Flyway xác thực đủ `16` migration đúng checksum, Hibernate validate, `verifyDockerStorage` đạt, HTTP `/css/app.css` `200`.
  - Số dòng các bảng chính (gồm toàn bộ 33 bảng nghiệp vụ) khớp 100% giữa `cpm-bak-src` và `cpm-bak-dst`.
  - Đối chiếu riêng **lớp `L06` (`CLOSED`)** theo §5 kế hoạch v1.0: `19` lượt học, `5` hồ sơ `COMPLETED`, `1` hồ sơ `NOT_COMPLETED`, `sv19` chưa tham gia, bảng điểm `PUBLISHED` và phân công đã kết thúc khớp 100%.
  - Đối chiếu `26/26` tệp trong `submissions/` khớp `storage_key`, `size_bytes` và `checksum_sha256` với bảng `submissions` trong PostgreSQL và với `manifest.json`; `seed.receipt` khớp SHA-256; `temporary/` rỗng.
- [ ] Dọn sạch `cpm-bak-src`, `cpm-bak-dst` (`down -v`), image tạm và tệp dump/tar tạm.

### 10.3 · Kiểm chứng dựng lại từ bản sao sạch chỉ chứa dự án
- [ ] Tạo bản sao sạch cô lập chỉ chứa `course-project-management/` (không có `../RULE_ver12.md`, không có `target/`, `node_modules/`, `.env`).
- [ ] Làm theo đúng hướng dẫn trong `GETTING_STARTED.md`: `docker compose config --quiet`, `npm ci`, `npm run build:css`, và chạy `DatabaseStartupTest`, `ContractSurfaceTest` cùng 3 kịch bản đại diện (`AcademicConsumerTest`, `RegistrationConsumerTest`, `AssessmentConsumerTest`).
- [ ] Ghi nhận kết quả (và xác nhận không bị chặn vì thiếu `../RULE_ver12.md`), sau đó xóa thư mục bản sao sạch tạm.

### 10.4 · Bảo toàn bằng chứng và chạy 1 lượt kiểm thử toàn bộ mốc M3
- [ ] Kiểm tra đủ 9 biên bản `01`–`09` và biên bản `M2` đã lưu an toàn trong `docs/testing/` trước khi `clean`.
- [ ] Chạy **đúng chuỗi 4 lệnh M3 đã được Huy duyệt** trong [kế hoạch v1.0](2026-12-28-nen-tang-dung-chung-v1.0.md) theo đúng thứ tự tại gốc dự án:
  ```powershell
  .\mvnw.cmd clean
  npm ci
  npm run build:css
  .\mvnw.cmd verify -B -ntp -l target/m3-verify.log
  ```
- [ ] Đối chiếu kết quả `verify`:
  - Tổng đúng **26 lớp kiểm thử, 159 ca**, `0` thất bại, `0` lỗi, `0` bỏ qua, `BUILD SUCCESS`.
  - Kiểm tra nội dung JAR mặc định `target/course-project-management-0.0.1-SNAPSHOT.jar` sinh ra từ `verify`: CSS SHA-256 `DB4505731ACA91AEF206BE5B3BD108A07D1EDA1161697CD25FB153541970A8B3`, 16 migration, `login.html`, 2 layout, 36 fragment, 8 JS, 4 WOFF2, logo; `0` seed, `0` stub, `0` fixture, `0` template học kỳ mẫu, `0` `preview`, `0` `.env`.
- [ ] Chạy lại kiểm tra trình duyệt Chrome trên bản dựng sạch sau `verify` (`$env:UI_CHECK_08 = '1'; npm run test:ui`), xác nhận **210/210 tổ hợp đạt**, `0` lỗi console.
- [ ] Kiểm tra an toàn sau cùng: `cpm-dev-postgres-1` (`cpm-dev_postgres_data`) ở trạng thái `healthy` với `16` migration, `users=0`; Smart Builder nguyên vẹn; không còn container/volume/tiến trình thử sót lại.

### 10.5 · Lập biên bản Công việc 10 và Tổng hợp mốc M3 trên máy Huy
- [ ] Tạo `docs/testing/2026-12-29-nen-tang-v1.0-10.md` tổng hợp Công việc 10 và **chốt mốc M3 trên máy Huy**:
  - Bảng tổng hợp đủ 10 biên bản `01`–`10` + biên bản `M2` và mẫu bảng §6 kế hoạch v1.0.
  - Danh mục 8 tài liệu hướng dẫn bàn giao đã kiểm liên kết.
  - Bằng chứng sao lưu & phục hồi đồng bộ (`cpm-bak-src` → `cpm-bak-dst`), gồm đối chiếu lớp `L06` và `26/26` tệp SHA-256.
  - Bằng chứng dựng từ bản sao sạch chỉ có `course-project-management/`.
  - Bằng chứng lượt `clean → npm ci → build:css → verify` (26 lớp / 159 ca), kiểm kê JAR mặc định và Chrome `210/210`.
  - Cập nhật trạng thái **5 điểm rủi ro §6 kế hoạch v1.0** sau M3 (4 điểm đầu đã kiểm chứng đầy đủ phần nền 04–10; điểm 5 và các phần nghiệp vụ thật AT01/AT16/AT08/AT15/AT17/11 luồng giao dịch chuyển sang M4).
  - Checklist bàn giao cho **Vinh** và **Nhi** để thu bằng chứng M1/M2/M3 trên máy riêng và chốt M3 toàn nhóm theo phương án **2B**.

---

## 3. Điều kiện kết thúc Công việc 10 (Chốt M3 trên máy Huy)

1. Đủ 8 tài liệu hướng dẫn (`README.md` + 7 tệp trong `docs/guides/`), không có liên kết nội bộ hỏng.
2. Sao lưu và phục hồi đồng bộ PostgreSQL + kho tệp đạt 100% (khớp toàn bộ bảng, lớp `L06`, `seed.receipt` và `26/26` SHA-256 tệp).
3. Dựng lại thành công từ bản sao sạch chỉ có `course-project-management/` theo đúng `GETTING_STARTED.md`.
4. Lượt `.\mvnw.cmd clean` → `npm ci` → `npm run build:css` → `.\mvnw.cmd verify` đạt **26 lớp / 159 ca** (`0` thất bại, `0` lỗi, `0` bỏ qua), JAR mặc định sạch, Chrome đạt **210/210**.
5. Môi trường `cpm-dev` và Smart Builder nguyên vẹn 100%; biên bản `docs/testing/2026-12-29-nen-tang-v1.0-10.md` hoàn tất.
