// @start region="use-private-members-shadow"
package com.example.members;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Shadow;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutAudit {

    @Shadow
    private int discountPercent;

    @Shadow
    private String format(long cents) {
        throw new AssertionError("replaced by the method of Checkout");
    }

    @Inject(method = "total(long)", at = @At(Point.HEAD))
    void beforeTotal(long cents) {
        System.out.println("list price " + format(cents)
                + ", discount " + discountPercent + " %");
    }
}
// @end
