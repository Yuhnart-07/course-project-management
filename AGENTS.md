# Đề tài 33 · Quy tắc bắt buộc cho AI Agent trong repository

Áp dụng cho toàn bộ `course-project-management/`. **Kiến trúc 1.1**, **Phân công 5.0** và bộ tài liệu trích từ **RULE_ver12** trong repository này là căn cứ chính thức. Mọi AI agent làm việc trên máy của **Trần Huy**, **Nguyễn Đức Vinh** hoặc **Trần Thảo Nhi** phải tuân thủ đầy đủ 6 mục dưới đây trước khi thiết kế, viết mã hoặc chỉnh sửa dự án.

## 1. Bắt buộc đọc trước khi thiết kế hoặc viết mã module

Trước tiên xác định đúng module đang phụ trách theo bảng dưới (tuyệt đối không nhầm phạm vi giữa 3 người):

| Module | Phụ trách | Package | UC | Bảng | Đặc tả UC | Ca AT | Nhật ký tiến độ |
| --- | --- | --- | ---: | ---: | --- | --- | --- |
| **M1 · Assessment** | Trần Huy (`N23DCCN095`) | `assessment` | 21 | 10 | [assessment.md](docs/business/modules/assessment.md) | [43 ca](docs/testing/assessment.md) | [MODULE1.md](docs/modules/assessment/MODULE1.md) |
| **M2 · Registration** | Nguyễn Đức Vinh (`N23DCCN136`) | `registration` | 20 | 13 | [registration.md](docs/business/modules/registration.md) | [47 ca](docs/testing/registration.md) | [MODULE2.md](docs/modules/registration/MODULE2.md) |
| **M3 · Academic** | Trần Thảo Nhi (`N23DCCN180`) | `academic` | 29 | 10 | [academic.md](docs/business/modules/academic.md) | [40 ca](docs/testing/academic.md) | [MODULE3.md](docs/modules/academic/MODULE3.md) |

Danh mục **bắt buộc đọc đầy đủ** để hiểu rõ mình đang làm gì, không được làm gì và phải tuân theo quy tắc nào:

1. **Phân công, kiến trúc & công nghệ**:
   - [REQUIREMENTS.md](REQUIREMENTS.md) (phân công 5.0, quyền sở hữu bảng/UC/UI/AT).
   - [TECHNOLOGY_PROFILE.md](TECHNOLOGY_PROFILE.md) (phiên bản Java, Spring Boot, Tailwind, PostgreSQL, Docker).
   - [PROJECT_ARCHITECTURE.md](docs/architecture/PROJECT_ARCHITECTURE.md) (kiến trúc 1.1 Modular Monolith).
   - [MODULE_BOUNDARIES.md](docs/architecture/MODULE_BOUNDARIES.md) (ranh giới sở hữu và phối hợp).
   - [ARCHITECTURE_MAP.md](docs/architecture/ARCHITECTURE_MAP.md) (quy tắc tổ chức thư mục bắt buộc).
2. **Toàn bộ nghiệp vụ (`docs/business/`)** — ưu tiên điều kiện chi tiết mục 3:
   - [00-OVERVIEW.md](docs/business/00-OVERVIEW.md), [01-ACTORS_AND_PERMISSIONS.md](docs/business/01-ACTORS_AND_PERMISSIONS.md), [02-BUSINESS_RULES.md](docs/business/02-BUSINESS_RULES.md), [03-FUNCTIONAL_REQUIREMENTS.md](docs/business/03-FUNCTIONAL_REQUIREMENTS.md), [04-NON_FUNCTIONAL_REQUIREMENTS.md](docs/business/04-NON_FUNCTIONAL_REQUIREMENTS.md).
   - [05-STATE_MACHINES.md](docs/business/05-STATE_MACHINES.md), [06-BUSINESS_FLOWS.md](docs/business/06-BUSINESS_FLOWS.md), [07-BUSINESS_EXCEPTIONS.md](docs/business/07-BUSINESS_EXCEPTIONS.md), [08-TRACEABILITY_MATRIX.md](docs/business/08-TRACEABILITY_MATRIX.md).
   - Tệp đặc tả UC của module mình trong bảng trên (và đọc thêm module liên quan nếu có giao tiếp).
3. **Quy tắc kỹ thuật (`docs/rules/`)**:
   - [00-CORE_PRINCIPLES.md](docs/rules/00-CORE_PRINCIPLES.md) và toàn bộ tệp trong `docs/rules/domains/` cùng `docs/rules/profiles/` liên quan tới tác vụ.
4. **CSDL & hợp đồng liên module**:
   - [DATABASE.md](docs/database/DATABASE.md), [DATA_DICTIONARY.md](docs/database/DATA_DICTIONARY.md), [MIGRATION_GUIDE.md](docs/database/MIGRATION_GUIDE.md), [SEED_DATA.md](docs/database/SEED_DATA.md), [schema.dbml](docs/database/schema.dbml).
   - [ASSESSMENT_CONTRACTS.md](docs/contracts/ASSESSMENT_CONTRACTS.md), [REGISTRATION_CONTRACTS.md](docs/contracts/REGISTRATION_CONTRACTS.md), [ACADEMIC_CONTRACTS.md](docs/contracts/ACADEMIC_CONTRACTS.md), [CROSS_MODULE_TRANSACTIONS.md](docs/contracts/CROSS_MODULE_TRANSACTIONS.md).
5. **Hướng dẫn thực thi & Base UI**:
   - [MASTER.md](design-system/MASTER.md) (màu sắc, bố cục, responsive, trạng thái).
   - [GETTING_STARTED.md](docs/guides/GETTING_STARTED.md), [BACKEND_GUIDE.md](docs/guides/BACKEND_GUIDE.md), [FRONTEND_GUIDE.md](docs/guides/FRONTEND_GUIDE.md), [UI_COMPONENTS.md](docs/guides/UI_COMPONENTS.md), [DOCKER_GUIDE.md](docs/guides/DOCKER_GUIDE.md), [GIT_WORKFLOW.md](docs/guides/GIT_WORKFLOW.md), [TROUBLESHOOTING.md](docs/guides/TROUBLESHOOTING.md).
6. **Nghiệm thu & tiến độ hiện tại của cả nhóm**:
   - [TESTING_GUIDE.md](docs/testing/TESTING_GUIDE.md), [ACCEPTANCE_MATRIX.md](docs/testing/ACCEPTANCE_MATRIX.md) và tệp ca nghiệm thu của module mình.
   - Đọc **cả 3 tệp tiến độ** [MODULE1.md](docs/modules/assessment/MODULE1.md), [MODULE2.md](docs/modules/registration/MODULE2.md), [MODULE3.md](docs/modules/academic/MODULE3.md) khi bắt đầu phiên mới hoặc khi có phối hợp để biết các thành viên khác đã làm tới đâu (nhất là provider thật vs stub và migration mới).

## 2. Quy tắc ranh giới module (Cấm làm lấn sang module khác)

- **Chỉ được phép tạo/sửa** mã Java, template Thymeleaf, JS, CSS, test và tệp tiến độ thuộc đúng module được giao trong [REQUIREMENTS.md](REQUIREMENTS.md) và [MODULE_BOUNDARIES.md](docs/architecture/MODULE_BOUNDARIES.md).
- **Nghiêm cấm**:
  - Sửa hoặc ghi trực tiếp vào Entity, Repository, Service, Controller, bảng dữ liệu, màn hình UI hoặc tệp `MODULE<số>.md` thuộc quyền sở hữu của module khác.
  - Tự ý sửa vùng dùng chung (`config/`, `shared/`, `src/main/resources/templates/layouts/`, `src/main/resources/templates/fragments/`, `pom.xml`, `docker-compose.yml`, `src/test/resources/contracts/public-api.txt`) hoặc sửa các migration đã áp dụng (`V001`–`V016`).
  - Import lớp nội bộ (`presentation/`, `application/`, `domain/`, `infrastructure/`) của module khác (sẽ vi phạm kiểm tra `jdeps` trong `ContractSurfaceTest`).
- **Trường hợp duy nhất được phép phối hợp liên module**:
  - Giao tiếp qua Java interface và DTO công khai trong `<module>/contracts/` theo đúng hợp đồng tại `docs/contracts/` và thứ tự khóa/giao dịch tại [CROSS_MODULE_TRANSACTIONS.md](docs/contracts/CROSS_MODULE_TRANSACTIONS.md).
  - Chủ dữ liệu chịu trách nhiệm ghi dữ liệu của mình (ví dụ: Vinh sở hữu ghi trạng thái `projects`; Nhi cung cấp `AuditLogWriter` ghi `audit_logs`; Huy điều phối số thứ tự migration).
  - Khi cần cấp số migration mới (`V017+`), chỉnh sửa chữ ký hợp đồng, gỡ stub trong `DevStubConfiguration` hoặc thay đổi vùng dùng chung: **phải dừng phần liên quan**, nêu rõ lý do và thống nhất với Trần Huy theo [GIT_WORKFLOW.md](docs/guides/GIT_WORKFLOW.md). Khi thay stub bằng provider thật, **tuyệt đối không gắn `@Primary`** để che xung đột bean với stub; phải gỡ stub tương ứng và chạy lại `ProviderSelectionTest` cùng `ConsumerExpectations`.

## 3. Bắt buộc tuân thủ quy tắc tổ chức thư mục (`ARCHITECTURE_MAP.md`)

Mọi tệp tạo mới hoặc di chuyển **bắt buộc** đặt đúng vị trí quy định trong [ARCHITECTURE_MAP.md](docs/architecture/ARCHITECTURE_MAP.md). Không đặt lớp Java, template hoặc tài nguyên tùy tiện ngoài cây đích:

- **Mã Java chính**: `src/main/java/vn/edu/ptit/courseproject/<module>/<feature>/{presentation,application,domain,infrastructure}/` (chỉ tạo tầng có trách nhiệm thực tế).
- **Hợp đồng công khai**: `src/main/java/vn/edu/ptit/courseproject/<module>/contracts/{query,command,dto}/`.
- **Template Thymeleaf**: `src/main/resources/templates/<module>/<feature>/` (dùng lại 2 layout và 36 fragment trong [UI_COMPONENTS.md](docs/guides/UI_COMPONENTS.md); giữ đúng token màu/bố cục của [MASTER.md](design-system/MASTER.md); fragment riêng của chức năng đặt ở `fragments/` cạnh trang).
- **JS/CSS riêng**: `src/main/resources/static/js/<module>/` và `src/main/frontend/css/modules/<module>.css`.
- **Migration Flyway**: `src/main/resources/db/migration/V017__<mo_ta>.sql` trở đi sau khi được cấp số (không sửa `V001`–`V016`).
- **Kiểm thử**: phản chiếu đúng package dưới `src/test/java/vn/edu/ptit/courseproject/<module>/`. Tuyệt đối không đưa stub, seed, fixture hay mã thử vào `src/main/`.

## 4. Quy tắc đọc theo loại thay đổi & kiểm chứng

- **Giao diện và biểu mẫu**: đọc [03-FUNCTIONAL_REQUIREMENTS.md](docs/business/03-FUNCTIONAL_REQUIREMENTS.md), [FRONTEND_GUIDE.md](docs/guides/FRONTEND_GUIDE.md), [UI_COMPONENTS.md](docs/guides/UI_COMPONENTS.md), [MASTER.md](design-system/MASTER.md), [frontend-architecture.md](docs/rules/domains/frontend-architecture.md) và [frontend-thymeleaf-tailwind.md](docs/rules/profiles/frontend-thymeleaf-tailwind.md). Kiểm tra quyền ở máy chủ **trước** khi trả lỗi nhập liệu/chuyển kiểu; luôn có CSRF và escape dữ liệu người dùng.
- **Dữ liệu, giao dịch và kho tệp**: đọc [DATABASE.md](docs/database/DATABASE.md), [CROSS_MODULE_TRANSACTIONS.md](docs/contracts/CROSS_MODULE_TRANSACTIONS.md), [security-and-auth.md](docs/rules/domains/security-and-auth.md), [transaction-and-concurrency.md](docs/rules/domains/transaction-and-concurrency.md), [database-postgresql.md](docs/rules/profiles/database-postgresql.md). Với bài nộp, đọc thêm [file-storage.md](docs/rules/domains/file-storage.md).
- **Build, Docker và kiểm thử**: đọc [TECHNOLOGY_PROFILE.md](TECHNOLOGY_PROFILE.md), [DOCKER_GUIDE.md](docs/guides/DOCKER_GUIDE.md), [docker/postgres/README.md](docker/postgres/README.md), [testing-and-quality.md](docs/rules/domains/testing-and-quality.md) và [TESTING_GUIDE.md](docs/testing/TESTING_GUIDE.md). Sau mỗi thay đổi, mặc định chỉ chạy nhóm kiểm thử nhỏ nhất đủ phủ phạm vi thay đổi (chạy thêm `ContractSurfaceTest` và `ProviderSelectionTest` khi chạm hợp đồng/stub); đối chiếu ngược kết quả với ca AT tương ứng.
  - Khi viết test tích hợp PostgreSQL 18.7 trên Windows, bắt buộc khởi động qua `PostgresTestContainer.create()` và `CourseProjectApplication.application()` (hoặc đặt múi giờ `Asia/Ho_Chi_Minh`) để tránh lỗi `Asia/Saigon`.
  - Sau `.\mvnw.cmd clean` bắt buộc chạy `npm run build:css` trước khi `package`/`verify`.
  - Trước khi chạy Docker Compose hoặc Testcontainers, kiểm tra Docker Desktop đang bật chế độ Linux containers / WSL 2 (không vội kết luận máy chưa cài Docker nếu terminal đang chạy trong môi trường hạn chế quyền).

## 5. Kỷ luật giữ chuẩn tài liệu & Git

- Không tự suy diễn nghiệp vụ ngoài bộ `docs/business/`. Nếu thiếu căn cứ hoặc phát hiện mâu thuẫn, dừng phần chịu ảnh hưởng và hỏi người dùng trước khi sửa.
- Giữ nguyên mã (`BR`, `FR`, `NFR`, `UC`, `BM`, `UI`, `AT`) và trạng thái checkbox do người dùng quản lý. Khi cập nhật nguồn, rà lại hai chiều giữa đặc tả, quyền, ngoại lệ, hợp đồng và ca nghiệm thu.
- Khi làm việc trên bản sao độc lập (không có tệp `../RULE_ver12.md` ở thư mục cha), dùng bộ trích đầy đủ trong `docs/business/` và `docs/rules/` làm căn cứ chính thức.
- Không tự ý `git commit`, `push`, `merge`, tạo worktree hoặc thực hiện thao tác phá hủy dữ liệu (như `docker compose down -v` trên volume đang dùng) khi chưa được người dùng yêu cầu.

## 6. Nhật ký tiến độ bắt buộc theo từng module (`MODULE1.md`, `MODULE2.md`, `MODULE3.md`)

Mỗi module có duy nhất **một** tệp nhật ký tiến độ đặt trong thư mục tài liệu của module đó để cả 3 thành viên theo dõi được tiến độ và phối hợp chính xác:

| Module | Phụ trách | Đường dẫn tệp tiến độ |
| --- | --- | --- |
| Module 1 · `assessment` | Trần Huy | `docs/modules/assessment/MODULE1.md` |
| Module 2 · `registration` | Nguyễn Đức Vinh | `docs/modules/registration/MODULE2.md` |
| Module 3 · `academic` | Trần Thảo Nhi | `docs/modules/academic/MODULE3.md` |

- **Quy tắc tạo và cập nhật (bắt buộc)**:
  - Nếu tệp `MODULE<số>.md` của module mình **đã tồn tại thì tuyệt đối không tạo lại hay ghi đè làm mất lịch sử cũ — chỉ cập nhật/ghi nối thêm mục mới**.
  - Chỉ tạo mới khi tệp chưa tồn tại. Tuyệt đối **không** ghi vào tệp `MODULE<số>.md` của module khác.
- **Thời điểm ghi**: Sau **mỗi lần** AI thực hiện thay đổi hoặc thao tác với mã nguồn, template, JS/CSS, cấu hình, migration hoặc kiểm thử thuộc module mình.
- **Nội dung bắt buộc trong mỗi mục ghi**:
  1. Ngày/giờ (giờ Việt Nam, `Asia/Ho_Chi_Minh`) & người/nhánh thực hiện.
  2. Công việc và các mã `UC`, `FR`, `BR`, `AT` liên quan.
  3. Danh sách tệp tạo/sửa/xóa kèm tóm tắt thay đổi.
  4. **Ảnh hưởng liên module**: nêu rõ có chạm `contracts/`, đề nghị migration `V017+`, vùng dùng chung hoặc gỡ stub trong `DevStubConfiguration` không (nếu không thì ghi rõ `Không`).
  5. **Kết quả kiểm thử thực tế**: lệnh đã chạy, số ca đạt/lỗi/bỏ qua (ghi rõ nếu chưa chạy hoặc còn giới hạn).
  6. Việc tiếp theo / điểm cần thành viên khác phối hợp.
- **Bảo mật**: Không ghi mật khẩu, token, nội dung `.env` hay dữ liệu nhạy cảm vào tệp tiến độ.
