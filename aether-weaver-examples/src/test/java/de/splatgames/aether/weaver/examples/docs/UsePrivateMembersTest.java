package de.splatgames.aether.weaver.examples.docs;

import com.example.members.Checkout;
import com.example.members.CheckoutAccess;
import com.example.members.CheckoutAudit;
import de.splatgames.aether.weaver.examples.support.Declarations;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Use private members of the target": the shadow and the accessor samples read and change the private
 * field and call the private method of the checkout, and the mistakes it shows print what it shows.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class UsePrivateMembersTest {

    private static final String PACKAGE = "com.example.members";

    @Test
    @DisplayName("the shadowed field and method are those of Checkout, and nothing is copied")
    void shadowsBindToTheTarget() {
        final WeaveResult result = Weaving.of(CheckoutAudit.class).weave(Checkout.class);
        assertThatWoven(result).wasWoven().loadsAndRuns(type -> {
            assertThat(totalOf(type, 2000)).isEqualTo(Samples.data("members/shadow-output.txt"));
            assertThat(type.getDeclaredFields()).hasSize(1);
            assertThat(names(type.getDeclaredMethods())).containsExactlyInAnyOrder("total", "format",
                    "beforeTotal");
        });
    }

    @Test
    @DisplayName("the accessor and the invoker become public methods of Checkout that the handler calls")
    void accessorsArePublicMethodsOfTheTarget() {
        final WeaveResult result = Weaving.of(CheckoutAccess.class).weave(Checkout.class);
        assertThatWoven(result).wasWoven()
                .hasMethod("getDiscountPercent", "()I")
                .hasMethod("changeDiscount", "(I)V")
                .hasMethod("callFormat", "(J)Ljava/lang/String;")
                .loadsAndRuns(type -> {
                    assertThat(totalOf(type, 2000)).isEqualTo(Samples.data("members/accessor-output.txt"));
                    for (final String name : List.of("getDiscountPercent", "changeDiscount", "callFormat")) {
                        assertThat(Modifier.isPublic(method(type, name).getModifiers())).as(name).isTrue();
                    }
                });
    }

    @Test
    @DisplayName("javac with the processor refuses a field or a method that Checkout does not declare")
    void wrongShadowsFailTheCompilation(@TempDir final Path work) {
        final Path library = Declarations.library(work.resolve("library"), Samples.sources(PACKAGE, "Checkout"));
        final Path weave = Declarations.source(work.resolve("src"), "members/CheckoutAudit.java.sample",
                PACKAGE + ".CheckoutAudit");

        final Declarations.Compiled compiled =
                Declarations.compileWithProcessor(work.resolve("classes"), List.of(library), List.of(weave));

        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).isEqualTo(Samples.data("members/wrong-shadows.txt"));
    }

    @Test
    @DisplayName("a shadow of a field another weave adds fails javac with AW1030")
    void aShadowOfAnotherWeavesFieldFailsTheCompilation(@TempDir final Path work) {
        final Path library = Declarations.library(work.resolve("library"), Samples.sources(PACKAGE, "Checkout"));
        final List<Path> weaves = List.of(
                Declarations.source(work.resolve("src"), "members/CheckoutLoyalty.java.sample",
                        PACKAGE + ".CheckoutLoyalty"),
                Declarations.source(work.resolve("src"), "members/LoyaltyReport.java.sample",
                        PACKAGE + ".LoyaltyReport"));

        final Declarations.Compiled compiled =
                Declarations.compileWithProcessor(work.resolve("classes"), List.of(library), weaves);

        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).isEqualTo(Samples.data("members/shadow-of-a-merged-field.txt"));
    }

    @Test
    @DisplayName("without the processor the engine refuses the same shadow: AW1034 at equal priority, AW1030 above")
    void theEngineRefusesTheShadowAtEveryPriority(@TempDir final Path work) throws Exception {
        assertThat(engineCodes(work.resolve("equal"), "priority = 10", "priority = 0"))
                .contains("AW1034", "AW1030");
        assertThat(engineCodes(work.resolve("higher"), "priority = 10", "priority = 10"))
                .contains("AW1030")
                .doesNotContain("AW1034");
    }

    private static List<String> engineCodes(final Path work, final String from, final String to)
            throws Exception {
        final Path src = work.resolve("src");
        final Path loyalty = Declarations.source(src, "members/CheckoutLoyalty.java.sample",
                PACKAGE + ".CheckoutLoyalty");
        Files.writeString(loyalty, Files.readString(loyalty).replace(from, to));
        final Path report = Declarations.source(src, "members/LoyaltyReport.java.sample",
                PACKAGE + ".LoyaltyReport");
        final Path classes = Declarations.library(work.resolve("classes"), List.of(loyalty, report));
        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()},
                UsePrivateMembersTest.class.getClassLoader())) {
            final Weaving weaving = Weaving.of(loader.loadClass(PACKAGE + ".CheckoutLoyalty"),
                    loader.loadClass(PACKAGE + ".LoyaltyReport"));
            weaving.weave(Checkout.class);
            return weaving.diagnostics().stream().map(diagnostic -> diagnostic.code().code()).toList();
        }
    }

    private static String totalOf(final Class<?> type, final long cents) throws Exception {
        final Object checkout = type.getConstructor().newInstance();
        final Object[] total = new Object[1];
        final String printed = Samples.printedBy(() -> total[0] = method(type, "total").invoke(checkout, cents));
        return printed + total[0] + "\n";
    }

    private static Method method(final Class<?> type, final String name) {
        for (final Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(name)) {
                return method;
            }
        }
        throw new AssertionError("no method " + name);
    }

    private static List<String> names(final Method[] methods) {
        return Arrays.stream(methods).map(Method::getName).toList();
    }
}
