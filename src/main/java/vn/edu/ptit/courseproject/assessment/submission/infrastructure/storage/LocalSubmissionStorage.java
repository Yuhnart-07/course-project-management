package vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage;

import java.io.*;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.*;
import java.util.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.edu.ptit.courseproject.shared.exception.*;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.SubmissionFormat.invalid;

public final class LocalSubmissionStorage {
    private static final Logger LOG = LoggerFactory.getLogger(LocalSubmissionStorage.class);
    private static final int LIMIT = 20 * 1024 * 1024;
    private final Path root;

    public record StoredFile(String storageKey, String originalFilename, String mediaType,
                             long sizeBytes, String checksumSha256) {}

    public final class StagedFile implements AutoCloseable {
        private final StoredFile metadata;
        private boolean closed;

        private StagedFile(StoredFile metadata) { this.metadata = metadata; }
        public StoredFile metadata() { return metadata; }

        @Override
        public void close() { discard(this); }
        private boolean ownedBy(LocalSubmissionStorage store) { return store == LocalSubmissionStorage.this; }
    }

    public LocalSubmissionStorage(Path directory) {
        try {
            if (!directory.isAbsolute() || directory.normalize().startsWith(Path.of("").toRealPath())
                    || directory.normalize().getParent() == null) throw failed();
            root = directory.normalize();
            Files.createDirectories(root);
            if (!root.equals(root.toRealPath()) || root.getParent() == null) throw failed();
            for (String name : List.of("temporary", "submissions")) {
                Path child = root.resolve(name);
                if (Files.notExists(child, NOFOLLOW_LINKS)) Files.createDirectory(child);
                directory(name);
            }
            Path probe = Files.createTempFile(directory("temporary"), "probe", ".tmp");
            try {
                Files.writeString(probe, "ok");
                Path link = directory("submissions").resolve(probe.getFileName());
                Files.createLink(link, probe);
                try {
                    if (!"ok".equals(Files.readString(link))) throw failed();
                } finally {
                    Files.delete(link);
                }
            } finally {
                Files.delete(probe);
            }
        } catch (IOException | UnsupportedOperationException ex) {
            throw failed();
        }
    }

    static ContractException failed() {
        return new ContractException(ErrorCode.FILE_STORAGE_FAILED);
    }

    private Path directory(String name) throws IOException {
        Path dir = root.resolve(name);
        if (!Files.isDirectory(dir, NOFOLLOW_LINKS) || !dir.toRealPath().equals(dir)) throw failed();
        return dir;
    }

    Path path(String key, String suffix) throws IOException {
        try {
            if (key == null || !UUID.fromString(key).toString().equals(key)) throw failed();
        } catch (IllegalArgumentException ex) {
            throw failed();
        }
        return directory(suffix.isEmpty() ? "submissions" : "temporary").resolve(key + suffix);
    }

    Path pathForPendingScan() {
        try {
            return directory("temporary");
        } catch (IOException failure) {
            throw failed();
        }
    }

    public StagedFile stage(InputStream source, String name) {
        return stage(source, name, null);
    }

    /** Caller owns the input. This store owns all partial output. */
    public StagedFile stage(InputStream source, String name, String declaredType) {
        String type = SubmissionFormat.mediaType(name, declaredType);
        String key = UUID.randomUUID().toString();
        boolean cleanupRequired = false;
        try {
            Path part = path(key, ".part");
            long size = 0;
            MessageDigest digest = sha256();
            try (var out = Files.newOutputStream(part, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                cleanupRequired = true;
                byte[] buffer = new byte[16384];
                for (int count; (count = source.read(buffer)) != -1;) {
                    size += count;
                    if (size > LIMIT) throw invalid();
                    digest.update(buffer, 0, count);
                    out.write(buffer, 0, count);
                }
            }
            if (size == 0) throw invalid();
            SubmissionFormat.verify(part, type);
            var metadata = new StoredFile(key, name, type, size, HexFormat.of().formatHex(digest.digest()));
            cleanupRequired = false;
            return new StagedFile(metadata);
        } catch (IOException ex) {
            throw failed();
        } finally {
            if (cleanupRequired) removePart(key);
        }
    }

    static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static boolean matches(Path file, String checksum) throws IOException {
        if (!Files.isRegularFile(file, NOFOLLOW_LINKS) || !file.toRealPath().equals(file)
                || Files.size(file) > LIMIT) return false;
        var digest = sha256();
        try (var input = new DigestInputStream(Files.newInputStream(file, NOFOLLOW_LINKS), digest)) {
            input.transferTo(OutputStream.nullOutputStream());
        }
        return HexFormat.of().formatHex(digest.digest()).equals(checksum);
    }

    /** Standalone publication only. For a database write use SubmissionPublication. */
    public StoredFile promote(StagedFile staged) {
        publish(staged);
        discard(staged);
        return staged.metadata;
    }

    void publish(StagedFile staged) {
        if (!staged.ownedBy(this) || staged.closed) throw failed();
        String key = staged.metadata.storageKey();
        try {
            Path part = path(key, ".part");
            if (!matches(part, staged.metadata.checksumSha256()) || Files.size(part) != staged.metadata.sizeBytes()) {
                throw failed();
            }
            // Atomic create-if-absent. A collision must never replace an existing submission.
            Files.createLink(path(key, ""), part);
        } catch (IOException ex) {
            throw failed();
        }
    }

    void transferOwnership(StagedFile staged) {
        if (!staged.ownedBy(this) || staged.closed) throw failed();
        staged.closed = true;
    }

    public void discard(StagedFile staged) {
        if (!staged.ownedBy(this) || staged.closed) return;
        staged.closed = true;
        removePart(staged.metadata.storageKey());
    }

    private void removePart(String key) {
        try {
            Files.deleteIfExists(path(key, ".part"));
        } catch (IOException | ContractException ex) {
            LOG.warn("Temporary file cleanup pending");
        }
    }

    public InputStream open(String key) {
        try {
            Path file = path(key, "");
            if (!Files.isRegularFile(file, NOFOLLOW_LINKS) || !file.toRealPath().equals(file)) throw failed();
            return Files.newInputStream(file, NOFOLLOW_LINKS);
        } catch (IOException ex) {
            throw failed();
        }
    }

    public void verify(String key, long size, String checksum) {
        try (InputStream input = openVerified(key, size, checksum)) {
            // The verified stream is needed only for downloads.
        } catch (IOException failure) {
            throw failed();
        }
    }

    public InputStream openVerified(String key, long size, String checksum) {
        try {
            Path file = path(key, "");
            if (size < 1 || size > LIMIT || !Files.isRegularFile(file, NOFOLLOW_LINKS)
                    || !file.toRealPath().equals(file)) {
                throw failed();
            }
            FileChannel channel = FileChannel.open(file, StandardOpenOption.READ, NOFOLLOW_LINKS);
            try {
                var digest = sha256();
                var input = Channels.newInputStream(channel);
                byte[] buffer = new byte[16384];
                long read = 0;
                for (int count; (count = input.read(buffer)) != -1;) {
                    read += count;
                    if (read > size) {
                        throw failed();
                    }
                    digest.update(buffer, 0, count);
                }
                if (read != size || !HexFormat.of().formatHex(digest.digest()).equals(checksum)) {
                    throw failed();
                }
                channel.position(0);
                return input;
            } catch (IOException | RuntimeException failure) {
                channel.close();
                throw failure;
            }
        } catch (IOException failure) {
            throw failed();
        }
    }
}
