package vn.edu.ptit.courseproject.academic.authentication.presentation;

import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;

@NullMarked
@Configuration
@Conditional(AcademicDatabaseCondition.class)
public class AcademicWebConfig implements WebMvcConfigurer {
    private final AcademicPreAuthInterceptor preAuthInterceptor;

    public AcademicWebConfig(AcademicPreAuthInterceptor preAuthInterceptor) {
        this.preAuthInterceptor = Objects.requireNonNull(preAuthInterceptor, "preAuthInterceptor");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(preAuthInterceptor)
                .addPathPatterns(
                        "/admin/**",
                        "/classes/*/lifecycle", "/classes/*/lifecycle/**",
                        "/classes/*/rubric", "/classes/*/rubric/**",
                        "/profile", "/change-password",
                        "/dashboard",
                        "/dashboard/**",
                        "/lookup/**",
                        "/reports/**");
    }
}
