# Bước 6 · Công việc 09 · Đóng gói và chạy hai chế độ (Full Docker)

**Bản 2 · 29/12/2026 · Huy đã duyệt**

**Mục tiêu** — Hoàn thiện `docker/app/Dockerfile` và service `app` trong `docker-compose.yml` để chạy được cả **Development** (`cpm-dev`) và **Full Docker** (`cpm-demo` / bản `prod`) từ cùng một cấu hình Compose, bảo đảm bản `prod` sạch hoàn toàn (không seed, không stub, không fixture, không trang mẫu, không bí mật), bản `demo` chỉ nạp CPM01 khi bật rõ ràng, kho tệp khớp với PostgreSQL và các tình huống lỗi môi trường đều có bằng chứng chẩn đoán.

**Căn cứ** — [Kế hoạch nền tảng v1.0 (§2–§4, §6)](2026-12-28-nen-tang-dung-chung-v1.0.md), [Điều phối 04–10 (§8)](2026-12-29-buoc-6-thuc-hien-04-10.md), [Biên bản M2](../../testing/2026-12-29-nen-tang-v1.0-m2.md), [Công nghệ 1.1](../../../TECHNOLOGY_PROFILE.md), [Kiến trúc 1.1 (§5)](../../architecture/PROJECT_ARCHITECTURE.md), [Docker rules](../../rules/profiles/devops-docker.md), [DevOps rules](../../rules/domains/devops-deployment.md) và [Kho tệp](../../rules/domains/file-storage.md).

**Phạm vi và giới hạn**
- Giữ nguyên `V001`–`V016`, [chữ ký hợp đồng](../../../src/test/resources/contracts/public-api.txt), kế hoạch v1.0 đã duyệt và checkbox.
- **Bảo toàn tuyệt đối** volume `cpm-dev_postgres_data`, tệp `.env` cá nhân trên máy Huy và toàn bộ container/volume của dự án Smart Builder (cổng 5433).
- Mọi thử nghiệm Full Docker (`cpm-demo`) và thử lỗi dùng project Compose riêng, cổng/volume tách biệt, dọn sạch container/volume thử lỗi sau khi ghi nhận bằng chứng.
- **Không chạy `.\mvnw.cmd verify` toàn bộ** (giữ lượt toàn bộ duy nhất cho mốc **M3** ở Công việc 10).
- Vì module Academic (UI01 đăng nhập thật) chưa triển khai, kiểm tra web trong Full Docker xác minh các tài nguyên công khai (`/css/app.css`, logo, font, icon trả `200`), chặn khách (`403` an toàn trên `/` và `/login`), và vắng đường dẫn mẫu — không kết luận đạt đăng nhập thật (thuộc M4).

---

## 1. Phân tích kỹ thuật hiện trạng và các rủi ro cần xử lý trước

| Khía cạnh đã kiểm tra trong mã nguồn | Phát hiện và quyết định thiết kế cho Công việc 09 |
| --- | --- |
| [pom.xml](../../../pom.xml) | Có 3 chế độ build: mặc định → `target/*.jar` (sạch, dùng cho `prod`); `-Pdemo` → `target/demo/*.jar` (có `DemoSeedLoader`, 13 SQL, 26 PDF/ZIP, `manifest.json`, `seed-docker.mode`, không stub/ví dụ); `-Pdev` → `target/dev/*.jar` (chỉ dùng cục bộ). Enforcer `require-ui` bắt buộc có `target/generated-resources/static/css/app.css` trước `package`. |
| [app.css](../../../src/main/frontend/css/app.css) | Có 3 dòng `@source` gồm `templates`, `../../../dev/resources/templates` và `static/js`. Giai đoạn Node trong Dockerfile chỉ copy các thư mục này để biên dịch CSS ra `app.css` (trùng SHA-256 với CLI cục bộ), **tuyệt đối không** copy sang giai đoạn runtime. |
| [DemoSeedLoader.java](../../../src/dev/java/vn/edu/ptit/courseproject/support/seed/DemoSeedLoader.java) & [SeedSettings.java](../../../src/dev/java/vn/edu/ptit/courseproject/support/seed/SeedSettings.java) | Chỉ chạy khi `DEMO_SEED=true`, đúng 1 Spring profile (`docker`), có `/seed-docker.mode`, đủ `SUBMISSION_STORAGE_ROOT` (đường dẫn tuyệt đối ngoài `WORKDIR`), `SEED_REFERENCE_TIME` và `SEED_ACCOUNT_PASSWORD` (10–72 byte UTF-8). Mặc định `DEMO_SEED=false`. **Chốt tách 2 biến**: `APP_BUILD_MODE` (`prod`\|`demo`, mặc định `prod`) chọn gói đóng gói Maven (`mặc định` vs `-Pdemo`), còn `DEMO_SEED` (`false`\|`true`, mặc định `false`) bật/tắt nạp lúc chạy — khớp đúng kiến trúc 2 tầng của Việc 05 (`pom.xml` + `BACKEND_GUIDE.md`: tắt `DEMO_SEED=false` sau khi nạp mà không làm `--build` đổi sang image `prod`). |
| [StorageConfig.java](../../../src/main/java/vn/edu/ptit/courseproject/assessment/submission/infrastructure/storage/StorageConfig.java) & [LocalSubmissionStorage.java](../../../src/main/java/vn/edu/ptit/courseproject/assessment/submission/infrastructure/storage/LocalSubmissionStorage.java) | `LocalSubmissionStorage` hiện đặt `@Lazy` nên nếu `DEMO_SEED=false`, container chạy với `SUBMISSION_STORAGE_ROOT` sai sẽ không báo lỗi ngay lúc khởi động. Cần bổ sung kiểm tra khởi động riêng cho `@Profile("docker")` (trong chính `StorageConfig`, không tạo phụ thuộc chéo, giữ nguyên hành vi mọi test hiện có) để kiểm `temporary/`, `submissions/` và hard-link ngay khi boot. |
| Xung đột biến `.env` giữa Development và Full Docker | `.env` cục bộ của Huy đặt `SPRING_PROFILES_ACTIVE=dev` và `SUBMISSION_STORAGE_ROOT` theo đường dẫn Windows. Service `app` trong `docker-compose.yml` **không được kế thừa trực tiếp hai biến này**: phải dùng biến riêng `${APP_SPRING_PROFILE:-docker}` và `${DOCKER_SUBMISSION_STORAGE_ROOT:-/var/lib/course-project/storage}` gắn đúng vào volume `submission_storage`. |
| Quyền user non-root & healthcheck của `app` | Runtime chạy bằng user non-root (`app`), tạo sẵn `/var/lib/course-project/storage/{temporary,submissions}` thuộc quyền `app` trước khi gắn volume để Docker khởi tạo volume đúng ownership. Không có Actuator; `SecurityConfig` cho phép `GET /css/app.css` trả `200`, dùng làm đầu dò healthcheck (`curl -fsS` nếu image JRE có sẵn, hoặc lệnh Java/shell tối giản không cài thêm gói) xác nhận Tomcat + Spring + Flyway + Hibernate + kiểm tra kho tệp đều đã sẵn sàng. |
| `mvnw` & `.dockerignore` | `mvnw` đã chuẩn LF (`mvnw_has_CR=False`). `.dockerignore` đã loại `.git`, `docs`, `design-system`, `.env*`, `node_modules`, `target`, volume và khóa bí mật. |

---

## 2. Các đầu việc triển khai (5 bước)

### 09.1 · Kiểm tra khởi động kho tệp cho profile `docker` và kiểm thử hồi quy nhanh
- [ ] Bổ sung trong [StorageConfig.java](../../../src/main/java/vn/edu/ptit/courseproject/assessment/submission/infrastructure/storage/StorageConfig.java) một `ApplicationRunner` chỉ kích hoạt ở `@Profile("docker")` gọi `LocalSubmissionStorage` lúc khởi động để xác minh `SUBMISSION_STORAGE_ROOT` là đường dẫn tuyệt đối ngoài thư mục làm việc, tạo/đối chiếu `temporary/` và `submissions/` cùng hỗ trợ hard-link trước khi mở lưu lượng.
- [ ] Bổ sung mặc định `submission.storage-root: ${SUBMISSION_STORAGE_ROOT:/var/lib/course-project/storage}`? **Không đặt mặc định ẩn che thiếu cấu hình** — giữ `${SUBMISSION_STORAGE_ROOT:}` trong `application.yml` để nếu truyền trống hoặc sai vẫn bị từ chối rõ ràng, còn `docker-compose.yml` cấp tường minh `${DOCKER_SUBMISSION_STORAGE_ROOT:-/var/lib/course-project/storage}`.
- [ ] Viết/bổ sung ca test gọn trong `StorageTest` (hoặc test riêng) xác nhận: profile `docker` lỗi ngay khi `SUBMISSION_STORAGE_ROOT` trống/sai; các test hiện có (`StorageTest`, `WebSecurityTest`, `ContractSurfaceTest`, `SeedModeTest`, `ProviderSelectionTest`) vẫn đạt 100% và qua `jdeps`.

### 09.2 · Xây dựng `docker/app/Dockerfile` (Node → Maven → Java runtime)
Tạo `docker/app/Dockerfile` đa giai đoạn chuẩn hóa cho cả `prod` (mặc định) và `demo`:
- [ ] **Giai đoạn 1 (`css` — `node:24.21.0-bookworm-slim`)**: `WORKDIR /workspace`, copy `package.json` và `package-lock.json`, chạy `npm ci`, copy `src/main/frontend`, `src/main/resources/templates`, `src/main/resources/static/js`, `src/dev/resources/templates`, chạy `npm run build:css` tạo `target/generated-resources/static/css/app.css`.
- [ ] **Giai đoạn 2 (`build` — Temurin 17 JDK)**: kiểm tra tag Temurin 17 cụ thể tương ứng [TECHNOLOGY_PROFILE.md](../../../TECHNOLOGY_PROFILE.md) trên Docker Hub (ưu tiên ghim tag cụ thể `17.0.x-jdk-jammy` nếu có, nếu không dùng `eclipse-temurin:17-jdk-jammy` và ghi rõ `java -version` + digest vào biên bản). Dùng `ARG BUILD_MODE=prod`, kiểm tra cứng chỉ chấp nhận `prod` hoặc `demo` (từ chối `dev` hoặc giá trị lạ để không bao giờ đóng gói stub vào image). Copy `.mvn`, `mvnw`, `pom.xml`, `src/main` (và chỉ copy `src/dev/java/vn/edu/ptit/courseproject/support/seed`, `src/dev/resources/db/seed`, `src/dev/mode/demo` khi cần hoặc để Maven `-Pdemo` chọn lọc; với `prod` không đưa nguồn `src/dev` vào JAR). Copy `target/generated-resources/static/css/app.css` từ giai đoạn 1 sau bước chuẩn bị (không chạy `clean` sau khi copy CSS). Chạy `./mvnw -B -ntp -DskipTests package` (với `prod`) hoặc `./mvnw -B -ntp -Pdemo -DskipTests package` (với `demo`), xuất ra `/build/app.jar`.
- [ ] **Giai đoạn 3 (`runtime` — Temurin 17 JRE cùng nhánh phiên bản với giai đoạn 2)**: tạo user/group non-root `app`, `WORKDIR /app`, tạo sẵn `/var/lib/course-project/storage/temporary` và `/var/lib/course-project/storage/submissions` với quyền `app:app`, copy duy nhất `/build/app.jar`, đặt `TZ=Asia/Ho_Chi_Minh`, `EXPOSE 8080`, `USER app`. Xác minh công cụ sẵn có trong JRE image (dùng `curl -fsS http://127.0.0.1:8080/css/app.css > /dev/null || exit 1` nếu có sẵn `curl`, nếu không dùng đầu dò Java/shell tối giản không cài thêm gói) cho `HEALTHCHECK`, sau đó đối chiếu `docker inspect` báo `healthy`. `ENTRYPOINT ["java", "-jar", "/app/app.jar"]`.
- [ ] Kiểm tra build cả 2 image (`prod` và `demo`):
  - So khớp nội dung JAR bên trong image với bản cục bộ (`dev`/mặc định/`demo`) bằng `jar tf` và kiểm tra filesystem trong image (`find /app /var/lib/course-project`).
  - Xác nhận bản `prod` có **0** tệp seed, **0** stub, **0** fixture, **0** template học kỳ mẫu, **0** `preview`, **0** `.env`/bí mật; `app.css` trùng SHA-256 với CLI cục bộ.
  - Xác nhận bản `demo` chỉ có thêm bộ seed (`DemoSeedLoader`, 13 SQL, 26 PDF/ZIP, `manifest.json`, `seed-docker.mode`), **0** stub, **0** template mẫu.

### 09.3 · Hoàn thiện `docker-compose.yml` và `.env.example`
- [ ] Cập nhật [docker-compose.yml](../../../docker-compose.yml):
  - Giữ nguyên tương thích service `postgres` (`postgres:18.7`, `127.0.0.1:${POSTGRES_PORT:-5432}:5432`, volume `postgres_data:/var/lib/postgresql`, healthcheck `pg_isready`).
  - Bổ sung service `app`:
    - `build: { context: ., dockerfile: docker/app/Dockerfile, args: { BUILD_MODE: ${APP_BUILD_MODE:-prod} } }`
    - `depends_on: { postgres: { condition: service_healthy } }`
    - `ports: ["127.0.0.1:${APP_PORT:-8080}:8080"]`
    - `environment`: `SPRING_PROFILES_ACTIVE: ${APP_SPRING_PROFILE:-docker}`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `SUBMISSION_STORAGE_ROOT: ${DOCKER_SUBMISSION_STORAGE_ROOT:-/var/lib/course-project/storage}`, `DEMO_SEED: ${DEMO_SEED:-false}`, `SEED_REFERENCE_TIME: ${SEED_REFERENCE_TIME:-}`, `SEED_ACCOUNT_PASSWORD: ${SEED_ACCOUNT_PASSWORD:-}`, `TZ: Asia/Ho_Chi_Minh`.
    - `volumes: ["submission_storage:/var/lib/course-project/storage"]`.
  - Khai báo `volumes: postgres_data:` và `submission_storage:`.
- [ ] Cập nhật [.env.example](../../../.env.example) bổ sung chú thích rõ các biến tùy chọn cho Full Docker (`APP_PORT`, `APP_BUILD_MODE`, `DOCKER_SUBMISSION_STORAGE_ROOT`), giữ nguyên tên các biến Development hiện có. Không sửa `.env` cá nhân.
- [ ] Xác nhận `docker compose config --quiet` hợp lệ và `cpm-dev-postgres-1` không bị tạo lại hay mất dữ liệu.

### 09.4 · Kiểm chứng hai chế độ từ bản sao sạch và thay đổi Tailwind
Tạo một **bản sao sạch** của dự án trong thư mục tạm cô lập (loại `target/`, `node_modules/`, `.env`, không chứa dữ liệu cá nhân) để thử độc lập hai quy trình §4 kế hoạch v1.0:
- [ ] **Quy trình Full Docker (`cpm-demo`)**:
  1. Dừng tạm `cpm-dev-postgres-1` bằng `docker compose stop postgres` (tuyệt đối **không** dùng `-v`, giữ nguyên volume `cpm-dev_postgres_data`) để giải phóng đúng cặp cổng mặc định `5432` và `8080` theo §3 (09) v1.0.
  2. Dựng lần đầu `cpm-demo` với `APP_BUILD_MODE=demo`, `DEMO_SEED=true`, `SEED_REFERENCE_TIME=2026-12-29T10:00:00+07:00`, mật khẩu ngẫu nhiên sinh tại chỗ (không ghi vào log/biên bản), kiểm chứng đúng cổng mặc định `http://127.0.0.1:8080`.
  3. Kiểm tra thứ tự log: PostgreSQL `healthy` → Flyway 16 migration → `DemoSeedLoader` nạp CPM01 → ứng dụng `healthy` (đối chiếu qua `docker compose ps` và `docker inspect`).
  4. Đối chiếu PostgreSQL (`102` accounts, `6` classes, `25` projects, `10` grade sheets) và volume `cpm-demo_submission_storage` (`seed.receipt`, `26` tệp đúng SHA-256 trong `submissions/`, `temporary/` rỗng).
  5. Dừng container (`docker compose stop`), đổi `DEMO_SEED=false` rồi mở lại (`docker compose up -d`, giữ nguyên image `demo`), xác nhận dữ liệu DB, 26 tệp + checksum giữ nguyên, HTTP `GET /css/app.css` trả `200 text/css` trùng SHA-256, logo/font/icon trả `200`, khách trên `/` và `/login` nhận `403`.
  6. Dừng `cpm-demo` và chạy thử bản `prod` (`APP_BUILD_MODE=prod`, `DEMO_SEED=false`) trên project cô lập riêng, xác nhận khởi động sạch với 16 migration, 0 dòng seed, `temporary/` và `submissions/` tồn tại, CSS/logo/font trả `200` (và kể cả khi truyền nhầm `DEMO_SEED=true` bản `prod` vẫn không chứa `DemoSeedLoader`).
  7. Sau khi hoàn tất các bước thử ở cổng mặc định, bật lại `cpm-dev-postgres-1` bằng `docker compose up -d --wait postgres` và xác minh nguyên vẹn 16 migration.
- [ ] **Quy trình Development từ bản sao sạch + thử thay đổi class Tailwind**:
  1. Chạy `npm ci`, `npm run build:css`, `npm run watch:css` + `.\mvnw.cmd -Pdev spring-boot:run "-Dspring-boot.run.profiles=dev"` kết nối PostgreSQL của project dev thử cô lập và thư mục kho tạm ngoài mã nguồn.
  2. Thêm tạm 1 class utility Tailwind duy nhất trong template thử, xác minh **cả** `watch:css` (HTTP `GET /css/app.css` với `Cache-Control: no-store` khi JVM đang chạy) **lẫn** bản build Docker đều nhận được class đó.
  3. Hoàn nguyên thay đổi thử, build lại CSS sạch, xác minh SHA-256 quay về đúng bản gốc `DB4505731ACA91AEF206BE5B3BD108A07D1EDA1161697CD25FB153541970A8B3`.

### 09.5 · Kiểm chứng tình huống lỗi môi trường, dọn dẹp và lập biên bản
Thực hiện 4 kịch bản lỗi trên project Compose thử cô lập (tuyệt đối không chạm `cpm-dev_postgres_data`):
- [ ] **PostgreSQL khởi động chậm**: tạo độ trễ khởi động ở container DB thử, xác minh `app` chờ `postgres` đạt `healthy` rồi mới khởi động và thành công.
- [ ] **Sai thông tin kết nối (`POSTGRES_PASSWORD` sai)**: xác minh `app` dừng sớm với lỗi gốc `28P01` trong `docker compose logs app`, không hỏng volume.
- [ ] **Cổng bận**: giữ trước cổng thử trên `127.0.0.1`, xác minh Compose báo lỗi bind rõ nguyên nhân và giữ nguyên volume; đổi `APP_PORT` sang cổng trống thì chạy đạt.
- [ ] **Kho tệp sai đường dẫn**: truyền `DOCKER_SUBMISSION_STORAGE_ROOT=/app/invalid-inside-workdir` và đường dẫn tương đối `relative/storage`, xác minh `app` từ chối khởi động ngay với lỗi `FILE_STORAGE_FAILED` / `Invalid seed settings`, không tạo tệp rác.
- [ ] Dọn sạch các container, volume và thư mục bản sao sạch tạm thời (chỉ giữ nguyên `cpm-dev-postgres-1` và `cpm-dev_postgres_data`, kiểm tra lại `docker compose ps` và truy vấn chỉ đọc 16 migration trên `cpm-dev`).
- [ ] Lập biên bản `docs/testing/2026-12-29-nen-tang-v1.0-09.md` ghi đầy đủ phiên bản image/digest, bảng kiểm 2 image (`prod`/`demo`), kết quả bản sao sạch hai chế độ, thử Tailwind watch + Docker, 4 tình huống lỗi + cách chẩn đoán, và giới hạn kết luận (chuyển tài liệu bàn giao, sao lưu/phục hồi và lượt `verify` M3 sang Công việc 10).

---

## 3. Điều kiện kết thúc Công việc 09

1. `docker/app/Dockerfile` và `docker-compose.yml` hoàn chỉnh, hợp lệ với `docker compose config --quiet`.
2. Bản `prod` không chứa seed, stub, fixture, trang mẫu phát triển hay bí mật (kiểm bằng `jar tf` và kiểm tra trực tiếp trong image); bản `demo` nạp được CPM01 khi bật `DEMO_SEED=true` và bảo toàn dữ liệu khi tắt và khởi động lại.
3. Hai chế độ Development và Full Docker đều chạy đạt từ bản sao sạch, `watch:css` và image đều phản ánh đúng thay đổi Tailwind rồi được hoàn nguyên sạch.
4. Cả 4 tình huống lỗi môi trường tái hiện đúng nguyên nhân gốc, volume `cpm-dev_postgres_data` nguyên vẹn 100%, không ảnh hưởng Smart Builder.
5. Biên bản `docs/testing/2026-12-29-nen-tang-v1.0-09.md` đã hoàn tất.
