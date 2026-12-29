package vn.edu.ptit.courseproject.integration;

import java.util.Collections;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExampleResourcesTest {
    @Test
    void eachExampleAndRequiredTestResourceOccursOnce() throws Exception {
        var loader = getClass().getClassLoader();
        for (String path : new String[]{"templates/examples/semester/list.html",
                "templates/examples/semester/form.html", "templates/ui-test/gallery.html",
                "contracts/public-api.txt", "db/seed/manifest.json"}) {
            assertThat(Collections.list(loader.getResources(path))).as(path).hasSize(1);
        }
    }
}
