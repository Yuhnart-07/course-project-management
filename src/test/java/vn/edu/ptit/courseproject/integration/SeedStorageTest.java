package vn.edu.ptit.courseproject.integration;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import vn.edu.ptit.courseproject.support.seed.*;
import static org.junit.jupiter.api.Assertions.*;

class SeedStorageTest {
    @TempDir Path root;

    @Test void passwordBoundaries() {
        for (int n : List.of(10,72))
            assertDoesNotThrow(()->new SeedSettings(root,Instant.EPOCH,"á".repeat(n/2)));
        for (int n : List.of(9,73))
            assertThrows(IllegalArgumentException.class,()->new SeedSettings(root,Instant.EPOCH,"á".repeat(n/2)+"x"));
    }

    @Test void verifiesManifestAndUniqueKeys() throws Exception {
        var plan=SeedPlan.load();
        assertEquals(13,plan.scripts().size());
        assertEquals(14,plan.files().stream().filter(f->f.mime().equals("application/pdf")).count());
        assertEquals(26,plan.files().stream().map(f->UUID.fromString(f.key())).distinct().count());
        assertThrows(IllegalArgumentException.class,()->new SeedSettings(Path.of("relative"),Instant.EPOCH,"test-password"));
    }
}
