# Hướng dẫn Docker, hai chế độ chạy và sao lưu phục hồi

[Trang chủ](../../README.md) · [Bắt đầu](GETTING_STARTED.md) · [PostgreSQL dev](../../docker/postgres/README.md) · [Xử lý sự cố](TROUBLESHOOTING.md)

Tài liệu này mô tả cách vận hành chung [docker-compose.yml](../../docker-compose.yml) và [docker/app/Dockerfile](../../docker/app/Dockerfile) cho cả hai chế độ **Development** và **Full Docker**, cùng quy trình sao lưu và phục hồi đồng bộ theo NFR06 / AT16.

## 1. So sánh hai chế độ

| Thành phần | Development (`cpm-dev`) | Full Docker (`cpm-demo` / `prod`) |
| --- | --- | --- |
| Lệnh khởi động | `docker compose up -d --wait postgres` | `docker compose up --build -d --wait` |
| Ứng dụng Spring Boot | Chạy trên máy bằng Maven Wrapper (`-Pdev`, profile `dev`) | Container `app` với profile `docker` (`APP_SPRING_PROFILE`) |
| Tailwind CSS | `npm run watch:css` cập nhật trực tiếp `target/generated-resources/static/css/app.css` | Build trong giai đoạn Node của Dockerfile trước khi đóng gói JAR |
| PostgreSQL | `127.0.0.1:5432`, volume `cpm-dev_postgres_data` | Service `postgres:5432` trên mạng Compose, volume riêng theo `COMPOSE_PROJECT_NAME` |
| Kho bài nộp | Thư mục cục bộ `SUBMISSION_STORAGE_ROOT` ngoài cây mã nguồn | Volume `submission_storage` gắn tại `/var/lib/course-project/storage` |

## 2. Cơ chế 2 biến tách biệt: `APP_BUILD_MODE` và `DEMO_SEED`

Dockerfile gồm 3 giai đoạn ghim đúng phiên bản trong [TECHNOLOGY_PROFILE.md](../../TECHNOLOGY_PROFILE.md):
`node:24.21.0-bookworm-slim` → `eclipse-temurin:17.0.21.1_2-jdk-jammy` → `eclipse-temurin:17.0.21.1_2-jre-jammy` (chạy user non-root `app`, `TZ=Asia/Ho_Chi_Minh`, `HEALTHCHECK` kiểm `GET http://127.0.0.1:8080/css/app.css`).

| Biến | Giá trị mặc định | Tác dụng |
| --- | --- | --- |
| `APP_BUILD_MODE` | `prod` | Chỉ chấp nhận `prod` hoặc `demo` (từ chối `dev` để không bao giờ đóng gói stub vào image). Bản `prod` loại hoàn toàn `DemoSeedLoader`, SQL/tệp seed, stub, template mẫu và tệp test. |
| `DEMO_SEED` | `false` | Chỉ có tác dụng ở bản `demo` khi chạy với duy nhất Spring profile `docker`. Sau khi nạp CPM01 thành công, phải đặt lại `DEMO_SEED=false` rồi khởi động lại container. |
| `APP_SPRING_PROFILE` | `docker` | Tách biệt khỏi `SPRING_PROFILES_ACTIVE=dev` trong `.env` Development. |
| `DOCKER_SUBMISSION_STORAGE_ROOT` | `/var/lib/course-project/storage` | Tách biệt khỏi đường dẫn Windows `SUBMISSION_STORAGE_ROOT` trong `.env` Development. |
| `APP_PORT` | `8080` | Cổng công bố trên `127.0.0.1`. |

## 3. Chạy Full Docker tách môi trường (`cpm-demo` và `prod`)

Khi chuyển từ `cpm-dev` sang `cpm-demo` trên cùng cổng mặc định `5432` và `8080`, **dừng tạm** môi trường cũ (không dùng `-v` để giữ nguyên volume `cpm-dev_postgres_data`):

```powershell
docker compose stop postgres
```

Tạo tệp biến môi trường riêng (ví dụ `.env.demo`, không commit vào Git) với `COMPOSE_PROJECT_NAME=cpm-demo`, `APP_BUILD_MODE=demo`, `DEMO_SEED=true`, `POSTGRES_PASSWORD`, `SEED_REFERENCE_TIME=2026-12-29T10:00:00+07:00`, `SEED_ACCOUNT_PASSWORD`:

```powershell
# Lần 1: dựng image demo, chạy Flyway 16 migration và nạp CPM01
docker compose --env-file .env.demo up --build -d --wait
docker compose --env-file .env.demo ps
docker compose --env-file .env.demo logs --tail 40 app
```

Sau khi xác nhận đủ dữ liệu CPM01 (`102` accounts, `26` tệp trong `submissions/`, có `seed.receipt`), đặt `DEMO_SEED=false` trong `.env.demo` rồi khởi động lại:

```powershell
docker compose --env-file .env.demo stop
# Sửa DEMO_SEED=false trong .env.demo
docker compose --env-file .env.demo up -d --wait
```

Để chạy bản `prod` sạch, dùng `APP_BUILD_MODE=prod` và `DEMO_SEED=false` trên project Compose riêng. Khi quay lại Development, dừng `cpm-demo` rồi bật lại `cpm-dev`:

```powershell
docker compose --env-file .env.demo stop
docker compose up -d --wait postgres
```

## 4. Sao lưu và phục hồi đồng bộ (PostgreSQL + kho tệp)

Luôn sao lưu và phục hồi **cả hai kho cùng một mốc** để bảo đảm siêu dữ liệu `submissions` trong PostgreSQL khớp đúng tệp thực tế trong `submission_storage`. Không áp dụng tệp `.pending` / XID từ cụm cũ sang cụm phục hồi mới.

### 4.1. Sao lưu tại cùng một mốc

1. **Dừng ghi** (dừng ứng dụng `app`, giữ `postgres` chạy để xuất nhất quán):
   ```powershell
   docker compose --env-file .env.demo stop app
   ```
2. **Ghi nhận phiên bản migration và danh mục tệp trước khi chụp**:
   ```powershell
   docker compose --env-file .env.demo exec -T postgres psql -U course_project -d course_project_management -c "SELECT max(version) AS latest_migration, count(*) AS total FROM flyway_schema_history WHERE success;"
   ```
3. **Chụp PostgreSQL (định dạng nén custom `-Fc`)**:
   ```powershell
   docker compose --env-file .env.demo exec -T postgres pg_dump -U course_project -d course_project_management -Fc -f /tmp/cpm-backup.dump
   docker cp cpm-demo-postgres-1:/tmp/cpm-backup.dump backups/cpm-backup.dump
   docker compose --env-file .env.demo exec -T postgres rm -f /tmp/cpm-backup.dump
   ```
4. **Đóng gói volume kho tệp** (gồm `submissions/`, `temporary/`, `seed.receipt`):
   ```powershell
   docker compose --env-file .env.demo run --rm --no-deps -v "${PWD}/backups:/out" --entrypoint sh app -c "tar -czf /out/cpm-storage.tar.gz -C /var/lib/course-project/storage ."
   ```
5. Ghi lại SHA-256 của `backups/cpm-backup.dump` và `backups/cpm-storage.tar.gz`.

### 4.2. Phục hồi vào cặp môi trường mới cô lập

1. Khởi tạo riêng `postgres` rỗng trên project đích (ví dụ `.env.restore` với `COMPOSE_PROJECT_NAME=cpm-restore`, `DEMO_SEED=false`):
   ```powershell
   docker compose --env-file .env.restore up -d --wait postgres
   ```
2. **Nạp PostgreSQL với `--exit-on-error`** (dùng `docker cp` trên PowerShell 5.1 để tránh hỏng dữ liệu nhị phân qua pipe):
   ```powershell
   docker cp backups/cpm-backup.dump cpm-restore-postgres-1:/tmp/cpm-backup.dump
   docker compose --env-file .env.restore exec -T postgres pg_restore -U course_project -d course_project_management --exit-on-error /tmp/cpm-backup.dump
   docker compose --env-file .env.restore exec -T postgres rm -f /tmp/cpm-backup.dump
   ```
3. **Giải nén kho tệp vào volume mới**, bảo toàn quyền `app:app`:
   ```powershell
   docker compose --env-file .env.restore run --rm --no-deps -v "${PWD}/backups:/in:ro" --entrypoint sh app -c "rm -rf /var/lib/course-project/storage/* && tar -xzf /in/cpm-storage.tar.gz -C /var/lib/course-project/storage"
   ```
4. **Khởi động `app` với `DEMO_SEED=false`** và đối chiếu:
   ```powershell
   docker compose --env-file .env.restore up -d --wait
   ```
   Xác minh: `app` đạt `healthy`, `flyway_schema_history` đủ 16 dòng, số dòng 33 bảng nghiệp vụ khớp nguồn, dữ liệu lớp `L06` (`CLOSED`) và toàn bộ SHA-256 tệp trong `submissions/` khớp với bảng `submissions` trong PostgreSQL.
