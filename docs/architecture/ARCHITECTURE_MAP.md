# Bản đồ kiến trúc và cấu trúc thư mục · 1.1

[Kiến trúc dự án](PROJECT_ARCHITECTURE.md) · [Ranh giới module](MODULE_BOUNDARIES.md) · [Phân công](../../REQUIREMENTS.md)

Các cây dưới đây mô tả **cấu trúc đích**. Bước 2.1 bổ sung [bộ tài liệu nghiệp vụ](../business/00-OVERVIEW.md), [quy tắc kỹ thuật](../rules/00-CORE_PRINCIPLES.md), [thiết kế dữ liệu](../database/DATABASE.md), [giao diện](../guides/FRONTEND_GUIDE.md), [xử lý](../contracts/CROSS_MODULE_TRANSACTIONS.md) và [nghiệm thu](../testing/ACCEPTANCE_MATRIX.md). Tạo từng thành phần thực thi theo kế hoạch triển khai được duyệt. Dấu ngoặc nhọn liệt kê các tên cùng cấp.

Bước 4 đã chốt [Base UI 1.0](../../design-system/MASTER.md) và [thư viện thành phần](../guides/UI_COMPONENTS.md). Trang preview thuộc giai đoạn triển khai.

## 1. Luồng xử lý

```mermaid
flowchart TD
    Browser[Trình duyệt] --> Security[Spring Security]
    Security --> MVC[Spring MVC và Form DTO]
    MVC --> H[Assessment · Huy]
    MVC --> V[Registration · Vinh]
    MVC --> N[Academic · Nhi]
    H --> HDB[10 bảng đánh giá]
    V --> VDB[13 bảng đăng ký]
    N --> NDB[10 bảng học vụ]
    HDB --> DB[(PostgreSQL)]
    VDB --> DB
    NDB --> DB
    H --> Files[Kho tệp riêng]
    MVC --> View[View Model và Thymeleaf]
    View --> Browser
```

Sơ đồ thể hiện đường xử lý chính. Khi một nghiệp vụ cần phối hợp, service gọi hợp đồng do module sở hữu dữ liệu công khai. Ba nhóm bảng nằm trong cùng database.

## 2. Thư mục gốc

```text
course-project-management/
├── AGENTS.md
├── README.md
├── REQUIREMENTS.md
├── TECHNOLOGY_PROFILE.md
├── .github/
│   ├── workflows/ci.yml
│   └── pull_request_template.md
├── .mvn/wrapper/maven-wrapper.properties
├── mvnw
├── mvnw.cmd
├── pom.xml
├── package.json
├── package-lock.json
├── .editorconfig
├── .gitattributes
├── .gitignore
├── .env.example
├── .dockerignore
├── docker-compose.yml
├── docker/
│   ├── app/Dockerfile
│   └── postgres/README.md
├── design-system/
│   ├── MASTER.md
│   ├── preview.html
│   └── assets/
├── docs/
└── src/
    ├── main/{java,resources,frontend}/
    ├── dev/{java,resources}/
    └── test/{java,resources}/
```

Maven Wrapper chuẩn hóa build Java. npm quản lý công cụ tạo CSS. Dockerfile đóng gói ứng dụng và tài nguyên đã build. CI và mẫu Pull Request là khuyến nghị cho giai đoạn tích hợp. Tệp môi trường cá nhân, bí mật, thư mục build, dữ liệu PostgreSQL và bài nộp nằm ngoài Git.

## 3. Package Java

```text
src/main/java/vn/edu/ptit/courseproject/
├── CourseProjectApplication.java
├── config/
│   ├── WebConfig.java
│   ├── SecurityConfig.java
│   ├── PersistenceConfig.java
│   └── TimeConfig.java
├── shared/
│   ├── security/
│   ├── exception/
│   ├── validation/
│   ├── pagination/
│   ├── web/
│   └── time/
├── assessment/
│   ├── contracts/dto/
│   ├── milestone/
│   ├── submission/
│   ├── feedback/
│   ├── grading/
│   └── publication/
├── registration/
│   ├── contracts/dto/
│   ├── enrollment/
│   ├── group/
│   ├── topic/
│   ├── registrationrequest/
│   ├── review/
│   ├── assignment/
│   └── closure/
└── academic/
    ├── contracts/dto/
    ├── authentication/
    ├── account/
    ├── semester/
    ├── course/
    ├── courseclass/
    ├── lecturer/
    ├── rubric/
    ├── dashboard/
    ├── lookup/
    ├── report/
    └── audit/
```

`contracts/` chứa Java interface công khai, `contracts/dto/` chứa dữ liệu trao đổi. Tên `registrationrequest` dành cho hồ sơ đăng ký, còn `application` dành cho tầng điều phối. Ví dụ đường dẫn của chức năng nộp bài dưới package gốc như sau.

```text
assessment/submission/
├── presentation/
│   ├── SubmissionController.java
│   ├── form/SubmissionForm.java
│   └── viewmodel/
├── application/
│   ├── SubmissionService.java
│   ├── SubmissionQueryService.java
│   └── dto/
├── domain/
│   ├── Submission.java
│   ├── SubmissionPolicy.java
│   └── SubmissionRepository.java
└── infrastructure/
    ├── persistence/JpaSubmissionRepository.java
    └── storage/LocalSubmissionStorage.java
```

Tên lớp minh họa vị trí đặt mã. DTO nội bộ trong `application/dto/` phục vụ riêng nhóm chức năng.

## 4. Mẫu trang, CSS và JavaScript

```text
src/main/
├── frontend/css/
│   ├── app.css
│   ├── tokens.css
│   ├── base.css
│   ├── layout.css
│   ├── components.css
│   ├── utilities.css
│   └── modules/{assessment,registration,academic}.css
└── resources/
    ├── templates/
    │   ├── layouts/{main,auth}.html
    │   ├── fragments/
    │   │   ├── layout/{head,sidebar,navbar,breadcrumb,footer,scripts}.html
    │   │   ├── ui/{page-header,section-header,stat-card,toolbar,tabs,action-dropdown,detail-list}.html
    │   │   ├── ui/{button,badge,card,table,pagination,modal,confirm-dialog}.html
    │   │   ├── ui/{toast,alert,empty-state,loading}.html
    │   │   ├── form/{input,select,textarea,checkbox,radio,date-time}.html
    │   │   ├── form/{form-actions,error-summary}.html
    │   │   └── form/{file-upload,search,filter,field-error}.html
    │   ├── error/{400,403,404,409,500}.html
    │   ├── assessment/{milestone,submission,feedback,grading,publication}/
    │   ├── registration/{enrollment,group,topic,registration-request,review,assignment,closure}/
    │   ├── academic/{authentication,account,semester,course,course-class,lecturer,rubric}/
    │   └── academic/{dashboard,lookup,report}/
    └── static/
        ├── js/
        │   ├── shared/{main,sidebar,dropdown,modal,confirm,toast,form,table}.js
        │   ├── assessment/
        │   ├── registration/
        │   └── academic/
        ├── images/{brand,illustrations}/
        ├── icons/
        └── fonts/
```

Trong mỗi thư mục trang, dùng `list.html`, `detail.html`, `form.html` hoặc mẫu theo thao tác đã đặc tả. Fragment riêng của chức năng nằm cạnh trang trong `fragments/`. Ví dụ Vinh đặt bảng thành viên ở `templates/registration/group/fragments/member-table.html`. Nhi đặt biểu mẫu học kỳ ở `templates/academic/semester/form.html`. CSS đầu ra được đóng gói vào `static/css/` trên classpath.

## 5. Môi trường, dữ liệu và kiểm thử

```text
src/
├── main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   ├── application-docker.yml
│   ├── application-prod.yml
│   └── db/migration/
├── dev/
│   ├── java/vn/edu/ptit/courseproject/support/stubs/
│   │   └── {assessment,registration,academic}/
│   └── resources/db/seed/
│       ├── 01_accounts.sql
│       ├── 02_semesters_and_courses.sql
│       ├── 03_classes_and_lecturers.sql
│       ├── 04_students_and_enrollments.sql
│       ├── 05_rubric_criteria.sql
│       ├── 06_groups_and_invitations.sql
│       ├── 07_topics_and_registrations.sql
│       ├── 08_supervisor_assignments.sql
│       ├── 09_milestones.sql
│       ├── 10_submissions_and_feedbacks.sql
│       ├── 11_grades_and_publications.sql
│       ├── 12_business_exceptions.sql
│       └── 13_audit_logs.sql
└── test/
    ├── java/vn/edu/ptit/courseproject/
    │   ├── support/{fixtures,fakes,containers,security}/
    │   ├── assessment/
    │   ├── registration/
    │   ├── academic/
    │   ├── contracts/
    │   └── integration/
    └── resources/
        ├── application-test.yml
        ├── fixtures/
        └── files/
```

| Phạm vi | Cách nạp |
| --- | --- |
| Chung | `application.yml` chứa cấu hình nền. Flyway đọc migration theo thứ tự toàn cục. |
| Phát triển | `dev` dùng PostgreSQL trong Docker. Cấu hình build riêng nạp `src/dev` khi cần. Mỗi hợp đồng dùng một triển khai tại một thời điểm. |
| Docker | `docker` cấu hình mạng và kho tệp trong container. Chế độ demo chỉ lấy bộ seed được chọn từ `src/dev/resources/db/seed/`, độc lập với các stub Java. |
| Kiểm thử | `test` sử dụng fixture riêng, PostgreSQL Testcontainers và tệp thử nghiệm. Test từng module phản chiếu package chức năng. |
| Triển khai chính thức | `prod` nhận cấu hình từ môi trường. Loại seed mẫu, stub và fixture khỏi bản phát hành chính thức. |

Hai vùng lưu trữ ngoài cây mã nguồn là volume `postgres_data` và `submission_storage`. Kho tệp có vùng `temporary/` và `submissions/`. Khi chạy ứng dụng trên máy, cấu hình đường dẫn kho riêng tương ứng.

## 6. Tài liệu dự án

```text
docs/
├── architecture/
│   ├── PROJECT_ARCHITECTURE.md
│   ├── ARCHITECTURE_MAP.md
│   └── MODULE_BOUNDARIES.md
├── business/
│   ├── 00-OVERVIEW.md
│   ├── 01-ACTORS_AND_PERMISSIONS.md
│   ├── 02-BUSINESS_RULES.md
│   ├── 03-FUNCTIONAL_REQUIREMENTS.md
│   ├── 04-NON_FUNCTIONAL_REQUIREMENTS.md
│   ├── 05-STATE_MACHINES.md
│   ├── 06-BUSINESS_FLOWS.md
│   ├── 07-BUSINESS_EXCEPTIONS.md
│   ├── 08-TRACEABILITY_MATRIX.md
│   └── modules/{assessment,registration,academic}.md
├── rules/
│   ├── 00-CORE_PRINCIPLES.md
│   ├── domains/
│   │   ├── backend-architecture.md
│   │   ├── frontend-architecture.md
│   │   ├── database-design.md
│   │   ├── security-and-auth.md
│   │   ├── module-integration.md
│   │   ├── transaction-and-concurrency.md
│   │   ├── file-storage.md
│   │   ├── testing-and-quality.md
│   │   └── devops-deployment.md
│   └── profiles/
│       ├── backend-java-spring.md
│       ├── frontend-thymeleaf-tailwind.md
│       ├── database-postgresql.md
│       └── devops-docker.md
├── contracts/
│   ├── ASSESSMENT_CONTRACTS.md
│   ├── REGISTRATION_CONTRACTS.md
│   ├── ACADEMIC_CONTRACTS.md
│   └── CROSS_MODULE_TRANSACTIONS.md
├── database/
│   ├── DATABASE.md
│   ├── DATA_DICTIONARY.md
│   ├── MIGRATION_GUIDE.md
│   ├── SEED_DATA.md
│   └── schema.dbml
├── modules/
│   └── {assessment,registration,academic}/
│       ├── MODULE<1|2|3>.md
│       ├── REQUIREMENTS.md
│       └── plans/
├── guides/
│   ├── GETTING_STARTED.md
│   ├── BACKEND_GUIDE.md
│   ├── FRONTEND_GUIDE.md
│   ├── UI_COMPONENTS.md
│   ├── DOCKER_GUIDE.md
│   ├── GIT_WORKFLOW.md
│   └── TROUBLESHOOTING.md
└── testing/
    ├── TESTING_GUIDE.md
    ├── ACCEPTANCE_MATRIX.md
    └── {assessment,registration,academic}.md
```

`business/modules/` chứa đặc tả UC trích từ Rule. `modules/<module>/` quản lý yêu cầu triển khai và phiên bản kế hoạch từng module. `REQUIREMENTS.md` tại gốc quản lý phân công chung. Xem [quy tắc phân tách nguồn](PROJECT_ARCHITECTURE.md#6-phân-tách-rule-và-điều-hướng-tài-liệu).
