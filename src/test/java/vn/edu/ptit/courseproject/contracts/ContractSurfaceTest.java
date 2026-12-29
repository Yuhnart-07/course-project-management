package vn.edu.ptit.courseproject.contracts;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.spi.ToolProvider;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ContractSurfaceTest {
    private static final String ROOT = "vn.edu.ptit.courseproject.";
    private static final List<String> MODULES = List.of("academic", "registration", "assessment");
    private static final Path CLASSES = Path.of(java.net.URI.create(vn.edu.ptit.courseproject.CourseProjectApplication.class
            .getProtectionDomain().getCodeSource().getLocation().toExternalForm()));

    @Test
    void publicContractsMatchApprovedSignatures() throws Exception {
        var actual = new ArrayList<String>();
        int interfaces = 0;
        int methods = 0;
        for (String module : MODULES) {
            String prefix = ROOT + module + ".contracts.";
            try (var files = Files.walk(CLASSES.resolve(prefix.replace('.', '/')))) {
                for (Path file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                    String name = CLASSES.relativize(file).toString().replace(java.io.File.separatorChar, '.');
                    Class<?> type = Class.forName(name.substring(0, name.length() - 6));
                    assertThat(Modifier.isPublic(type.getModifiers())).as(name).isTrue();
                    String key = module + "." + type.getName().substring(prefix.length());
                    if (type.isInterface()) {
                        interfaces++;
                        for (var method : type.getDeclaredMethods()) {
                            methods++;
                            assertThat(Modifier.isAbstract(method.getModifiers())).isTrue();
                            String parameters = Arrays.stream(method.getParameters())
                                    .map(p -> field(p.getAnnotatedType(), p.getName()))
                                    .collect(Collectors.joining(", "));
                            actual.add(key + " " + display(method.getGenericReturnType()) + " "
                                    + method.getName() + "(" + parameters + ")");
                        }
                    } else if (type.isEnum()) {
                        actual.add(key + " " + Arrays.stream(type.getEnumConstants())
                                .map(Object::toString).collect(Collectors.joining(" ")));
                    } else {
                        assertThat(type.isRecord()).as(key).isTrue();
                        String fields = Arrays.stream(type.getRecordComponents())
                                .map(f -> field(f.getAnnotatedType(), f.getName()))
                                .collect(Collectors.joining(", "));
                        actual.add(key + "(" + fields + ")");
                    }
                }
            }
        }
        assertThat(interfaces).isEqualTo(18);
        assertThat(methods).isEqualTo(57);
        var expected = Files.readAllLines(Path.of("src/test/resources/contracts/public-api.txt"));
        assertThat(actual).containsExactlyInAnyOrderElementsOf(expected);
    }

    private static String field(AnnotatedType type, String name) {
        return display(type.getType()) + " " + name + (type.isAnnotationPresent(Nullable.class) ? "?" : "");
    }

    private static String display(Type type) {
        return type.getTypeName().replaceAll("(?:[a-z][a-z0-9]*\\.)+", "");
    }

    @Test
    void moduleDependenciesGoThroughPublicContracts() {
        var output = new StringWriter();
        var writer = new PrintWriter(output);
        int result = ToolProvider.findFirst("jdeps").orElseThrow()
                .run(writer, writer, "-verbose:class", "-filter:none", CLASSES.toString());
        assertThat(result).as(output.toString()).isZero();
        for (String line : output.toString().lines().toList()) {
            String[] edge = line.trim().split("\\s+");
            if (edge.length < 3 || !edge[1].equals("->") || !edge[2].startsWith(ROOT)) {
                continue;
            }
            for (String module : MODULES) {
                String owner = ROOT + module + ".";
                if (edge[2].startsWith(owner) && (!edge[0].startsWith(owner)
                        || edge[0].contains(".contracts."))) {
                    assertThat(edge[2]).as(line).startsWith(owner + "contracts.");
                }
            }
        }
    }
}
