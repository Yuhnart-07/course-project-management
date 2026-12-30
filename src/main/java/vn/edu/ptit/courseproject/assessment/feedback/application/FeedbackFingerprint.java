package vn.edu.ptit.courseproject.assessment.feedback.application;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Sinh dấu vân tay SHA-256 phân định theo độ dài để chống gửi lặp cho thao tác ghi phản hồi (BM10).
 */
public final class FeedbackFingerprint {

    private FeedbackFingerprint() {
    }

    public static String hash(Long projectId, Long submissionId, Long assignmentId, String normalizedContent) {
        MessageDigest digest = sha256();
        for (String field : new String[]{
                projectId.toString(),
                submissionId.toString(),
                assignmentId.toString(),
                normalizedContent
        }) {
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
