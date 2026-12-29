package vn.edu.ptit.courseproject.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.thymeleaf.spring6.SpringTemplateEngine;

import vn.edu.ptit.courseproject.shared.web.ErrorPages;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class WebConfig {
    @Bean
    ErrorPages errorPages(SpringTemplateEngine engine) {
        return new ErrorPages(engine);
    }
}
