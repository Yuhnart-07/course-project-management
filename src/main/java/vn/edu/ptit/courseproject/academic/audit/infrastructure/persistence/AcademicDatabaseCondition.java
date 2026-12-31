package vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence;

import org.jspecify.annotations.NullMarked;
import org.springframework.boot.context.properties.bind.Binder;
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
        if (excluded.contains("DataSourceAutoConfiguration")) {
            return false;
        }
        String[] excludedList = Binder.get(context.getEnvironment())
                .bind("spring.autoconfigure.exclude", String[].class)
                .orElse(new String[0]);
        for (String item : excludedList) {
            if (item != null && item.contains("DataSourceAutoConfiguration")) {
                return false;
            }
        }
        return true;
    }
}
