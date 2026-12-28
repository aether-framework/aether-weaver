package de.splatgames.aether.weaver.examples.docs;

import com.example.order.AuditLog;
import com.example.order.Banner;
import com.example.order.Checkout;
import com.example.order.Counter;
import com.example.order.FixedPrice;
import com.example.order.InnerCache;
import com.example.order.OuterTimer;
import com.example.order.SalePrice;
import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "When several weaves change one method": the order of injected calls and the nesting of wraps follow
 * priority, then the class name, whatever order the weaves are given in; two redirects of one call are refused.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WhenSeveralWeavesMeetTest {

    @Test
    @DisplayName("five weaves on one method print in the order of the page")
    void priorityThenNameDecides() {
        assertThat(printedBy(Weaving.of(Counter.class, InnerCache.class, AuditLog.class, OuterTimer.class,
                Banner.class))).isEqualTo(Samples.data("order/output.txt"));
    }

    @Test
    @DisplayName("the order in which the weaves are given changes nothing")
    void theInputOrderDoesNotMatter() {
        assertThat(printedBy(Weaving.of(OuterTimer.class, Banner.class, Counter.class, AuditLog.class,
                InnerCache.class))).isEqualTo(Samples.data("order/output.txt"));
    }

    @Test
    @DisplayName("two redirects of one call are AW1060, an error")
    void twoRedirectsOfOneCall() {
        final Weaving weaving = Weaving.of(FixedPrice.class, SalePrice.class);
        final List<Diagnostic> conflicts = weaving.diagnostics().stream()
                .filter(diagnostic -> diagnostic.code().code().equals("AW1060")).toList();

        assertThat(conflicts).singleElement().satisfies(conflict -> {
            assertThat(conflict.severity()).isEqualTo(Severity.ERROR);
            assertThat(Samples.asOnUnix(conflict.format() + "\n")).isEqualTo(Samples.data("order/two-redirects.txt"));
        });
    }

    @Test
    @DisplayName("a redirect and a wrap of one call are AW1060 as well")
    void aRedirectAndAWrapOfOneCall() {
        assertThat(Weaving.of(FixedPrice.class, OuterTimer.class).diagnostics())
                .anySatisfy(diagnostic -> {
                    assertThat(diagnostic.code().code()).isEqualTo("AW1060");
                    assertThat(diagnostic.severity()).isEqualTo(Severity.ERROR);
                });
    }

    private static String printedBy(final Weaving weaving) {
        final String[] printed = new String[1];
        assertThatWoven(weaving.weave(Checkout.class)).wasWoven().loadsAndRuns(type -> {
            final Object checkout = type.getConstructor().newInstance();
            printed[0] = Samples.printedBy(() ->
                    System.out.println(type.getMethod("total", String.class).invoke(checkout, "tea")));
        });
        return printed[0];
    }
}
