package vn.edu.ptit.courseproject.assessment.submission.presentation;

import java.io.IOException;
import java.net.*;
import java.net.http.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.edu.ptit.courseproject.assessment.submission.support.SubmissionTestSupport;
import vn.edu.ptit.courseproject.support.SubmissionFiles;
import vn.edu.ptit.courseproject.support.security.TestSessions;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.ptit.courseproject.assessment.milestone.support.MilestoneTestSupport.*;

@SpringBootTest(classes = vn.edu.ptit.courseproject.assessment.AssessmentTestContext.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"DEMO_SEED=false", "server.address=127.0.0.1",
                "courseproject.integration.registration-providers.enabled=false"})
@Import({SubmissionHttpIntegrationTest.SessionSupport.class, SubmissionTestSupport.Dependencies.class})
class SubmissionHttpIntegrationTest extends SubmissionTestSupport {
    @LocalServerPort int port;

    @Test void browserReplaysLostReceiptAndRendersAtAllBreakpoints(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws Exception {
        var file = directory.resolve("browser.zip");
        java.nio.file.Files.write(file, SubmissionFiles.zip(1024, 9));
        var process = new ProcessBuilder("node", "src/test/resources/assessment/submission/browser.mjs",
                "http://127.0.0.1:" + port, Long.toString(PROJECT_A_ID), file.toString())
                .redirectErrorStream(true).redirectOutput(new java.io.File("target/submission-browser.log")).start();
        try {
            assertThat(process.waitFor(90, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            assertThat(process.exitValue()).as("see target/submission-browser.log").isZero();
            assertThat(rows("submissions")).isOne();
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    @Test void writesExactFileLimitThroughServletAndRejectsAnExtraByte() throws Exception {
        var client = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
        var login = client.send(HttpRequest.newBuilder(uri("/test-submission-session")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(post(client, login.body(), 20_971_521).statusCode()).isEqualTo(413);
        assertThat(rows("submissions")).isZero();
        assertThat(post(client, login.body(), 20_971_520).statusCode()).isEqualTo(200);
        assertThat(rows("submissions")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select size_bytes from submissions", Long.class)).isEqualTo(20_971_520L);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {22_020_095, 22_020_096, 22_020_097})
    void enforcesExactMultipartRequestLimit(int length) throws Exception {
        var client = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
        var login = client.send(HttpRequest.newBuilder(uri("/test-submission-session")).build(),
                HttpResponse.BodyHandlers.ofString());
        var response = post(client, login.body(), 20_971_520, length);
        boolean accepted = length <= 22_020_096;
        assertThat(response.statusCode()).isEqualTo(accepted ? 200 : 413);
        assertThat(rows("submissions")).isEqualTo(accepted ? 1 : 0);
    }

    private HttpResponse<String> post(HttpClient client, String token, int size) throws Exception {
        return post(client, token, size, 0);
    }

    private HttpResponse<String> post(HttpClient client, String token, int size, int targetLength) throws Exception {
        String boundary = "----submission-boundary";
        StringBuilder form = new StringBuilder();
        for (var field : java.util.Map.of("milestoneId", progressId.toString(), "milestoneVersion", "0",
                "projectVersion", "1", "milestoneType", "PROGRESS", "expectedAssignmentId", "400", "requestKey", "v2." + java.util.UUID.randomUUID()).entrySet()) {
            form.append("--").append(boundary).append("\r\nContent-Disposition: form-data; name=\"")
                    .append(field.getKey()).append("\"\r\n\r\n").append(field.getValue()).append("\r\n");
        }
        form.append("--").append(boundary).append("\r\nContent-Disposition: form-data; name=\"file\"; filename=\"file.zip\"")
                .append("\r\nContent-Type: application/zip\r\n\r\n");
        var body = HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(form.toString()),
                HttpRequest.BodyPublishers.ofByteArray(SubmissionFiles.zip(size, 5)),
                HttpRequest.BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"));
        if (targetLength > 0) {
            // MIME epilogue counts towards the HTTP body length and leaves the file intact.
            body = HttpRequest.BodyPublishers.concat(body, HttpRequest.BodyPublishers.ofByteArray(
                    new byte[Math.toIntExact(targetLength - body.contentLength())]));
            assertThat(body.contentLength()).isEqualTo(targetLength);
        }
        return client.send(HttpRequest.newBuilder(uri("/projects/" + PROJECT_A_ID + "/submissions"))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("X-CSRF-TOKEN", token).POST(body).build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) { return URI.create("http://127.0.0.1:" + port + path); }

    @TestConfiguration(proxyBeanMethods = false)
    static class SessionSupport {
        @Bean TestSessionFilter testSessionFilter() { return new TestSessionFilter(); }
        @Bean TestSessionEndpoint testSessionEndpoint() { return new TestSessionEndpoint(); }
    }

    @Order(-150)
    static class TestSessionFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws IOException, ServletException {
            if ("/test-submission-session".equals(request.getRequestURI())) {
                request.getSession().setAttribute("SPRING_SECURITY_CONTEXT", TestSessions.forUser(SV1_ID));
            }
            chain.doFilter(request, response);
        }
    }

    @RestController
    @org.springframework.boot.test.context.TestComponent
    static class TestSessionEndpoint {
        @GetMapping("/test-submission-session")
        String token(CsrfToken csrf) { return csrf.getToken(); }
    }
}
