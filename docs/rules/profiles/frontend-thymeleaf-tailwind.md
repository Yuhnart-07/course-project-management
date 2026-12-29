# Thymeleaf, Tailwind CSS và JavaScript

[Tra cứu theo mục](../../business/00-OVERVIEW.md) · [Phân công 5.0](../../../REQUIREMENTS.md) · [Kiến trúc 1.1](../../architecture/PROJECT_ARCHITECTURE.md)

**Căn cứ** · Kiến trúc 1.1 · [Công nghệ và phiên bản](../../../TECHNOLOGY_PROFILE.md) · RULE_ver12 §8, 14–16, 18–19

Spring MVC truyền View Model cho Thymeleaf. Dùng `templates/layouts/main.html` cho trang ứng dụng và `layouts/auth.html` cho trang xác thực. Các fragment dùng chung nằm dưới `templates/fragments/{layout,ui,form}/`. Trang nghiệp vụ thuộc `templates/<module>/<feature>/`.

Dùng `src/main/frontend/css/app.css` làm đầu vào Tailwind CLI. Dùng chung token và thành phần nền. CSS đặc thù nằm trong `css/modules/<module>.css`. JavaScript thuần nằm dưới `src/main/resources/static/js/shared/` hoặc `static/js/<module>/`.

Chế độ watch và tạo JAR cùng quét template và JavaScript. Đóng gói CSS sinh ra vào `static/css/` trên classpath. Quản lý đầu vào và tệp khóa npm trong Git.

Đối chiếu nhãn, thông báo, điều khiển bàn phím, dữ liệu rỗng, trường bị từ chối và trạng thái cũ. Kiểm tra cả HTML trả về khi tài khoản mất quyền. Mỗi thao tác ghi phải đi qua bảo vệ CSRF và kiểm tra quyền tại máy chủ.

[Kiến trúc giao diện](../domains/frontend-architecture.md) · [Màn hình theo quyền](../../guides/FRONTEND_GUIDE.md)
