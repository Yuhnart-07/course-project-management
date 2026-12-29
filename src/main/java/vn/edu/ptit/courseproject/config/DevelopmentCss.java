package vn.edu.ptit.courseproject.config;

import org.springframework.context.annotation.Profile;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@Profile("dev")
@RestController
class DevelopmentCss {
    @GetMapping(value = "/css/app.css", produces = "text/css")
    ResponseEntity<Resource> stylesheet() {
        Resource live = new FileSystemResource("target/generated-resources/static/css/app.css");
        Resource css = live.isReadable() ? live : new ClassPathResource("static/css/app.css");
        if (!css.isReadable()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(css);
    }
}
