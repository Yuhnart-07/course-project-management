package vn.edu.ptit.courseproject;

import java.util.TimeZone;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

import vn.edu.ptit.courseproject.shared.time.ServerTime;

@SpringBootApplication(exclude = org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class)
public class CourseProjectApplication {

    public static void main(String[] args) {
        application().run(args);
    }

    public static SpringApplicationBuilder application() {
        // PostgreSQL 18 rejects the legacy Asia/Saigon alias sent by some Windows JVMs.
        TimeZone.setDefault(TimeZone.getTimeZone(ServerTime.DISPLAY_ZONE));
        return new SpringApplicationBuilder(CourseProjectApplication.class);
    }
}
