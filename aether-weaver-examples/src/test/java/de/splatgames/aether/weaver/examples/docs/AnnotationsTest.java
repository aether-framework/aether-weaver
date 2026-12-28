package de.splatgames.aether.weaver.examples.docs;

import com.example.reference.annotations.Checkout;
import de.splatgames.aether.weaver.api.Woven;
import de.splatgames.aether.weaver.api.WovenInfo;
import de.splatgames.aether.weaver.examples.support.ReferenceSamples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.classfile.ClassFile;
import java.lang.classfile.FieldModel;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Annotations": the defaults and the codes it names for {@code require}, {@code allow}, groups, merged and
 * shadowed members, accessors, invokers and the targets of a weave, each shown by one weave of a fixture.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class AnnotationsTest {

    private static final String FIXTURE = "reference/annotations/AnnotationCases.java.sample";

    private static final String PACKAGE = "com.example.reference.annotations.";

    @Test
    @DisplayName("each weave of the fixture is reported by the engine with the codes the page names")
    void engineCodes(@TempDir final Path work) throws Exception {
        final ReferenceSamples.Compiled compiled = ReferenceSamples.compileFixture(FIXTURE, work);
        final Map<String, List<String>> expected = new LinkedHashMap<>();
        expected.put("RequireOmitted", List.of("AW1043"));
        expected.put("RequireZero", List.of());
        expected.put("AllowExceeded", List.of("AW1044"));
        expected.put("GroupedExits", List.of());
        expected.put("GroupTooMany", List.of("AW1043"));
        expected.put("UniqueDiscount", List.of("AW1094"));
        expected.put("PlainDiscount", List.of("AW1080"));
        expected.put("ShadowInStaticWeave", List.of("AW1090"));
        expected.put("ShadowMutable", List.of("AW1033"));
        expected.put("Access", List.of());
        expected.put("AccessorSetsFinal", List.of("AW1097"));
        expected.put("NoTarget", List.of("AW1001"));
        expected.put("TwoTargetForms", List.of("AW1002"));
        final Map<String, List<String>> found = new LinkedHashMap<>();
        try (URLClassLoader loader = ReferenceSamples.loader(compiled.classes())) {
            for (final String weave : expected.keySet()) {
                final List<String> codes = new ArrayList<>(ReferenceSamples.engineCodes(
                        loader.loadClass(PACKAGE + weave), Checkout.class));
                codes.removeIf(code -> code.equals("AW1008") || code.equals("AW1131"));
                codes.sort(String::compareTo);
                found.put(weave, codes);
            }
        }
        assertThat(found).isEqualTo(expected);
    }

    @Test
    @DisplayName("the annotation processor reports the declaration mistakes while javac runs")
    void processorCodes(@TempDir final Path work) {
        final ReferenceSamples.Compiled compiled = ReferenceSamples.compileFixture(FIXTURE, work);
        assertThat(compiled.processorErrors()).as(compiled.processorOutput())
                .containsExactlyInAnyOrder("AW1044", "AW1080", "AW1090", "AW1097", "AW1001", "AW1002");
    }

    @Test
    @DisplayName("a colliding @Unique field is renamed with $aw$ and eight hex digits of the weave name's SHA-256")
    void uniqueRename(@TempDir final Path work) throws Exception {
        final ReferenceSamples.Compiled compiled = ReferenceSamples.compileFixture(FIXTURE, work);
        final String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest((PACKAGE + "UniqueDiscount").getBytes(StandardCharsets.UTF_8))).substring(0, 8);
        try (URLClassLoader loader = ReferenceSamples.loader(compiled.classes())) {
            final WeaveResult result = Weaving.of(loader.loadClass(PACKAGE + "UniqueDiscount")).weave(Checkout.class);
            assertThatWoven(result).wasWoven().reports("AW1094").hasField("discount$aw$" + digest, "I");
            assertThat(ClassFile.of().parse(result.effective()).fields().stream()
                    .map(FieldModel::fieldName).map(Object::toString).toList())
                    .containsExactly("discount", "currency", "discount$aw$" + digest);
        }
    }

    @Test
    @DisplayName("@Accessor and @Invoker add public methods of the declared name and descriptor")
    void accessorAndInvoker(@TempDir final Path work) throws Exception {
        final ReferenceSamples.Compiled compiled = ReferenceSamples.compileFixture(FIXTURE, work);
        try (URLClassLoader loader = ReferenceSamples.loader(compiled.classes())) {
            assertThatWoven(Weaving.of(loader.loadClass(PACKAGE + "Access")).weave(Checkout.class))
                    .wasWoven().hasMethod("getDiscount", "()I").hasMethod("callTotal", "(I)I")
                    .loadsAndRuns(checkout -> {
                        final Object instance = checkout.getConstructor().newInstance();
                        assertThat(checkout.getMethod("getDiscount").invoke(instance)).isEqualTo(0);
                        assertThat(checkout.getMethod("callTotal", int.class).invoke(instance, 150)).isEqualTo(100);
                    });
        }
    }

    @Test
    @DisplayName("@Woven lists the weaves with handlers; a weave that only adds members is not listed")
    void wovenStamp(@TempDir final Path work) throws Exception {
        final ReferenceSamples.Compiled compiled = ReferenceSamples.compileFixture(FIXTURE, work);
        assertThat(WovenInfo.of(Checkout.class)).isEmpty();
        try (URLClassLoader loader = ReferenceSamples.loader(compiled.classes())) {
            assertThatWoven(Weaving.of(loader.loadClass(PACKAGE + "UniqueDiscount")).weave(Checkout.class))
                    .loadsAndRuns(checkout -> {
                        final WovenInfo info = WovenInfo.of(checkout).orElseThrow();
                        assertThat(info.detail()).isEqualTo(Woven.Detail.SUMMARY);
                        assertThat(info.weaves()).containsExactly(PACKAGE + "UniqueDiscount");
                        assertThat(info.entries()).isEmpty();
                        assertThat(info.toString()).startsWith("woven by ");
                    });
            assertThatWoven(Weaving.of(loader.loadClass(PACKAGE + "Access")).weave(Checkout.class))
                    .loadsAndRuns(checkout -> assertThat(WovenInfo.of(checkout).orElseThrow().weaves()).isEmpty());
        }
    }
}
