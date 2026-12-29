# PostgreSQL, Flyway và Hibernate

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · Kiến trúc 1.1 · [Công nghệ và phiên bản](../../../TECHNOLOGY_PROFILE.md) · RULE_ver12 §8, 14–16, 18–19

PostgreSQL 18.7 dùng cho Compose và Testcontainers. Flyway đọc chuỗi migration chung dưới `src/main/resources/db/migration/`. Hibernate đối chiếu lược đồ bằng `ddl-auto=validate`. Bảo toàn migration đã chia sẻ và áp dụng, bổ sung phiên bản mới khi thay đổi.

Đối chiếu §14.1 khi định kiểu khóa, thời điểm, số thập phân và trường có thể rỗng. Dùng `timestamptz` cho thời điểm và hiển thị giờ Việt Nam. Kiểm tra độ chính xác của điểm trước khi lưu vào `numeric(4,2)`. Dùng FK lịch sử theo quy tắc RESTRICT.

Kiểm tra khóa duy nhất có điều kiện, khóa ghép và chỉ mục theo §14.5. Trong giao dịch, đọc lại tập liên quan và quyền sau khi khóa. Thử cạnh tranh trực tiếp trên PostgreSQL với dữ liệu có thể đối chiếu sau commit và rollback.

Bộ seed phát triển tách khỏi migration, nạp theo thứ tự tài khoản, học vụ, đăng ký, đánh giá và kịch bản demo. Kiểm tra nạp lại và đối chiếu dữ liệu mẫu với bộ tệp tương ứng.

[Thiết kế dữ liệu](../../database/DATABASE.md) · [Quy tắc CSDL](../domains/database-design.md)
