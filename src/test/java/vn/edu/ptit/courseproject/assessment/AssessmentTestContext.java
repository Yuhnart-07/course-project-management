package vn.edu.ptit.courseproject.assessment;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("assessment-isolated")
@EnableAutoConfiguration(exclude = org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class)
@ComponentScan(basePackages = {"vn.edu.ptit.courseproject.assessment", "vn.edu.ptit.courseproject.shared",
        "vn.edu.ptit.courseproject.config"}, excludeFilters = @ComponentScan.Filter(type = FilterType.CUSTOM,
        classes = TypeExcludeFilter.class))
public class AssessmentTestContext {}
