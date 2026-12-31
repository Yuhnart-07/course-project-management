package vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence;

import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * Kích hoạt các bean truy cập PostgreSQL của module academic chỉ khi vừa có {@code spring.datasource.url}
 * vừa không tắt {@code DataSourceAutoConfiguration} (ví dụ trong {@code DockerStorageStartupTest}).
 */
@NullMarked
public final class AcademicDatabaseCondition implements Condition {
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String url = context.getEnvironment().getProperty("spring.datasource.url");
        if (url == null || url.isBlank()) {
            return false;
        }
        String excluded = context.getEnvironment().getProperty("spring.autoconfigure.exclude", "");
        return !excluded.contains("DataSourceAutoConfiguration");
    }
}
