package vn.edu.ptit.courseproject.academic.report;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.contracts.dto.CriterionCode;
import vn.edu.ptit.courseproject.academic.report.domain.CsvFormulaSanitizer;
import vn.edu.ptit.courseproject.academic.report.domain.PublishedResultCsvExporter;
import vn.edu.ptit.courseproject.assessment.contracts.dto.PublishedRow;

import static org.assertj.core.api.Assertions.assertThat;

class CsvFormulaSanitizerTest {
    @Test
    void at15NeutralizesFormulaTriggersAndEscapesCsvDelimiters() {
        assertThat(CsvFormulaSanitizer.sanitizeCell("=SUM(A1:A2)")).isEqualTo("'=SUM(A1:A2)");
        assertThat(CsvFormulaSanitizer.sanitizeCell("+1+1")).isEqualTo("'+1+1");
        assertThat(CsvFormulaSanitizer.sanitizeCell("-cmd|' /C calc'!A0")).isEqualTo("'-cmd|' /C calc'!A0");
        assertThat(CsvFormulaSanitizer.sanitizeCell("@HYPERLINK(\"http://evil\")")).isEqualTo("\"'@HYPERLINK(\"\"http://evil\"\")\"");
        assertThat(CsvFormulaSanitizer.sanitizeCell("Nguyễn Văn, \"An\"")).isEqualTo("\"Nguyễn Văn, \"\"An\"\"\"");
        assertThat(CsvFormulaSanitizer.sanitizeCell("Trần Thảo Nhi")).isEqualTo("Trần Thảo Nhi");
    }

    @Test
    void at15ExportsUtf8BomCsvWithSanitizedCells() {
        var row = new PublishedRow(
                10L, 1L, 100L, "N23DCCN180", "=cmd|'/C calc'!A0",
                Map.of(
                        CriterionCode.PROGRESS, new BigDecimal("8.00"),
                        CriterionCode.PRODUCT, new BigDecimal("9.00"),
                        CriterionCode.REPORT, new BigDecimal("8.50")),
                Map.of(
                        CriterionCode.PROGRESS, new BigDecimal("20"),
                        CriterionCode.PRODUCT, new BigDecimal("50"),
                        CriterionCode.REPORT, new BigDecimal("30")),
                new BigDecimal("8.65"),
                55L,
                Instant.parse("2026-12-30T02:00:00Z"));
        byte[] bytes = PublishedResultCsvExporter.exportUtf8WithBom(List.of(row));
        String content = new String(bytes, StandardCharsets.UTF_8);
        assertThat(content).startsWith("\uFEFFMaHoSo,MaLop,MaSinhVien,HoTen,");
        assertThat(content).contains("'=cmd|'/C calc'!A0");
        assertThat(content).contains("8.65");
    }
}
