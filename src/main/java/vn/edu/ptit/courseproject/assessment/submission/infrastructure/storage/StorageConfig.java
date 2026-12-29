package vn.edu.ptit.courseproject.assessment.submission.infrastructure.storage;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class StorageConfig {
    @Bean
    @Lazy
    SubmissionPublication submissionPublication(LocalSubmissionStorage storage,
            org.springframework.jdbc.core.JdbcTemplate jdbc,
            org.springframework.transaction.PlatformTransactionManager manager) {
        return new SubmissionPublication(storage, jdbc, manager);
    }

    @Bean
    @Lazy
    LocalSubmissionStorage submissionStorage(@Value("${submission.storage-root}") String root) {
        if (root.isBlank()) throw new IllegalStateException("SUBMISSION_STORAGE_ROOT is required");
        return new LocalSubmissionStorage(Path.of(root));
    }

    @Bean
    @Profile("docker")
    ApplicationRunner verifyDockerStorage(LocalSubmissionStorage storage) {
        return args -> {};
    }
}
