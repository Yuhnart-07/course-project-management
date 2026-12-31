package vn.edu.ptit.courseproject.academic.report.domain;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;

@NullMarked
public final class PublishedResultCsvExporter {
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VN_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss XXX");
    private static final String HEADER =
            "MaHoSo,MaLop,MaSinhVien,HoTen,DiemTienDo,DiemSanPham,DiemBaoCao,TongDiem,MaLanChot,ThoiDiemCongBo";

    private PublishedResultCsvExporter() {
    }

    public static byte[] exportUtf8WithBom(List<PublishedRow> rows) {
        var sb = new StringBuilder();
        sb.append('\uFEFF').append(HEADER).append("\r\n");
        for (PublishedRow row : rows) {
            sb.append(CsvFormulaSanitizer.sanitizeCell(String.valueOf(row.projectId()))).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(String.valueOf(row.classId()))).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(row.studentCode())).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(row.fullName())).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(formatScore(row.scores().get(CriterionCode.PROGRESS)))).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(formatScore(row.scores().get(CriterionCode.PRODUCT)))).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(formatScore(row.scores().get(CriterionCode.REPORT)))).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(formatScore(row.total()))).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(String.valueOf(row.finalizationId()))).append(',')
                    .append(CsvFormulaSanitizer.sanitizeCell(VN_TIME.format(row.publishedAt().atZone(VN_ZONE))))
                    .append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String formatScore(@Nullable BigDecimal score) {
        return score == null ? "" : score.toPlainString();
    }
}
