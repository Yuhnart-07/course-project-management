package vn.edu.ptit.courseproject.support.seed;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static vn.edu.ptit.courseproject.support.seed.SeedPlan.check;

final class SeedFileStore {
    private final Path dir, temp, pending, receipt;
    private final List<SeedPlan.Sample> files;
    private final String stamp;

    SeedFileStore(SeedSettings settings, SeedPlan plan) throws IOException {
        Path base = settings.root().normalize();
        dir = base.resolve("submissions");
        temp = base.resolve("temporary");
        for (Path d : List.of(base, dir, temp)) {
            Files.createDirectories(d);
            check(d.equals(d.toRealPath()) && Files.isDirectory(d, NOFOLLOW_LINKS));
        }
        pending = temp.resolve("seed.pending");
        receipt = base.resolve("seed.receipt");
        files = plan.files();
        stamp = plan.version()+" "+settings.time()+" "+SeedPlan.hash(SeedPlan.read("manifest.json"));
    }

    private static boolean exists(Path path) throws IOException {
        if (Files.notExists(path, NOFOLLOW_LINKS)) return false;
        check(Files.isRegularFile(path, NOFOLLOW_LINKS) && path.equals(path.toRealPath()));
        return true;
    }

    void begin(String xid, String database) throws IOException {
        try (var contents = Files.list(dir); var staging = Files.list(temp)) {
            check(contents.findAny().isEmpty() && staging.findAny().isEmpty() && !exists(receipt));
        }
        Files.writeString(pending, stamp+" "+xid+" "+database, StandardOpenOption.CREATE_NEW);
        for (var f : files) {
            var part = temp.resolve(f.key()+".seed");
            Files.write(part, f.verified(), StandardOpenOption.CREATE_NEW);
            Files.createLink(dir.resolve(f.key()), part);
        }
        verify();
    }

    void verify() throws IOException {
        for (var f : files) {
            Path dest = dir.resolve(f.key());
            check(exists(dest) && Files.size(dest)==f.size() && SeedPlan.hash(Files.readAllBytes(dest)).equals(f.sha()));
        }
    }

    void recordSnapshot(String digest) throws IOException {
        Files.writeString(pending, " "+digest, StandardOpenOption.APPEND);
    }

    String pendingXid(String database) throws IOException {
        if (!exists(pending)) return null;
        String data = Files.readString(pending);
        check(data.startsWith(stamp+" "));
        String[] evidence = data.substring(stamp.length()+1).split(" ");
        check(evidence.length>=2 && database.equals(evidence[1]));
        return evidence[0];
    }

    void finish(String digest) throws IOException {
        boolean unfinished = exists(pending);
        Path record = unfinished ? pending : receipt;
        check(exists(record));
        String saved = Files.readString(record);
        check(saved.startsWith(stamp+" ") && saved.endsWith(" "+digest));
        verify();
        if (unfinished) {
            for (var f : files) {
                Path part = temp.resolve(f.key()+".seed");
                if (exists(part)) {
                    check(Files.isSameFile(part,dir.resolve(f.key())));
                    Files.delete(part);
                }
            }
            Files.move(pending, receipt);
        }
    }

    void rollback() throws IOException {
        for (var f : files) {
            Path part = temp.resolve(f.key()+".seed"), dest = dir.resolve(f.key());
            if (exists(dest)) {
                check(exists(part) && Files.isSameFile(part,dest) && Files.size(dest)==f.size()
                        && SeedPlan.hash(Files.readAllBytes(dest)).equals(f.sha()));
                Files.delete(dest);
            }
            if (exists(part)) {
                check(Files.size(part)==f.size() && SeedPlan.hash(Files.readAllBytes(part)).equals(f.sha()));
                Files.delete(part);
            }
        }
        Files.delete(pending);
    }
}
