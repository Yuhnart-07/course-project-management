package vn.edu.ptit.courseproject.academic;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

// Load only academic and the application infrastructure. Contract doubles belong to individual tests.
@Configuration(proxyBeanMethods = false)
@org.springframework.context.annotation.Profile("academic-isolated")
@EnableAutoConfiguration(exclude = org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class)
@ComponentScan(basePackages = {"vn.edu.ptit.courseproject.academic", "vn.edu.ptit.courseproject.shared",
        "vn.edu.ptit.courseproject.config"}, excludeFilters = @ComponentScan.Filter(type = FilterType.CUSTOM,
        classes = TypeExcludeFilter.class))
public class AcademicTestContext {}
