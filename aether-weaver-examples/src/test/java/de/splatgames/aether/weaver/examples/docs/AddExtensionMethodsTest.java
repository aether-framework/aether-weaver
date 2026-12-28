package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Declarations;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.classfile.ClassFile;
import java.lang.classfile.MethodModel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Add extension methods": the holder is compiled with the processor and woven, the goal stubs gives the
 * cart a method javac can see, the caller compiles against the stub, the goal weave rewrites its call, and the
 * program prints what the page shows, with the cart of the library and not the stub on its class path.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class AddExtensionMethodsTest {

    private static final String PACKAGE = "com.example.extension";

    @Test
    @DisplayName("the caller of cart.sum() compiles against the stub and runs against the real cart")
    void theCallIsRewritten(@TempDir final Path work) throws Exception {
        final Path library = Declarations.library(work.resolve("library"), Samples.sources(PACKAGE, "Cart"));

        final Path holder = work.resolve("holder");
        final Declarations.Compiled extensions = Declarations.compileWithProcessor(holder, List.of(library),
                Samples.sources(PACKAGE, "CartExtensions"));
        assertThat(extensions.succeeded()).isTrue();
        assertThat(Declarations.weave(holder, List.of(holder, library)).succeeded()).isTrue();

        final Path stubs = work.resolve("target").resolve("aether-weaver").resolve("stubs");
        final Declarations.GoalRun stubbed = Declarations.stubs(stubs, List.of(holder, library), null);
        assertThat(stubbed.succeeded()).isTrue();
        assertThat(stubbed.reported().replace(work.toString() + File.separator, "")
                .replace(File.separatorChar, '/'))
                .isEqualTo(Samples.data("extension/stubs.txt"));
        assertThat(methods(stubs.resolve("classpath/com/example/extension/Cart.class"))).contains("sum()J");
        assertThat(methods(library.resolve("com/example/extension/Cart.class"))).doesNotContain("sum()J");

        final Path app = work.resolve("app");
        final Path caller = Declarations.source(work.resolve("src"), "extension/CartReport.java.sample",
                PACKAGE + ".CartReport");
        final Declarations.Compiled compiled = Declarations.compileWithProcessor(app,
                List.of(stubs.resolve("classpath"), holder, library), List.of(caller));
        assertThat(compiled.succeeded()).as(compiled.printed()).isTrue();

        final Declarations.GoalRun woven = Declarations.weave(app, List.of(app, holder, library));
        assertThat(woven.succeeded()).isTrue();
        assertThat(woven.reported()).isEqualTo(Samples.data("extension/weave.txt"));

        assertThat(Samples.run(List.of(app, holder, library), List.of(), PACKAGE + ".CartReport"))
                .isEqualTo(Samples.data("extension/output.txt"));
    }

    @Test
    @DisplayName("without the goal stubs, javac does not find the method")
    void withoutTheStubTheCallerDoesNotCompile(@TempDir final Path work) {
        final Path library = Declarations.library(work.resolve("library"), Samples.sources(PACKAGE, "Cart"));
        final Path caller = Declarations.source(work.resolve("src"), "extension/CartReport.java.sample",
                PACKAGE + ".CartReport");

        final Declarations.Compiled compiled =
                Declarations.compileWithProcessor(work.resolve("app"), List.of(library), List.of(caller));

        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).contains("cannot find symbol");
    }

    private static List<String> methods(final Path file) throws Exception {
        return ClassFile.of().parse(Files.readAllBytes(file)).methods().stream()
                .map(AddExtensionMethodsTest::signature).toList();
    }

    private static String signature(final MethodModel method) {
        return method.methodName().stringValue() + method.methodType().stringValue();
    }
}
