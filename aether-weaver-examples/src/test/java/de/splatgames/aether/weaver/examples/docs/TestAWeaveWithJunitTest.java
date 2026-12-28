package de.splatgames.aether.weaver.examples.docs;

import com.example.testing.AuditTrail;
import com.example.testing.Cart;
import com.example.testing.CheckoutAudit;
import de.splatgames.aether.weaver.examples.support.Diagnosing;
import de.splatgames.aether.weaver.examples.support.JUnitRuns;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The page "Test a weave with JUnit": the test class it shows passes under JUnit, and the failures it describes are
 * the ones the testkit raises.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class TestAWeaveWithJunitTest {

    @Test
    @DisplayName("the test class of the page passes when JUnit runs it")
    void theTestOfThePagePasses() {
        Diagnosing.assertMatchesData("testing/junit-run.txt", JUnitRuns.run("com.example.testing.CheckoutAuditTest"));
    }

    @Test
    @DisplayName("wasWoven fails for a class that no weave names, and says why")
    void wasWovenFailsForAClassNoWeaveNames() {
        final WeaveResult result = Weaving.of(CheckoutAudit.class).weave(Cart.class);

        assertThat(result.wasWoven()).isFalse();
        assertThatThrownBy(() -> assertThatWoven(result).wasWoven())
                .isInstanceOf(AssertionError.class)
                .satisfies(failure -> Diagnosing.assertMatchesData("testing/was-not-woven.txt",
                        failure.getMessage() + "\n"));
    }

    @Test
    @DisplayName("without @Weaves, JUnit cannot resolve the Weaving parameter")
    void withoutWeavesTheParameterIsNotResolved() {
        Diagnosing.assertMatchesData("testing/no-weaves.txt",
                JUnitRuns.run(TestAWeaveWithJunitTest.NoWeaves.class.getName()));
    }

    @Test
    @DisplayName("the weave changes nothing else: the method currency() keeps its body")
    void currencyKeepsItsBody() {
        assertThatWoven(Weaving.of(CheckoutAudit.class).weave(com.example.testing.Checkout.class))
                .wasWoven()
                .preservesUntargetedMethods("total")
                .hasMethod("beforeTotal", "(Lcom/example/testing/Cart;)V");
    }

    @Test
    @DisplayName("weaving a copy leaves the Checkout of the test class path unwoven")
    void theLoadedCheckoutStaysUnwoven() {
        Weaving.of(CheckoutAudit.class).weave(com.example.testing.Checkout.class);
        AuditTrail.clear();

        assertThat(new com.example.testing.Checkout().total(new Cart(java.util.List.of(250, 1000)))).isEqualTo(1250);
        assertThat(AuditTrail.entries()).isEmpty();
    }

    /** A test class that asks for a {@code Weaving} and declares no {@code @Weaves}. */
    @org.junit.jupiter.api.extension.ExtendWith(de.splatgames.aether.weaver.testkit.WeaverExtension.class)
    static class NoWeaves {

        @Test
        void auditsEveryTotal(final Weaving weaving) {
            weaving.weave(com.example.testing.Checkout.class);
        }
    }
}
