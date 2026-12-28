// @start region="test-a-weave-weave"
package com.example.testing;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutAudit {

    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    void beforeTotal(Cart cart) {
        AuditTrail.record("total of " + cart.pricesInCents().size() + " items");
    }
}
// @end
