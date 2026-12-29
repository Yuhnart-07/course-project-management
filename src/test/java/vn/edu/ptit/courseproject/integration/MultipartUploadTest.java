package vn.edu.ptit.courseproject.integration;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.multipart.MultipartFile;

import vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage.LocalSubmissionStorage;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import vn.edu.ptit.courseproject.support.security.TestSessions;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
        "server.address=127.0.0.1"})
@Import({MultipartUploadTest.Probe.class, MultipartUploadTest.SessionFilter.class})
@ActiveProfiles("test")
class MultipartUploadTest {
    @TempDir static Path root;
    @LocalServerPort int port;
    @Autowired Probe probe;
    final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
    String token;

    @DynamicPropertySource
    static void directories(DynamicPropertyRegistry properties) {
        properties.add("submission.storage-root", () -> root.resolve("store").toString());
        properties.add("spring.servlet.multipart.location", () -> root.resolve("http").toString());
    }

    @Order(-150)
    static class SessionFilter extends OncePerRequestFilter {
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws IOException, ServletException {
            if ("/session".equals(request.getRequestURI())) {
                request.getSession().setAttribute("SPRING_SECURITY_CONTEXT", TestSessions.forUser(1L));
            }
            chain.doFilter(request, response);
        }
    }

    @RestController
    static class Probe {
        final LocalSubmissionStorage store;
        final CurrentUser current;
        final AtomicInteger writes = new AtomicInteger();

        Probe(LocalSubmissionStorage store, CurrentUser current) {
            this.store = store;
            this.current = current;
        }

        @GetMapping("/session")
        String token(CsrfToken csrf, HttpSession session) {
            assertThat(session.getMaxInactiveInterval()).isEqualTo(1800);
            return csrf.getToken();
        }

        @GetMapping("/servlet-failure")
        void servlet(HttpServletResponse response) throws IOException {
            response.sendError(404, "PRIVATE-MARKER");
        }

        @PostMapping("/upload")
        String upload(@RequestParam MultipartFile file) throws IOException {
            current.requireUserId();
            try (var input = file.getInputStream();
                 var staged = store.stage(input, file.getOriginalFilename(), file.getContentType())) {
                var metadata = store.promote(staged);
                writes.incrementAndGet();
                return metadata.storageKey();
            }
        }
    }

    URI uri(String path) { return URI.create("http://127.0.0.1:" + port + path); }

    @BeforeEach
    void session() throws Exception {
        Files.createDirectories(root.resolve("http"));
        var result = client.send(HttpRequest.newBuilder(uri("/session")).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(result.statusCode()).isEqualTo(200);
        token = result.body();
    }

    HttpResponse<String> send(int size, int textSize, boolean csrf) throws Exception {
        String boundary = "----boundary06";
        String form = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"description\"\r\n\r\n"
                + "d".repeat(textSize) + "\r\n--" + boundary
                + "\r\nContent-Disposition: form-data; name=\"repositoryUrl\"\r\n\r\nhttps://example.org/"
                + "a".repeat(2028) + "\r\n--" + boundary
                + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + "b".repeat(251)
                + ".zip\"\r\nContent-Type: application/zip\r\n\r\n";
        var request = HttpRequest.newBuilder(uri("/upload"))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary);
        if (csrf) request.header("X-CSRF-TOKEN", token);
        var body = HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(form),
                HttpRequest.BodyPublishers.ofByteArray(SubmissionFiles.zip(size, 1)),
                HttpRequest.BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"));
        return client.send(request.POST(body).build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    @Test
    void exactLimitAndPrivateStorage() throws Exception {
        int before = probe.writes.get();
        var result = send(20971520, 5000, true);
        assertThat(result.statusCode()).isEqualTo(200);
        assertThat(probe.writes.get()).isEqualTo(before + 1);
        assertThat(Files.size(root.resolve("store/submissions").resolve(result.body()))).isEqualTo(20971520);
        var denied = client.send(HttpRequest.newBuilder(uri("/submissions/" + result.body())).build(),
                HttpResponse.BodyHandlers.discarding());
        assertThat(denied.statusCode()).isEqualTo(404);
    }

    @Test
    void fileAndEnvelopeLimitsAreDistinctFromCsrf() throws Exception {
        int before = probe.writes.get();
        assertThat(send(500, 10, false).statusCode()).isEqualTo(403);
        assertThat(send(20971521, 5000, true).statusCode()).isEqualTo(413);
        assertThat(send(20971520, 1100000, true).statusCode()).isEqualTo(413);
        assertThat(probe.writes.get()).isEqualTo(before);
    }

    @Test
    void internalErrorDispatchPreservesStatus() throws Exception {
        var result = client.send(HttpRequest.newBuilder(uri("/servlet-failure")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(result.statusCode()).isEqualTo(404);
        assertThat(result.body()).contains("Không tìm thấy").doesNotContain("PRIVATE-MARKER");
    }

    @AfterEach
    void noTemporaryFiles() {
        assertThat(root.resolve("http")).isEmptyDirectory();
        assertThat(root.resolve("store/temporary")).isEmptyDirectory();
    }
}
