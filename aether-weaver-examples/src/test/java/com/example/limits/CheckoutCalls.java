// @start region="limits-of-weaving-calls-weave"
package com.example.limits;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutCalls {

    @Inject(method = "total()", at = @At(Point.HEAD))
    void countTotal() {
        CallCount.total();
    }
}
// @end
