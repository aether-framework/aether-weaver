package de.splatgames.aether.weaver.examples.docs;

import com.example.add.Checkout;
import com.example.add.CheckoutBanner;
import com.example.add.CheckoutLimit;
import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.examples.support.Declarations;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Add fields and methods to a class": the merged field and method become members of the checkout, the
 * {@code @Unique} field is renamed, and the messages the page shows are those of a real run.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class AddFieldsAndMethodsTest {

    private static final String PACKAGE = "com.example.add";

    @Test
    @DisplayName("the third call prints the line of the merged method, and the unique field gets a new name")
    void mergedMembersBecomeMembersOfTheTarget() {
        final WeaveResult result = Weaving.of(CheckoutLimit.class).weave(Checkout.class);

        assertThat(Samples.asOnUnix(result.diagnostics().stream().map(Diagnostic::format)
                .collect(Collectors.joining("\n")) + "\n")).isEqualTo(Samples.data("add/renamed.txt"));
        assertThatWoven(result).wasWoven()
                .hasField("count", "I")
                .hasField("count$aw$b1ac46b3", "I")
                .hasMethod("report", "()V")
                .loadsAndRuns(type -> {
                    final Object checkout = type.getConstructor(String.class).newInstance("EUR");
                    final String printed = Samples.printedBy(() -> {
                        for (int call = 0; call < 3; call++) {
                            System.out.println(type.getMethod("total", long.class).invoke(checkout, 500L));
                        }
                    });
                    assertThat(printed).isEqualTo(Samples.data("add/output.txt"));
                    final Field own = type.getDeclaredField("count");
                    own.setAccessible(true);
                    assertThat(own.getInt(checkout)).as("the target's own counter is untouched").isEqualTo(3);
                });
    }

    @Test
    @DisplayName("a merged constant arrives with the default value, and the weave's code still prints the value")
    void aConstantDoesNotTravel(@TempDir final Path work) {
        final Declarations.Compiled compiled = Declarations.compileWithProcessor(work.resolve("classes"),
                List.of(), Samples.sources(PACKAGE, "Checkout", "CheckoutBanner"));
        assertThat(compiled.printed()).isEqualTo(Samples.data("add/constant-note.txt"));

        assertThatWoven(Weaving.of(CheckoutBanner.class).weave(Checkout.class)).wasWoven().loadsAndRuns(type -> {
            final Field shop = type.getDeclaredField("SHOP");
            shop.setAccessible(true);
            assertThat(shop.get(null)).isNull();
            final Object checkout = type.getConstructor(String.class).newInstance("EUR");
            assertThat(Samples.printedBy(() -> type.getMethod("total", long.class).invoke(checkout, 500L)))
                    .isEqualTo("Corner Shop\n");
        });
    }

    @Test
    @DisplayName("merging toString prints AW1083 and replaces the toString of Checkout")
    void mergingToStringIsAWarning(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        Declarations.library(classes, Samples.sources(PACKAGE, "Checkout"));
        final Path weave = Declarations.source(work.resolve("src"), "add/CheckoutDescription.java.sample",
                PACKAGE + ".CheckoutDescription");
        final Declarations.Compiled compiled =
                Declarations.compileWithProcessor(classes, List.of(classes), List.of(weave));
        assertThat(compiled.succeeded()).isTrue();
        assertThat(compiled.printed()).isEqualTo(Samples.data("add/to-string.txt"));

        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()},
                AddFieldsAndMethodsTest.class.getClassLoader())) {
            final Weaving weaving = Weaving.of(loader.loadClass(PACKAGE + ".CheckoutDescription"));
            assertThat(weaving.diagnostics()).extracting(diagnostic -> diagnostic.code().code())
                    .containsExactly("AW1083");
            assertThatWoven(weaving.weave(Checkout.class))
                    .wasWoven()
                    .loadsAndRuns(type -> assertThat(type.getConstructor(String.class).newInstance("EUR"))
                            .hasToString("Checkout of the corner shop"));
        }
    }
}
