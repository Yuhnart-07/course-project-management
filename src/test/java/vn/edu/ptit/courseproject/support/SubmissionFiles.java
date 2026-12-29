package vn.edu.ptit.courseproject.support;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.*;

import org.apache.pdfbox.pdmodel.*;

public final class SubmissionFiles {
    private SubmissionFiles() {}

    public static byte[] pdf(int bytes) throws IOException {
        var out = new ByteArrayOutputStream();
        try (var document = new PDDocument()) {
            document.addPage(new PDPage());
            document.save(out);
        }
        byte[] original = out.toByteArray();
        int eof = new String(original, StandardCharsets.ISO_8859_1).lastIndexOf("startxref");
        byte[] padded = Arrays.copyOf(original, bytes);
        int offset = bytes - original.length + eof;
        Arrays.fill(padded, eof, offset, (byte) ' ');
        padded[offset - 1] = '\n';
        System.arraycopy(original, eof, padded, offset, original.length - eof);
        return padded;
    }

    public static byte[] zip(int bytes, int marker) throws IOException {
        var out = new ByteArrayOutputStream();
        byte[] data = new byte[bytes - 100]; // 30 + 46 + 22 + two single-byte names
        data[0] = (byte) marker;
        var crc = new CRC32();
        crc.update(data);
        try (var zip = new ZipOutputStream(out)) {
            var entry = new ZipEntry("a");
            entry.setTime(1700000000000L);
            entry.setMethod(ZipEntry.STORED);
            entry.setSize(data.length);
            entry.setCrc(crc.getValue());
            zip.putNextEntry(entry);
            zip.write(data);
        }
        return out.toByteArray();
    }
}
