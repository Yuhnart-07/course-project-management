# Đề tài 33 · Công nghệ và phiên bản

**Bản 1.1 · 28/12/2026**

Phương án 1.1 bổ sung Full Docker và phân tách Rule theo nhiệm vụ. Xem [kiến trúc đã duyệt](docs/architecture/PROJECT_ARCHITECTURE.md), [cây thư mục đích](docs/architecture/ARCHITECTURE_MAP.md) và [ranh giới module](docs/architecture/MODULE_BOUNDARIES.md).

Áp dụng cho cả ba module theo [phân công 5.0](REQUIREMENTS.md). Căn cứ thiết kế là [RULE_ver12, mục 8.2 và 20](../RULE_ver12.md) và quyết định dùng Thymeleaf cùng Tailwind CSS của Huy.

## Kiến trúc

Một ứng dụng Spring Boot dạng modular monolith, chia package theo nghiệp vụ thành `assessment`, `registration` và `academic`. Các module giao tiếp bằng Java interface và DTO. Mỗi module quản lý thao tác ghi trên dữ liệu mình phụ trách. Các luồng phối hợp tuân theo [ranh giới và giao dịch đã phân công](REQUIREMENTS.md#ranh-giới-lập-trình-và-kiểm-thử-riêng).

Spring MVC nhận biểu mẫu qua Controller và Form DTO. Service kiểm tra quyền theo đối tượng, thực hiện nghiệp vụ và quản lý giao dịch. Repository truy cập PostgreSQL. Spring Security quản lý phiên, bảo vệ CSRF và dùng BCrypt theo Rule. Tệp nộp nằm ngoài thư mục web công khai.

Thymeleaf dựng HTML phía máy chủ với layout và fragment dùng chung. JavaScript thuần xử lý tương tác trên trang. Tailwind CLI biên dịch CSS từ các mẫu giao diện. Node.js và npm phục vụ bước xây dựng CSS.

## Phiên bản dùng chung

| Thành phần | Phiên bản | Cách áp dụng |
|---|---|---|
| Eclipse Temurin JDK | 17.0.21.1+2 | Biên dịch với Java 17, mã nguồn UTF-8 |
| Spring Boot | 4.2.0 | Dùng cùng phiên bản cho Maven parent và plugin |
| Apache Maven | 3.10.3 | Chạy bằng Maven Wrapper 3.4.0 |
| Node.js / npm | 24.21.0 LTS / 11.19.0 | Dùng `npm ci` với `package-lock.json` |
| Tailwind CSS / @tailwindcss/cli | 4.3.5 / 4.3.5 | Khóa cả hai gói ở phiên bản chính xác |
| PostgreSQL | 18.7 | Dùng cùng phiên bản cho Docker Compose và Testcontainers |
| Docker Desktop trên Windows | 4.103.0 | Môi trường tham chiếu với Engine 29.10.2 và Compose 5.8.1 |
| Git for Windows | 2.55.0.windows.5 | Phiên bản tham chiếu trên máy Huy, dùng GitHub để cộng tác |

Mỗi thành viên chạy PostgreSQL cục bộ với cùng migration và dữ liệu mẫu. Flyway quản lý thay đổi lược đồ. Hibernate kiểm tra đối chiếu lược đồ khi chạy ứng dụng.

## Docker và môi trường chạy

| Chế độ | Máy thành viên | Docker Compose |
| --- | --- | --- |
| Development | JDK, Maven Wrapper, Node.js và npm để chạy Spring Boot và theo dõi thay đổi CSS | Service `postgres` |
| Full Docker | Docker và trình duyệt | Service `app` đóng gói Spring Boot, Thymeleaf và CSS đã build, kết nối service `postgres` |

Hai chế độ dùng cùng tệp Compose. PostgreSQL lưu dữ liệu trong `postgres_data`. Full Docker dùng thêm `submission_storage` cho bài nộp. Ứng dụng chạy Flyway khi PostgreSQL sẵn sàng. Chỉ nạp dữ liệu mẫu trong môi trường phát triển hoặc khi bật chế độ demo. Xem [thiết kế vận hành](docs/architecture/PROJECT_ARCHITECTURE.md#5-hai-chế-độ-chạy-docker) để đối chiếu cấu hình dự kiến.

## Thư viện do Spring Boot quản lý

Maven lấy các phiên bản sau từ `spring-boot-dependencies:4.2.0`. Khai báo dependency theo BOM để các module dùng cùng bộ phiên bản.

| Thành phần | Phiên bản |
|---|---|
| Spring Framework / Spring Web MVC | 7.1.0 |
| Tomcat nhúng | 11.0.27 |
| Thymeleaf / thymeleaf-spring6 | 3.1.7.RELEASE |
| Spring Security | 7.2.0 |
| Spring Data JPA | 4.2.0 |
| Hibernate ORM | 7.4.15.Final |
| PostgreSQL JDBC | 42.7.14 |
| Flyway Core / flyway-database-postgresql | 12.11.0 |
| Spring Boot Test | 4.2.0 |
| JUnit Jupiter | 6.1.3 |
| Mockito | 5.24.0 |
| Testcontainers PostgreSQL / JUnit Jupiter | 2.0.5 |

## Kiểm chứng

Ngày 28/12/2026, máy Huy có Temurin 17.0.21.1+2, Maven hệ thống 3.9.9, Node.js 24.21.0, npm 11.19.0 và Git 2.55.0.windows.5. Phiên PowerShell chưa tìm thấy `docker` và `psql`. Với PostgreSQL trong Docker, có thể chạy `psql` bên trong container.

Đã đối chiếu yêu cầu Java và Maven của Spring Boot, bảng phiên bản BOM và hỗ trợ PostgreSQL 18 của Flyway. Khi có bộ khung, cần xác minh phiên bản thực tế qua Maven Wrapper, cây dependency và tệp khóa npm, biên dịch CSS, chạy migration và seed trên PostgreSQL rỗng, mở trang đăng nhập theo AT01 và chạy kiểm thử tích hợp với Testcontainers.

### Nguồn đối chiếu

- [Yêu cầu hệ thống Spring Boot](https://docs.spring.io/spring-boot/4.2/system-requirements.html) và [bảng phiên bản thư viện](https://docs.spring.io/spring-boot/4.2/appendix/dependency-versions/coordinates.html)
- [Maven](https://maven.apache.org/download.cgi) và [Maven Wrapper](https://maven.apache.org/tools/wrapper/download.cgi)
- [Node.js 24.21.0](https://nodejs.org/en/blog/release/v24.21.0), [Tailwind CSS 4.3.5](https://github.com/tailwindlabs/tailwindcss/releases/tag/v4.3.5) và [Tailwind CLI](https://tailwindcss.com/docs/installation/tailwind-cli)
- [PostgreSQL](https://www.postgresql.org/support/versioning/), [Flyway cho PostgreSQL](https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database) và [Docker Desktop](https://docs.docker.com/desktop/release-notes/)
