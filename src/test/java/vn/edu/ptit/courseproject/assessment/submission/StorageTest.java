package vn.edu.ptit.courseproject.assessment.submission;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage;
import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.support.SubmissionFiles;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StorageTest {
    @TempDir Path root;
    LocalSubmissionStorage store;
    static final int LIMIT = 20 * 1024 * 1024;

    @BeforeEach
    void setup() {
        store = new LocalSubmissionStorage(root);
    }

    @Test void unicodeFilenameBoundaryAndZipMimeAliases() throws Exception {
        byte[] zip = SubmissionFiles.zip(1024, 1);
        for (String mime : Arrays.asList(null, "application/octet-stream", "application/x-zip-compressed")) {
            String name = "😀".repeat(251) + ".zip";
            try (var staged = store.stage(new ByteArrayInputStream(zip), name, mime)) {
                assertThat(staged.metadata().originalFilename()).isEqualTo(name);
            }
            invalid(zip, "x" + name, mime);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"pdf", "zip"})
    void exactLimitsAndMetadata(String type) throws Exception {
        for (int size : new int[]{LIMIT - 1, LIMIT, LIMIT + 1}) {
            byte[] data = type.equals("pdf") ? SubmissionFiles.pdf(size) : SubmissionFiles.zip(size, 1);
            assertThat(data.length).isEqualTo(size);
            String name = "Đồ án." + type;
            if (size > LIMIT) {
                invalid(data, name, null);
                continue;
            }
            try (var staged = store.stage(new ByteArrayInputStream(data), name)) {
                var file = store.promote(staged);
                assertThat(file.originalFilename()).isEqualTo(name);
                assertThat(file.sizeBytes()).isEqualTo(size);
                assertThat(file.mediaType()).isEqualTo("application/" + type);
                assertThat(file.checksumSha256()).isEqualTo(HexFormat.of().formatHex(
                        MessageDigest.getInstance("SHA-256").digest(data)));
                try (var stream = store.open(file.storageKey())) {
                    assertThat(Arrays.equals(data, stream.readAllBytes())).isTrue();
                }
            }
        }
        assertThat(root.resolve("temporary")).isEmptyDirectory();
        try (var files = Files.list(root.resolve("submissions"))) {
            assertThat(files.count()).isEqualTo(2);
        }
    }

    void invalid(byte[] data, String name, String mime) {
        var ex = assertThrows(ContractException.class, () -> store.stage(new ByteArrayInputStream(data), name, mime));
        assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED);
        assertThat(root.resolve("temporary")).isEmptyDirectory();
    }

    @Test
    void checksStructureAndDeclaredType() throws Exception {
        byte[] zip = SubmissionFiles.zip(500, 1);
        invalid(zip, "a.pdf", null);
        invalid(zip, "a.zip", "application/pdf");
        invalid(new byte[0], "a.pdf", null);
        invalid("%PDF-1.7\n%%EOF".getBytes(), "a.pdf", null);
        invalid(new byte[]{80,75,3,4}, "a.zip", null);
        invalid(Arrays.copyOf(zip, 250), "a.zip", null);
        invalid(Arrays.copyOf(SubmissionFiles.pdf(2048), 300), "a.pdf", null);
        for (String name : List.of("../a.zip","C:\\a.zip","a.zip.exe","a".repeat(252)+".zip")) {
            invalid(zip, name, null);
        }
        try (var file = store.stage(new ByteArrayInputStream(zip), "a".repeat(251)+".ZIP", "application/octet-stream")) {
            store.discard(file);
            store.discard(file);
        }
        assertThat(root.resolve("temporary")).isEmptyDirectory();
    }

    @Test
    void collisionNeverOverwritesAndCannotOpenForeignPaths() throws Exception {
        try (var staged = store.stage(new ByteArrayInputStream(SubmissionFiles.zip(500,1)), "a.zip")) {
            Path old = root.resolve("submissions").resolve(staged.metadata().storageKey());
            Files.writeString(old, "old");
            assertThrows(ContractException.class, () -> store.promote(staged));
            assertThat(Files.readString(old)).isEqualTo("old");
        }
        for (String key : List.of("../x", root.toString(), UUID.randomUUID().toString())) {
            assertThrows(ContractException.class, () -> store.open(key));
        }
        assertThat(root.resolve("temporary")).isEmptyDirectory();
    }

    @Test
    void streamFailureAndUnavailableDirectoryLeaveNoPartialUpload() throws Exception {
        var interrupted = new InputStream() {
            int remaining = 50;
            public int read() throws IOException {
                if (--remaining < 0) throw new IOException("PRIVATE-MARKER");
                return 0;
            }
        };
        var error = assertThrows(ContractException.class, () -> store.stage(interrupted,"a.zip"));
        assertThat(error.code()).isEqualTo(ErrorCode.FILE_STORAGE_FAILED);
        assertThat(root.resolve("temporary")).isEmptyDirectory();
        Files.delete(root.resolve("temporary"));
        Files.createFile(root.resolve("temporary"));
        assertThrows(ContractException.class, () -> store.stage(InputStream.nullInputStream(),"a.zip"));
    }

    @Test
    void sameLengthReplacementCannotBePublishedWithOldChecksum() throws Exception {
        try (var staged = store.stage(new ByteArrayInputStream(SubmissionFiles.zip(500, 1)), "a.zip")) {
            Path part = root.resolve("temporary").resolve(staged.metadata().storageKey() + ".part");
            Files.write(part, SubmissionFiles.zip(500, 2));
            assertThrows(ContractException.class, () -> store.promote(staged));
        }
        assertThat(root.resolve("submissions")).isEmptyDirectory();
    }

    @Test
    void noRelativeOrPublicRoot() {
        assertThrows(ContractException.class, () -> new LocalSubmissionStorage(Path.of("relative")));
        assertThrows(ContractException.class, () -> new LocalSubmissionStorage(
                Path.of("src/main/resources/static").toAbsolutePath()));
    }
}
