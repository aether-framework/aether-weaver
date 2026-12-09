package de.splatgames.aether.weaver.testkit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IsolatedLoaderTest {

    @Test
    @DisplayName("a target whose frames merge types only its own loader sees is woven")
    void theHierarchyIsResolvedThroughTheTargetsLoader(@TempDir final Path classes) throws Exception {
        compile(classes, TARGET, SHAPE, CIRCLE, SQUARE, PATCH);

        // The branches of compute() join with a Circle on one side and a Square on the other, so
        // writing its stack maps needs their common supertype. All four classes exist only in
        // this loader, which is nowhere on the test's own class path.
        try (URLClassLoader loader = new URLClassLoader(new URL[]{classes.toUri().toURL()},
                IsolatedLoaderTest.class.getClassLoader())) {
            final Weaving weaving = Weaving.of(loader.loadClass("isolated.Patch"));
            final WeaveResult result = weaving.weave(loader.loadClass("isolated.Target"));

            assertNotNull(result.woven(), "the target was not woven: " + result.diagnostics());
            assertTrue(result.diagnostics().stream()
                            .noneMatch(diagnostic -> diagnostic.code().code().equals("AW4004")),
                    "resolved anywhere but through the target's loader, the class cannot be "
                            + "written: " + result.diagnostics());
        }
    }

    private static void compile(final Path output, final String... sources) {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        try (StandardJavaFileManager files = compiler.getStandardFileManager(null, null, null)) {
            files.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(output));
            final List<JavaFileObject> units = new ArrayList<>();
            for (final String source : sources) {
                units.add(new Source(source));
            }
            assertTrue(compiler.getTask(null, files, null,
                    List.of("-classpath", System.getProperty("java.class.path"), "-proc:none"),
                    null, units).call(), "the fixtures must compile");
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    private static final String TARGET = """
            package isolated;

            public class Target {
                public String compute() {
                    final Shape shape = System.nanoTime() > 0 ? new Circle() : new Square();
                    return shape.name();
                }
            }
            """;

    private static final String SHAPE = """
            package isolated;

            public class Shape {
                public String name() {
                    return "shape";
                }
            }
            """;

    private static final String CIRCLE = """
            package isolated;

            public final class Circle extends Shape {
            }
            """;

    private static final String SQUARE = """
            package isolated;

            public final class Square extends Shape {
            }
            """;

    private static final String PATCH = """
            package isolated;

            import de.splatgames.aether.weaver.api.*;

            @Weave(targets = "isolated.Target")
            public final class Patch {

                @Inject(method = "compute()", at = @At(Point.HEAD))
                void onCompute() {
                }
            }
            """;

    private static final class Source extends SimpleJavaFileObject {

        private final String code;

        Source(final String code) {
            super(URI.create("string:///isolated/" + nameOf(code) + ".java"), Kind.SOURCE);
            this.code = code;
        }

        private static String nameOf(final String code) {
            final java.util.regex.Matcher type = java.util.regex.Pattern
                    .compile("(?m)^public (?:final )?class (\\w+)").matcher(code);
            assertTrue(type.find(), "every fixture declares one public class");
            return type.group(1);
        }

        @Override
        public CharSequence getCharContent(final boolean ignoreEncodingErrors) {
            return this.code;
        }
    }
}
