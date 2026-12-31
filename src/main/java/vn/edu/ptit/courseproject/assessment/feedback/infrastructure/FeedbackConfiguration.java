package vn.edu.ptit.courseproject.assessment.feedback.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DeferredImportSelector;
import org.springframework.context.annotation.Import;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.core.type.AnnotationMetadata;

/**
 * Đăng ký bean của Sub-module feedback sau khi các cấu hình M2/M3 và M1 (milestone, submission)
 * được nạp nhờ DeferredImportSelector. Không dùng @Primary và giữ nguyên DevStubConfiguration.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(FeedbackConfiguration.DeferredRegistration.class)
public class FeedbackConfiguration {

    public static final class RegisteredViaBeansOnly implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return false;
        }
    }

    static final class DeferredRegistration implements DeferredImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata metadata) {
            return new String[]{FeedbackProviderBeans.class.getName()};
        }
    }
}
