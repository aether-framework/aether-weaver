// @start region="weave-at-load-time-with-the-agent-weave"
package com.example.loadtime;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, tags = "audit")
public final class CheckoutLog {

    @Inject(method = "total()", at = @At(Point.HEAD))
    void beforeTotal() {
        System.out.println("total() was called");
    }
}
// @end
