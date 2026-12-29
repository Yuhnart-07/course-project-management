# Bước 6 · Kế hoạch kiểm chứng mốc M2 trên máy Huy

**Bản 1 · 29/12/2026 · Huy đã duyệt**

**Mục tiêu** — Xác nhận toàn bộ bộ nền từ Công việc **01–08** đạt điều kiện **Mốc M2 (Chạy độc lập)** trên máy Huy để chốt cơ sở chuyển sang **Công việc 09 (Full Docker)**, đồng thời ghi nhận rõ các hạng mục chờ bàn giao cho Vinh và Nhi.

**Căn cứ** — [Kế hoạch nền tảng v1.0 (§1, §5, §6)](2026-12-28-nen-tang-dung-chung-v1.0.md), [Kế hoạch điều phối 04–10 (§1 quyết định 1A/2B, §7)](2026-12-29-buoc-6-thuc-hien-04-10.md), [Kế hoạch 08 (§4)](2026-12-29-buoc-6-cong-viec-08.md) và 8 biên bản `01`–`08` trong `docs/testing/`.

**Nguyên tắc và giới hạn**
- **Không chạy toàn bộ dự án** (`.\mvnw.cmd clean`, `.\mvnw.cmd verify` giữ dành riêng cho mốc **M3** đã duyệt). Tái sử dụng bằng chứng còn hiệu lực của `01`–`08`, chỉ chạy lại nhóm chịu ảnh hưởng bởi thay đổi cuối cùng ở việc 08.
- **Không sửa** mã nguồn sản phẩm, migration `V001`–`V016`, [chữ ký hợp đồng](../../../src/test/resources/contracts/public-api.txt), kế hoạch v1.0 đã duyệt hay ghi dữ liệu thử vào PostgreSQL `cpm-dev`.
- **Phân tách kết luận**: chỉ chốt **M2 đạt trên máy Huy**; mốc **M2 toàn nhóm** giữ trạng thái chờ bằng chứng chạy thử trên máy Vinh và Nhi sau bàn giao theo phương án **2B**.

---

## 1. Hiện trạng bằng chứng 01–08 và điểm cần chạy bổ sung

| Nhóm công việc | Biên bản hiện có | Hiệu lực sau các sửa đổi cuối của việc 08 (12:46:26) |
| --- | --- | --- |
| 01–03 · Build, PostgreSQL, 18 hợp đồng | [01](../../testing/2026-12-28-nen-tang-v1.0-01.md), [02](../../testing/2026-12-28-nen-tang-v1.0-02.md), [03](../../testing/2026-12-28-nen-tang-v1.0-03.md) | Còn hiệu lực (`ContractSurfaceTest`, `DatabaseStartupTest` đều đã chạy lại đạt sau 12:45) |
| 04 · 16 Flyway migration & ràng buộc | [04](../../testing/2026-12-29-nen-tang-v1.0-04.md) | Còn hiệu lực (16 tệp SQL không đổi từ 11:25; `SchemaMigrationTest`, `SchemaConstraintTest` 24 ca (26 ca nếu tính kèm `DatabaseStartupTest` theo biên bản 04)) |
| 05 · Bộ dữ liệu mẫu CPM01 | [05](../../testing/2026-12-29-nen-tang-v1.0-05.md) | Còn hiệu lực (`SeedSourceTest` và `SeedStorageTest` chạy lúc `12:01`, trước khi `pom.xml` sửa lúc `12:37:46`, nhưng thư mục `db/seed/` không đổi và `SeedDataTest`, `SeedModeTest`, `ExampleResourcesTest` đã chạy lại đạt sau đó) |
| 06 · Bảo mật, trang lỗi, kho tệp | [06](../../testing/2026-12-29-nen-tang-v1.0-06.md) | Còn hiệu lực (`WebSecurityTest` chạy lại đạt ở 08; mã `storage/` không đổi từ 11:57) |
| 07 · Base UI 1.0 & đóng gói CSS | [07](../../testing/2026-12-29-nen-tang-v1.0-07.md) | Còn hiệu lực (`fragments/form/input.html` sửa lúc `12:46:24`, đã được kiểm lại bởi `LayoutRenderingTest`, `UiFormTest`, `UiResourceTest` (12:48) và Chrome 210/210 (13:10)) |
| 08 · BM01, BM02.2, 9 stub, 3 kịch bản | [08](../../testing/2026-12-29-nen-tang-v1.0-08.md) | **Cần chạy bổ sung 1 điểm**: `AcademicQueries.java` và `RegistrationQueries.java` được sửa lúc `12:46:25`, sau lượt `ConsumerSeedParityTest` (`12:45:42`) |

---

## 2. Các đầu việc kiểm chứng (4 bước)

### M2.1 · Đối chiếu toàn bộ bằng chứng 01–08 và hiện trạng môi trường
- [ ] Kiểm kê đủ 8 biên bản `01`–`08` và tổng hợp 25 lớp kiểm thử tự động (156 ca) trong `target/surefire-reports` (0 thất bại, 0 lỗi, 0 bỏ qua).
- [ ] Kiểm tra chỉ đọc container `cpm-dev-postgres-1` (`docker compose ps` healthy, `flyway_schema_history` giữ nguyên 16 dòng hợp lệ, không bị nhiễm dữ liệu thử).
- [ ] Đối chiếu phần thuộc `04–08` của 4 điểm rủi ro đầu tại §6 kế hoạch v1.0 đã có bằng chứng ở M2 (V015 ngoại lệ khóa NULL, seed lặp/manifest ở 05, 403 không rò dữ liệu, kiểm bean/3 JAR/CSS ở 08); ghi rõ phần image Docker (rủi ro 4) thuộc việc 09, phần phục hồi kho (rủi ro 2) thuộc việc 10, và rủi ro 5 (provider thật, rollback giao dịch thật) chuyển tiếp sang M4.

### M2.2 · Chạy lại nhóm đối chiếu CPM01 và 3 kịch bản độc lập M2
Chạy tại gốc dự án trên PowerShell với Docker Desktop đang hoạt động (dùng Testcontainers riêng, không chạm `cpm-dev`):

```powershell
# 1. Đối chiếu fixture với CPM01 + 3 kịch bản độc lập (chế độ mặc định — fake) + hợp đồng
.\mvnw.cmd -B -ntp "-Dtest=ConsumerSeedParityTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest,ProviderSelectionTest,ContractSurfaceTest" test -l target/m2-default.log

# 2. Chạy lại 3 kịch bản độc lập ở chế độ -Pdev (xác nhận 9 stub khớp cùng bộ kỳ vọng)
.\mvnw.cmd -B -ntp -Pdev "-Dtest=ProviderSelectionTest,AcademicConsumerTest,RegistrationConsumerTest,AssessmentConsumerTest" test -l target/m2-dev.log
```

- [ ] Xác nhận cả hai lượt đạt 0 thất bại, 0 lỗi, 0 bỏ qua, đúng số ca kỳ vọng:
  - **Nhi · `AcademicConsumerTest`** (L01–L02): phân biệt `ACTIVE` với chưa mở thực tế, thiếu định mức, từ chối người ngoài lớp.
  - **Vinh · `RegistrationConsumerTest`** (L03–L04): phân biệt phân công muộn với cơ hội nộp hợp lệ, sai phạm vi, `VERSION_CONFLICT`.
  - **Huy · `AssessmentConsumerTest`** (L05): phiên bản, thành viên khóa, trọng số 30/40/30 đã khóa, `Optional.empty()` vs `ACCESS_DENIED`.
  - **Mốc chung · `ConsumerSeedParityTest`** (L01–L06): fixture khớp CPM01, gồm lớp L06 đã kết thúc và tách sinh viên chưa tham gia khỏi Không hoàn thành.

### M2.3 · Kiểm tra gọn đầu ra và vệ sinh môi trường trước khi sang 09
- [ ] Xác minh tệp CSS `target/generated-resources/static/css/app.css` trùng SHA-256 trong cả 3 JAR (`dev`, mặc định, `demo`) và chưa bị thay đổi sau việc 08.
- [ ] Kiểm tra không còn tiến trình Java thử nghiệm hoặc tệp tạm dở dang ngoài `target/`.

### M2.4 · Lập biên bản chốt mốc M2 trên máy Huy
- [ ] Tạo `docs/testing/2026-12-29-nen-tang-v1.0-m2.md` theo đúng mẫu bảng §6 của kế hoạch v1.0.
- [ ] Ghi rõ:
  - Tóm tắt bằng chứng 01–08 và kết quả hai lệnh mới ở M2.2 (`target/m2-default.log`, `target/m2-dev.log`).
  - Kết quả từng kịch bản M2 (Nhi, Vinh, Huy, mốc L06) trên máy Huy.
  - Bảng giới hạn và điều kiện còn chờ: bằng chứng máy Vinh và Nhi (M1/M2 toàn nhóm), Full Docker (09), sao lưu/phục hồi & `verify` toàn bộ (10/M3), nghiệp vụ thật (M4).

---

## 3. Điều kiện chốt M2 trên máy Huy để chuyển sang Công việc 09

1. Đủ 8 biên bản `01`–`08` còn hiệu lực, không có tệp nguồn nào sửa sau lượt kiểm cuối.
2. Cả 2 lượt chạy tại M2.2 đạt `BUILD SUCCESS`, 0 lỗi, 0 thất bại, 0 bỏ qua.
3. PostgreSQL `cpm-dev` ở trạng thái healthy, đúng 16 migration Flyway, sạch dữ liệu thử.
4. Biên bản `docs/testing/2026-12-29-nen-tang-v1.0-m2.md` đã được lập và đối chiếu đúng giới hạn kết luận.
