package vn.edu.ptit.courseproject.assessment.publication.application;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Sinh dấu vân tay SHA-256 phân định độ dài cho RETURN_GRADE và PUBLISH_GRADE. */
public final class PublicationFingerprint {

    private PublicationFingerprint() {
    }

    public static String forReturn(Long projectId, Long finalizationId, String normalizedReason) {
        return hash("RETURN_GRADE", projectId.toString(), finalizationId.toString(), normalizedReason);
    }

    public static String forPublish(Long projectId, Long finalizationId, Long assignmentId) {
        return hash("PUBLISH_GRADE", projectId.toString(), finalizationId.toString(), assignmentId.toString());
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
