package vn.edu.ptit.courseproject.support.seed;

import java.io.*;
import java.util.*;
import java.security.*;
import java.util.zip.ZipInputStream;
import org.apache.pdfbox.pdfparser.PDFParser;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

public record SeedPlan(String version, List<String> scripts, List<Sample> files) {
    public record Sample(int course, int team, String kind, int rev, String key, String name,
                         String mime, int size, String sha) {
        byte[] verified() throws IOException {
            check(UUID.fromString(key).toString().equals(key) && name.matches("[A-Za-z0-9-]+[.](pdf|zip)"));
            byte[] data = read("files/" + name);
            check(size > 0 && size <= 20971520 && data.length == size && hash(data).equals(sha));
            if (name.endsWith(".pdf")) {
                check(mime.equals("application/pdf"));
                try (var input = new RandomAccessReadBuffer(data); var pdf = new PDFParser(input).parse(false)) {
                    check(pdf.getNumberOfPages() > 0);
                }
            } else {
                check(mime.equals("application/zip"));
                try (var zip = new ZipInputStream(new ByteArrayInputStream(data))) {
                    check(zip.getNextEntry()!=null && zip.read()>=0);
                }
            }
            return data;
        }
    }

    static void check(boolean ok) {
        if (!ok) throw new IllegalStateException("Seed data or storage mismatch. Verify the database and file set.");
    }

    static byte[] read(String file) throws IOException {
        return new ClassPathResource("db/seed/" + file).getContentAsByteArray();
    }

    static String hash(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public static SeedPlan load() throws IOException {
        var plan = new JsonMapper().readValue(read("manifest.json"), SeedPlan.class);
        check(plan.scripts.equals(List.of(
                "01_accounts.sql",
                "02_semesters_and_courses.sql",
                "03_classes_and_lecturers.sql",
                "04_students_and_enrollments.sql",
                "05_rubric_criteria.sql",
                "06_groups_and_invitations.sql",
                "07_topics_and_registrations.sql",
                "08_supervisor_assignments.sql",
                "09_milestones.sql",
                "10_submissions_and_feedbacks.sql",
                "11_grades_and_publications.sql",
                "12_business_exceptions.sql",
                "13_audit_logs.sql")));
        for (String script : plan.scripts) check(read(script).length > 0);
        check(plan.files.size()==26 && plan.files.stream().map(Sample::key).distinct().count()==26);
        for (Sample f : plan.files) f.verified();
        return plan;
    }
}
