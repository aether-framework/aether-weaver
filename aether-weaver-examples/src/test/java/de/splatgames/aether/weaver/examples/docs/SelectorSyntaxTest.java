package de.splatgames.aether.weaver.examples.docs;

import com.example.reference.handlers.Cart;
import com.example.reference.handlers.Checkout;
import com.example.reference.handlers.HandlerTrace;
import com.example.reference.handlers.PriceList;
import com.example.reference.selectors.DescriptorSelector;
import com.example.reference.selectors.NamedTargets;
import com.example.reference.selectors.StringConstant;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.api.select.ConstantSelector;
import de.splatgames.aether.weaver.api.select.FieldSelector;
import de.splatgames.aether.weaver.api.select.MemberKind;
import de.splatgames.aether.weaver.api.select.MemberSelector;
import de.splatgames.aether.weaver.api.select.MethodSelector;
import de.splatgames.aether.weaver.api.select.SelectorSyntaxException;
import de.splatgames.aether.weaver.examples.support.ReferenceSamples;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * The page "Selector syntax": every example it shows parses as the page says, every mistake it shows is refused with
 * the code it names, and the page shows exactly these examples.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class SelectorSyntaxTest {

    private static final String PAGE = "reference/selector-syntax.topic";

    /** Method selectors, as {@code method} and as the target of INVOKE: the text and its source rendering. */
    private static final Map<String, String> METHODS = new LinkedHashMap<>();

    /** Field selectors, as the target of FIELD: the text and its source rendering. */
    private static final Map<String, String> FIELDS = new LinkedHashMap<>();

    /** Constant selectors, as the target of CONSTANT: the text and its rendering. */
    private static final Map<String, String> CONSTANTS = new LinkedHashMap<>();

    /** Descriptor selectors: each is its own canonical form. */
    private static final List<String> DESCRIPTORS = List.of(
            "desc:com/example/shop/Checkout.total(Lcom/example/shop/Cart;)I",
            "desc:total(Lcom/example/shop/Cart;)I");

    /** A field selector in descriptor form, which the page does not show. */
    private static final String FIELD_DESCRIPTOR = "desc:com/example/shop/Checkout.discount:I";

    /** Texts that do not parse, and the code of each. */
    private static final Map<String, String> MISTAKES = new LinkedHashMap<>();

    static {
        METHODS.put("total", "total");
        METHODS.put("total()", "total()");
        METHODS.put("total(Cart)", "total(Cart)");
        METHODS.put("total(com.example.shop.Cart)", "total(com.example.shop.Cart)");
        METHODS.put("total(Cart):int", "total(Cart):int");
        METHODS.put("Checkout.total(Cart)", "Checkout.total(Cart)");
        METHODS.put("#total", "total");
        METHODS.put("src:total(Cart)", "total(Cart)");
        METHODS.put("addAll(java.util.List<String>)", "addAll(java.util.List)");
        METHODS.put("fill(String[], int)", "fill(String[], int)");

        FIELDS.put("discount", "discount");
        FIELDS.put("Checkout.discount", "Checkout.discount");
        FIELDS.put("#discount", "discount");

        CONSTANTS.put("int:42", "int:42");
        CONSTANTS.put("long:42", "long:42");
        CONSTANTS.put("float:1.5", "float:1.5");
        CONSTANTS.put("double:1.5", "double:1.5");

        MISTAKES.put("", "AW1015");
        MISTAKES.put("get*", "AW1015");
        MISTAKES.put("close( )", "AW1015");
        MISTAKES.put("com/example/shop/Checkout.total()", "AW1015");
        MISTAKES.put("total(int) : int", "AW1015");
        MISTAKES.put("int: 42", "AW1015");
        MISTAKES.put("total(Lcom/example/shop/Cart;)I", "AW1017");
        MISTAKES.put("desc:total(Lcom/example/shop/Cart;", "AW1018");
        MISTAKES.put("desc:discount", "AW1018");
        MISTAKES.put("desc:*(I)V", "AW1018");
        MISTAKES.put("desc:total(Lcom/example/shop/Cart;)", "AW1019");
    }

    @Test
    @DisplayName("each method selector parses to a method selector and renders as the page says")
    void methodSelectors() {
        METHODS.forEach((text, rendered) -> {
            final MemberSelector selector = MemberSelector.parse(text, MemberKind.METHOD);
            assertThat(selector).as(text).isInstanceOf(MethodSelector.class);
            assertThat(selector.render(MemberSelector.Form.SOURCE)).as(text).isEqualTo(rendered);
        });
    }

    @Test
    @DisplayName("an absent parameter list matches any signature, an empty one only the method without parameters")
    void absentAndEmptyParameterListsDiffer() {
        final MethodSelector any = (MethodSelector) MemberSelector.parse("total", MemberKind.METHOD);
        final MethodSelector none = (MethodSelector) MemberSelector.parse("total()", MemberKind.METHOD);
        assertThat(any.parameters()).isEmpty();
        assertThat(none.parameters()).hasValue(List.of());
        assertThat(((MethodSelector) MemberSelector.parse("<init>(PriceList)", MemberKind.METHOD)).isInitialiser())
                .isTrue();
    }

    @Test
    @DisplayName("each field selector parses to a field selector; a bare name is a field only where one is meant")
    void fieldSelectors() {
        FIELDS.forEach((text, rendered) -> {
            final MemberSelector selector = MemberSelector.parse(text, MemberKind.FIELD);
            assertThat(selector).as(text).isInstanceOf(FieldSelector.class);
            assertThat(selector.render(MemberSelector.Form.SOURCE)).as(text).isEqualTo(rendered);
        });
        assertThat(MemberSelector.parse("discount", MemberKind.METHOD)).isInstanceOf(MethodSelector.class);
        assertThat(MemberSelector.parse("discount:int", MemberKind.METHOD)).isInstanceOf(FieldSelector.class);
    }

    @Test
    @DisplayName("each constant selector parses to a constant, and string: needs quotes to be one")
    void constantSelectors() {
        CONSTANTS.forEach((text, rendered) -> {
            final MemberSelector selector = MemberSelector.parse(text, MemberKind.METHOD);
            assertThat(selector).as(text).isInstanceOf(ConstantSelector.class);
            assertThat(selector.render(MemberSelector.Form.SOURCE)).as(text).isEqualTo(rendered);
        });
        assertThat(MemberSelector.parse("string:total", MemberKind.FIELD)).isInstanceOf(FieldSelector.class);
        assertThat(MemberSelector.parse("src:null", MemberKind.METHOD)).isInstanceOf(MethodSelector.class);
    }

    @Test
    @DisplayName("each descriptor selector is its own canonical form")
    void descriptorSelectors() {
        for (final String text : List.of(DESCRIPTORS.get(0), FIELD_DESCRIPTOR)) {
            final MemberKind kind = text.contains("(") ? MemberKind.METHOD : MemberKind.FIELD;
            assertThat(MemberSelector.parse(text, kind).canonical()).as(text).hasValue(text);
        }
        final MethodSelector ownerless = (MethodSelector) MemberSelector.parse(DESCRIPTORS.get(1), MemberKind.METHOD);
        assertThat(ownerless.owner()).isEmpty();
        assertThat(ownerless.canonical()).isEmpty();
        assertThat(ownerless.render(MemberSelector.Form.SOURCE)).isEqualTo("total(com.example.shop.Cart):int");
        assertThat(MemberSelector.parse("state:I", MemberKind.FIELD).render(MemberSelector.Form.SOURCE))
                .isEqualTo("state:I");
    }

    @Test
    @DisplayName("each mistake is refused with the code the page names")
    void mistakes() {
        MISTAKES.forEach((text, code) -> {
            final SelectorSyntaxException refused = catchThrowableOfType(SelectorSyntaxException.class,
                    () -> MemberSelector.parse(text, MemberKind.METHOD));
            assertThat(refused).as(text).isNotNull();
            assertThat(refused.code().code()).as(text).isEqualTo(code);
        });
        final SelectorSyntaxException missingPrefix = catchThrowableOfType(SelectorSyntaxException.class,
                () -> MemberSelector.parse("total(Lcom/example/shop/Cart;)I", MemberKind.METHOD));
        assertThat(missingPrefix.suggestion()).hasValue("desc:total(Lcom/example/shop/Cart;)I");
    }

    @Test
    @DisplayName("a descriptor selector names the method it says")
    void descriptorSelectorMatchesWhenWoven() throws Exception {
        assertCancelsEmptyCarts(DescriptorSelector.class);
    }

    @Test
    @DisplayName("a call and a field are named by their name, with or without the owner")
    void namedTargetsMatch() {
        HandlerTrace.drain();
        assertThatWoven(Weaving.of(NamedTargets.class).weave(Checkout.class)).wasWoven()
                .reportsNothing(Severity.WARNING).loadsAndRuns(checkout -> {
                    final Object instance = checkout.getConstructor(PriceList.class).newInstance(new PriceList());
                    checkout.getMethod("grant", int.class).invoke(instance, 3);
                    checkout.getMethod("total", Cart.class).invoke(instance, new Cart(List.of("ab", "cde")));
                });
        assertThat(HandlerTrace.drain()).containsExactly("Checkout.discount 3", "#price", "#price");
        ReferenceSamples.assertPageShows(PAGE, "<code>#price</code>", "<code>PriceList.price</code>",
                "<code>price</code>");
    }

    @Test
    @DisplayName("a CONSTANT target that is no constant selector matches the printed value after the first colon")
    void stringConstantMatchesAsText() {
        assertThat(MemberSelector.parse("string:EUR", MemberKind.METHOD)).isNotInstanceOf(ConstantSelector.class);
        HandlerTrace.drain();
        assertThatWoven(Weaving.of(StringConstant.class).weave(Checkout.class)).wasWoven()
                .reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(checkout.getMethod("currency").invoke(null)).isEqualTo("EUR"));
        assertThat(HandlerTrace.drain()).containsExactly("string:EUR");
        ReferenceSamples.assertPageShows(PAGE, "<code>string:total</code>");
    }

    private static void assertCancelsEmptyCarts(final Class<?> weave) {
        assertThatWoven(Weaving.of(weave).weave(Checkout.class)).wasWoven().reportsNothing(Severity.WARNING)
                .loadsAndRuns(checkout -> assertThat(checkout.getMethod("total", Cart.class)
                        .invoke(checkout.getConstructor(PriceList.class).newInstance(new PriceList()),
                                new Cart(List.of()))).isEqualTo(-1));
    }

    @Test
    @DisplayName("the page shows every example and every mistake of this test")
    void thePageShowsTheseExamples() {
        METHODS.keySet().forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
        FIELDS.keySet().forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
        CONSTANTS.keySet().forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
        DESCRIPTORS.forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
        MISTAKES.keySet().stream().filter(text -> !text.isEmpty())
                .forEach(text -> ReferenceSamples.assertPageShows(PAGE, "<code>" + text + "</code>"));
    }
}
