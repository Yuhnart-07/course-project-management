package vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.zip.ZipFile;

import org.apache.pdfbox.io.RandomAccessReadBufferedFile;
import org.apache.pdfbox.pdfparser.PDFParser;

import vn.edu.ptit.courseproject.shared.exception.*;

final class SubmissionFormat {
    private SubmissionFormat() {}

    static ContractException invalid() {
        return new ContractException(ErrorCode.VALIDATION_FAILED);
    }

    static String mediaType(String name, String declared) {
        if (name == null || name.codePointCount(0, name.length()) > 255 || name.contains("/")
                || name.contains("\\") || name.contains(":") || name.chars().anyMatch(Character::isISOControl)) {
            throw invalid();
        }
        String type = switch (name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT)) {
            case "pdf" -> "application/pdf";
            case "zip" -> "application/zip";
            default -> throw invalid();
        };
        if (name.lastIndexOf('.') < 1) throw invalid();
        if (declared != null && !declared.isBlank()) {
            String mime = declared.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
            if (!mime.equals(type) && !mime.equals("application/octet-stream")
                    && !(type.equals("application/zip") && mime.equals("application/x-zip-compressed"))) {
                throw invalid();
            }
        }
        return type;
    }

    static void verify(Path path, String type) {
        try {
            if (type.equals("application/pdf")) {
                try (var source = new RandomAccessReadBufferedFile(path.toFile());
                     var pdf = new PDFParser(source).parse(false)) {
                    pdf.getDocumentCatalog().getPages();
                }
            } else {
                // Read central directory and local headers without expanding the archive.
                try (var zip = new ZipFile(path.toFile())) {
                    var entries = zip.entries();
                    while (entries.hasMoreElements()) {
                        var entry = entries.nextElement();
                        try (var input = zip.getInputStream(entry)) {
                            if (input == null || (entry.getSize() > 0 && input.read() < 0)) throw invalid();
                        }
                    }
                }
            }
        } catch (IOException | IllegalArgumentException ex) {
            throw invalid();
        }
    }
}
