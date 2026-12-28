package de.splatgames.aether.weaver.examples.docs;

import com.example.statics.Checkout;
import com.example.statics.CheckoutTrace;
import de.splatgames.aether.weaver.examples.support.Declarations;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Weave without adding members": the static weave calls its handler from the checkout, the checkout keeps
 * exactly its own fields and methods, and the declarations a static weave refuses fail javac as shown.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WeaveWithoutNewMembersTest {

    private static final String PACKAGE = "com.example.statics";

    @Test
    @DisplayName("the handler runs on every call and Checkout gains no field and no method")
    void theTargetKeepsItsMembers() {
        final WeaveResult result = Weaving.of(CheckoutTrace.class).weave(Checkout.class);

        assertThat(members(result.woven())).isEqualTo(members(result.original()));
        assertThatWoven(result).wasWoven().loadsAndRuns(type -> {
            final Object checkout = type.getConstructor(String.class).newInstance("EUR");
            final String printed = Samples.printedBy(() -> {
                for (int call = 0; call < 2; call++) {
                    System.out.println(type.getMethod("total", long.class).invoke(checkout, 500L));
                }
            });
            assertThat(printed).isEqualTo(Samples.data("statics/output.txt"));
        });
    }

    @Test
    @DisplayName("javac with the processor refuses @Shadow, @Unique, and a private handler in a static weave")
    void refusedDeclarations(@TempDir final Path work) {
        final Path library = Declarations.library(work.resolve("library"), Samples.sources(PACKAGE, "Checkout"));
        final Path weave = Declarations.source(work.resolve("src"), "statics/CheckoutTrace.java.sample",
                PACKAGE + ".CheckoutTrace");

        final Declarations.Compiled compiled =
                Declarations.compileWithProcessor(work.resolve("classes"), List.of(library), List.of(weave));

        assertThat(compiled.succeeded()).isFalse();
        assertThat(compiled.printed()).isEqualTo(Samples.data("statics/refused.txt"));
    }

    private static List<String> members(final byte[] bytes) {
        final ClassModel model = ClassFile.of().parse(bytes);
        final List<String> fields = model.fields().stream()
                .map(field -> field.fieldName().stringValue() + ":" + field.fieldType().stringValue()).toList();
        final List<String> methods = model.methods().stream()
                .map(method -> method.methodName().stringValue() + method.methodType().stringValue()).toList();
        return Stream.concat(fields.stream(), methods.stream()).toList();
    }
}
