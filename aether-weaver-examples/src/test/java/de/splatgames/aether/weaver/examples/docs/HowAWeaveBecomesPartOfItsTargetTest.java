package de.splatgames.aether.weaver.examples.docs;

import com.example.model.Checkout;
import com.example.model.CountAllPayments;
import com.example.model.CountPayments;
import com.example.model.Main;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.WeaveSamples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "How a weave becomes part of its target": an instance weave is copied into the target and never loads,
 * a static weave stays a class of its own and is called.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class HowAWeaveBecomesPartOfItsTargetTest {

    private static final String MAIN = "com.example.model.Main";

    @Test
    @DisplayName("unwoven, Main prints only the receipts")
    void unwoven() {
        WeaveSamples.assertData("model/unwoven.txt", Samples.printedBy(() -> Main.main(new String[0])));
    }

    @Test
    @DisplayName("an instance weave counts per checkout, and its class never loads")
    void instanceWeave() {
        final WeaveSamples.Run run = WeaveSamples.runWoven(List.of(CountPayments.class), List.of(Checkout.class),
                MAIN);
        WeaveSamples.assertData("model/instance-output.txt", run.printed());
        assertThat(run.loaded()).contains(MAIN, Checkout.class.getName())
                .doesNotContain(CountPayments.class.getName());
    }

    @Test
    @DisplayName("a static weave counts for all checkouts, and its class loads")
    void staticWeave() {
        final WeaveSamples.Run run = WeaveSamples.runWoven(List.of(CountAllPayments.class),
                List.of(Checkout.class), MAIN);
        WeaveSamples.assertData("model/static-output.txt", run.printed());
        assertThat(run.loaded()).contains(MAIN, Checkout.class.getName(), CountAllPayments.class.getName());
    }

    @Test
    @DisplayName("the woven checkout gains the field and the handler of the instance weave, and nothing of the static")
    void members() {
        WeaveSamples.assertData("model/instance-members.txt", members(CountPayments.class));
        WeaveSamples.assertData("model/static-members.txt", members(CountAllPayments.class));
    }

    @Test
    @DisplayName("a static weave with a @Unique field fails the compilation with AW1091")
    void staticWeaveRefusesUnique(@TempDir final Path work) {
        final WeaveSamples.Diagnosis diagnosis = WeaveSamples.diagnose(work.resolve("classes"), Checkout.class,
                "model/CountAllPaymentsUnique.java.sample");
        assertThat(diagnosis.time()).isEqualTo("compile");
        WeaveSamples.assertData("model/static-unique.txt", diagnosis.diagnostics());
    }

    @Test
    @DisplayName("a static weave with an instance handler fails the compilation with AW1005")
    void staticWeaveRefusesInstanceHandler(@TempDir final Path work) {
        final WeaveSamples.Diagnosis diagnosis = WeaveSamples.diagnose(work.resolve("classes"), Checkout.class,
                "model/CountAllPaymentsInstanceHandler.java.sample");
        assertThat(diagnosis.time()).isEqualTo("compile");
        assertThat(diagnosis.diagnostics()).startsWith("AW1005 handler com.example.model."
                + "CountAllPaymentsInstanceHandler#count is not static");
    }

    private static String members(final Class<?> weave) {
        final WeaveResult result = Weaving.of(weave).weave(Checkout.class);
        assertThat(result.wasWoven()).isTrue();
        final ClassModel model = ClassFile.of().parse(result.woven());
        final StringBuilder text = new StringBuilder();
        for (final FieldModel field : model.fields()) {
            text.append("field  ").append(field.fieldName().stringValue()).append(' ')
                    .append(field.fieldType().stringValue()).append('\n');
        }
        for (final MethodModel method : model.methods()) {
            text.append("method ").append(method.methodName().stringValue())
                    .append(method.methodType().stringValue()).append('\n');
        }
        return text.toString();
    }

    @Test
    @DisplayName("the processor accepts the weaves of the page against the class files of their targets")
    void processorAcceptsTheWeaves(@TempDir final Path work) {
        WeaveSamples.assertCompilesAgainstClassFiles(work.resolve("again"),
                "com.example.model", "CountPayments", "CountAllPayments");
    }
}
