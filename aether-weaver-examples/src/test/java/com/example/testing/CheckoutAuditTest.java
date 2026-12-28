package com.example.testing;

import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.WeaverExtension;
import de.splatgames.aether.weaver.testkit.Weaves;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static de.splatgames.aether.weaver.testkit.WovenAssert.assertThatWoven;
import static org.assertj.core.api.Assertions.assertThat;

// @start region="test-a-weave-test"
@ExtendWith(WeaverExtension.class)
@Weaves(CheckoutAudit.class)
class CheckoutAuditTest {

    @Test
    void auditsEveryTotal(Weaving weaving) {
        WeaveResult result = weaving.weave(Checkout.class);

        AuditTrail.clear();
        assertThatWoven(result)
                .wasWoven()
                .reportsNothing(Severity.WARNING)
                .satisfiesEveryInvariant()
                .preservesUntargetedMethods("total")
                .loadsAndRuns(type -> {
                    Object checkout =
                            type.getDeclaredConstructor().newInstance();
                    Object sum = type.getMethod("total", Cart.class)
                            .invoke(checkout, new Cart(List.of(250, 1000)));
                    assertThat(sum).isEqualTo(1250);
                });
        assertThat(AuditTrail.entries()).containsExactly("total of 2 items");
    }
}
// @end
