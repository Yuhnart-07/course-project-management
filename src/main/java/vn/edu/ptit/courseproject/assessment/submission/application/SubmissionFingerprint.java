package vn.edu.ptit.courseproject.assessment.submission.application;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import vn.edu.ptit.courseproject.assessment.submission.application.dto.SubmissionInput;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

final class SubmissionFingerprint {
    private SubmissionFingerprint() {}

    static String of(SubmissionInput input, String fileChecksum) {
        var digest = sha256();
        if (input.requestKey().startsWith("v2.")) {
            digest.update(ByteBuffer.allocate(Long.BYTES).putLong(input.expectedAssignmentId()).array());
        }
        for (String field : new String[]{input.projectId().toString(), input.milestoneId().toString(),
                input.milestoneType().name(), input.projectVersion().toString(), input.milestoneVersion().toString(),
                input.description(), input.repositoryUrl(), input.originalFilename(), fileChecksum}) {
            byte[] bytes = field == null ? null : field.getBytes(StandardCharsets.UTF_8);
            digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes == null ? -1 : bytes.length).array());
            if (bytes != null) {
                digest.update(bytes);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    static String checksum(InputStream input) throws IOException {
        var digest = sha256();
        byte[] buffer = new byte[16384];
        long size = 0;
        for (int count; (count = input.read(buffer)) != -1;) {
            size += count;
            if (size > 20_971_520) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
            digest.update(buffer, 0, count);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
