# Quy ước Git, Migration và Hợp đồng liên module

[Trang chủ](../../README.md) · [Bắt đầu](GETTING_STARTED.md) · [Backend](BACKEND_GUIDE.md) · [Ranh giới module](../architecture/MODULE_BOUNDARIES.md)

> **Kho Git chính thức**: https://github.com/Yuhnart-07/course-project-management — các quy ước dưới đây áp dụng cho cả 3 thành viên (Trần Huy, Nguyễn Đức Vinh, Trần Thảo Nhi).

## 1. Phân nhánh và Pull Request

- Nhánh chính: `main` (chỉ nhận mã đã qua kiểm thử và không lỗi biên dịch).
- Nhánh phát triển theo module và chức năng:
  - `feat/academic/<chuc-nang>` — Trần Thảo Nhi.
  - `feat/registration/<chuc-nang>` — Nguyễn Đức Vinh.
  - `feat/assessment/<chuc-nang>` — Trần Huy.
  - `fix/<module>/<mo-ta-ngan>` cho sửa lỗi; `chore/<mo-ta-ngan>` cho nền tảng/tài liệu.
- Mỗi thành viên chỉ sửa mã bên trong package module mình sở hữu theo [REQUIREMENTS.md](../../REQUIREMENTS.md). Khi cần chỉnh sửa vùng dùng chung (`config/`, `shared/`, `layouts/`, `fragments/`, `pom.xml`, `docker-compose.yml`), trao đổi với Huy trước khi tạo PR.
- **Tuyệt đối không commit**: `.env`, `.env.*` (trừ `.env.example`), mật khẩu/token/khóa bí mật, `target/`, `node_modules/`, volume PostgreSQL, `submission_storage/`, tệp sao lưu `.dump`/`.tar.gz`, log cục bộ.

## 2. Quy trình đề nghị cấp số Migration Flyway

Chuỗi migration `V001`–`V016` tại `src/main/resources/db/migration/` đã khóa lược đồ nền 33 bảng theo [MIGRATION_GUIDE.md](../database/MIGRATION_GUIDE.md).

1. **Không bao giờ sửa** tệp migration đã áp dụng và chia sẻ (`V001`–`V016` hoặc các phiên bản đã merge vào `main`).
2. Mọi thay đổi lược đồ về sau phải tạo tệp mới bắt đầu từ `V017__<mo_ta_ngan>.sql`.
3. Trước khi tạo tệp mới, báo cho **Trần Huy** để cấp số phiên bản tiếp theo và kiểm tra phụ thuộc khóa ngoại giữa 3 module.
4. Cập nhật đồng bộ [DATA_DICTIONARY.md](../database/DATA_DICTIONARY.md), [schema.dbml](../database/schema.dbml) và chạy lại `SchemaMigrationTest`, `SchemaConstraintTest` trước khi mở PR.

## 3. Quy trình phối hợp thay đổi Hợp đồng liên module

Toàn bộ chữ ký 18 interface (57 phương thức), 46 DTO record và 9 enum được cố định tại [public-api.txt](../../src/test/resources/contracts/public-api.txt) và kiểm tự động bằng `ContractSurfaceTest` (kèm `jdeps`).

1. **Không tự ý đổi chữ ký** interface/DTO trong `contracts/` khi chưa thống nhất giữa bên cung cấp và các bên gọi.
2. Khi cần bổ sung/điều chỉnh hợp đồng:
   - Cập nhật tài liệu hợp đồng tương ứng trong `docs/contracts/`.
   - Cập nhật mã Java trong `<module>/contracts/` và bản ghi chữ ký trong `src/test/resources/contracts/public-api.txt`.
   - Chạy `.\mvnw.cmd -B -ntp "-Dtest=ContractSurfaceTest,SharedTypesTest,ProviderSelectionTest" test` (dùng `clean test` nếu có đổi tên/xóa lớp).
3. **Khi chuyển từ stub sang provider thật**:
   - Triển khai interface thật trong module sở hữu (đặt trong `application/` hoặc adapter phù hợp, giữ Entity/Repository nội bộ).
   - Gỡ đăng ký bean stub tương ứng trong `src/dev/java/vn/edu/ptit/courseproject/support/stubs/DevStubConfiguration.java` (không dùng `@Primary` để che xung đột bean).
   - Chạy lại `ProviderSelectionTest` và bộ kỳ vọng `ConsumerExpectations` trên cả 3 `*ConsumerTest` để xác nhận hành vi khớp hợp đồng.
