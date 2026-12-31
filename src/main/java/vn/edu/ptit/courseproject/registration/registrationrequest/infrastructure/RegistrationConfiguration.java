package vn.edu.ptit.courseproject.registration.registrationrequest.infrastructure;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DeferredImportSelector;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.type.AnnotationMetadata;

/**
 * Đăng ký các provider công khai của Module 2 ({@code registration}) sau khi các hợp đồng M3 đã sẵn sàng
 * nhờ {@link DeferredImportSelector}. Không dùng {@code @Primary} và giữ nguyên {@code DevStubConfiguration}.
 * Có thể tắt trong kiểm thử độc lập cũ bằng {@code courseproject.integration.registration-providers.enabled=false}.
 */
@Configuration(proxyBeanMethods = false)
@Import(RegistrationConfiguration.DeferredRegistration.class)
public class RegistrationConfiguration {

    @Order(Ordered.HIGHEST_PRECEDENCE + 100)
    static final class DeferredRegistration implements DeferredImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata importingClassMetadata) {
            return new String[]{RegistrationProviderBeans.class.getName()};
        }
    }
}
