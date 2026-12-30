package vn.edu.ptit.courseproject.assessment.grading.application;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Sinh dấu vân tay SHA-256 phân định độ dài cho BEGIN_GRADING và FINALIZE_GRADE. */
public final class GradingFingerprint {

    private GradingFingerprint() {
    }

    public static String hashStart(Long projectId, Long assignmentId, Integer expectedProjectVersion) {
        return hash("BEGIN_GRADING", projectId.toString(), assignmentId.toString(),
                expectedProjectVersion.toString());
    }

    public static String hashFinalize(Long projectId, Long assignmentId,
                                      Integer expectedProjectVersion, Integer expectedSheetVersion) {
        return hash("FINALIZE_GRADE", projectId.toString(), assignmentId.toString(),
                expectedProjectVersion.toString(), expectedSheetVersion.toString());
    }

    private static String hash(String... fields) {
        MessageDigest digest = sha256();
        for (String field : fields) {
            byte[] bytes = field == null ? null : field.getBytes(StandardCharsets.UTF_8);
            digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes == null ? -1 : bytes.length).array());
            if (bytes != null) {
                digest.update(bytes);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
