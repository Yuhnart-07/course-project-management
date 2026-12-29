# Phạm vi kiểm thử và bằng chứng

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · RULE_ver12 §1, 7.2, 17–19 · Kiến trúc 1.1

[Ma trận](../../testing/ACCEPTANCE_MATRIX.md) · [Hướng dẫn kiểm thử](../../testing/TESTING_GUIDE.md) · [Truy vết](../../business/08-TRACEABILITY_MATRIX.md)

1. Lần từ FR hoặc NFR đến tác nhân, UC, biểu mẫu, màn hình, dữ liệu và AT. Với thay đổi quyền, kiểm tra cả người được cấp quyền và người mất quyền. Đối chiếu ngoại lệ, dữ liệu biên và mọi nhánh trong tình huống gốc.

2. JUnit và Mockito phục vụ kiểm tra logic độc lập. Dùng Spring Boot Test và MockMvc cho biểu mẫu, xác thực và quyền. Dùng PostgreSQL qua Testcontainers cho ràng buộc, khóa và giao dịch. Dùng trình duyệt xác minh giao diện và luồng demo.

3. Đối chiếu cả 23 nhóm AT. Ma trận có 102 ca gốc, 10 ca bổ sung ver11 và 18 ca bổ sung ver12. Các nhóm AT01, AT08, AT15, AT16 và AT17 có nội dung riêng tại §18.1.

4. Ghi kết quả quan sát, điều kiện và bằng chứng cho từng lần chạy. Giữ nguyên mã và checkbox do người dùng quản lý. Các mục tiêu NFR04 và chiều rộng NFR05 chờ xác nhận.
