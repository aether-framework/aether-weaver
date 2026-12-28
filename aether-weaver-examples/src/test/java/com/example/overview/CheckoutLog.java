// @start region="what-instance-weave"
package com.example.overview;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutLog {

    private int calls;

    @Inject(method = "total()", at = @At(Point.HEAD))
    void beforeTotal() {
        calls++;
        System.out.println("total() call " + calls);
    }
}
// @end
