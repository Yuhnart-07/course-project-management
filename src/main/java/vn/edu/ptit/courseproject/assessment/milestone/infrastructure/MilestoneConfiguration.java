package vn.edu.ptit.courseproject.assessment.milestone.infrastructure;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DeferredImportSelector;
import org.springframework.context.annotation.Import;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.core.type.AnnotationMetadata;

/**
 * Đăng ký bean của Sub-module milestone sau khi các cấu hình M2/M3 (bao gồm @TestConfiguration)
 * đã được nạp nhờ DeferredImportSelector. Không dùng @Primary và giữ nguyên DevStubConfiguration.
 */
@Configuration(proxyBeanMethods = false)
@Import(MilestoneConfiguration.DeferredRegistration.class)
public class MilestoneConfiguration {

    public static final class RegisteredViaBeansOnly implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return false;
        }
    }

    static final class DeferredRegistration implements DeferredImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata importingClassMetadata) {
            return new String[]{MilestoneProviderBeans.class.getName()};
        }
    }
}
