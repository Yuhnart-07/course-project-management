# Java, Spring Boot và Spring MVC

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · Kiến trúc 1.1 · [Công nghệ và phiên bản](../../../TECHNOLOGY_PROFILE.md) · RULE_ver12 §8, 14–16, 18–19

Đặt mã dưới `src/main/java/vn/edu/ptit/courseproject/<module>/<feature>/`. Controller và form ở `presentation`, service và DTO nội bộ ở `application`, thực thể và chính sách ở `domain`, truy cập JPA hoặc kho tệp ở `infrastructure`. Dùng `registrationrequest` cho hồ sơ đăng ký. Java interface liên module nằm ở `<module>/contracts/`.

Ứng dụng dùng một Maven project, Java 17, UTF-8 và Maven Wrapper. Dùng bộ phiên bản do Spring Boot quản lý theo hồ sơ công nghệ. Bản build tạo một JAR kèm tài nguyên giao diện.

Kiểm tra Form DTO tại điểm nhận và điều kiện thay đổi tại service. Giao dịch của ca sử dụng do service chủ trì quản lý. Khi nhiều thao tác CSDL phải cùng hoàn tất, kiểm chứng rollback qua đường gọi thật. Với điểm cá nhân, tính theo số thập phân chính xác và chỉ làm tròn nửa lên đến hai chữ số sau khi cộng theo §3.11.

Kiểm tra các trường hợp quyền, thời điểm biên, ngoại lệ và yêu cầu gửi lặp. Đặt test cùng đường dẫn package tương ứng trong `src/test/java/`. Phân tách test hợp đồng với kiểm tra giao dịch xuyên module.

[Backend](../domains/backend-architecture.md) · [Tích hợp](../domains/module-integration.md) · [Giao dịch](../domains/transaction-and-concurrency.md)
