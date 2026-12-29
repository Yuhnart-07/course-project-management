package vn.edu.ptit.courseproject.support.fixtures;

import java.io.IOException;
import java.nio.file.*;

public final class UiEvidence {
    private UiEvidence() {}

    public static void write(String key, String html) throws IOException {
        Files.createDirectories(Path.of("target/ui-08"));
        // MockMvc obtains real CSRF tokens. Browser evidence only needs the form structure.
        String sanitized = html.replaceAll("<input\\b(?=[^>]*\\bname=\"_csrf\")[^>]*>", "");
        Files.writeString(Path.of("target/ui-08",key+".html"),sanitized);
    }
}
