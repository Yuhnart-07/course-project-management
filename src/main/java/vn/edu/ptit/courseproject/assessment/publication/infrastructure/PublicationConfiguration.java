package vn.edu.ptit.courseproject.assessment.publication.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DeferredImportSelector;
import org.springframework.context.annotation.Import;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.core.type.AnnotationMetadata;

/**
 * Đăng ký bean của Sub-module {@code publication} sau khi các hợp đồng M2/M3 và M1 được nạp.
 * Không dùng {@code @Primary} và giữ nguyên {@code DevStubConfiguration}.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(PublicationConfiguration.DeferredRegistration.class)
public class PublicationConfiguration {

    public static final class RegisteredViaBeansOnly implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return false;
        }
    }

    static final class DeferredRegistration implements DeferredImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata metadata) {
            return new String[]{PublicationProviderBeans.class.getName()};
        }
    }
}
