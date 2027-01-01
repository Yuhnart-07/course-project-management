package vn.edu.ptit.courseproject.config;

import jakarta.servlet.DispatcherType;
import org.springframework.http.HttpMethod;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import vn.edu.ptit.courseproject.shared.security.SecurityContextCurrentUser;
import vn.edu.ptit.courseproject.shared.web.ErrorPages;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {
    private static final String[] AUTH_ASSETS = {"/css/app.css", "/images/brand/logo.svg",
            "/fonts/latin.woff2", "/fonts/latin-ext.woff2", "/fonts/vietnamese.woff2", "/icons/solid.woff2"};

    @Bean
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityFilterChain webSecurity(HttpSecurity http, ErrorPages pages) throws Exception {
        return http
                .requestCache(cache -> cache.disable())
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/error").denyAll()
                        .requestMatchers(HttpMethod.GET, "/").permitAll()
                        .requestMatchers(HttpMethod.GET, "/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/login").permitAll()
                        .requestMatchers(HttpMethod.GET, AUTH_ASSETS).permitAll()
                        .requestMatchers(HttpMethod.HEAD, AUTH_ASSETS).permitAll()
                        .anyRequest().access((authentication, request) -> new AuthorizationDecision(
                                SecurityContextCurrentUser.identity(authentication.get()).isPresent())))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> pages.write(res, 403))
                        .accessDeniedHandler((req, res, ex) -> pages.write(res, 403)))
                .build();
    }
}
