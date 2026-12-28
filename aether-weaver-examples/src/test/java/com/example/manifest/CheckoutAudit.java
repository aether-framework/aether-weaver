// @start region="weave-manifest-weave"
package com.example.manifest;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Unique;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, priority = 10, tags = "audit")
public final class CheckoutAudit {

    @Unique
    private int totals;

    @Inject(method = "total(String)", at = @At(Point.HEAD))
    void countTotal() {
        totals++;
    }

    @Inject(method = "total(String)", at = @At(Point.RETURN), require = 1)
    void afterTotal() {
        System.out.println("totals so far: " + totals);
    }
}
// @end
