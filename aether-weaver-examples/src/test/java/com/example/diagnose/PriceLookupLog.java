// @start region="explain-weave"
package com.example.diagnose;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class PriceLookupLog {

    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    void start(Cart cart) {
        System.out.println("total of " + cart.items().size() + " items");
    }

    @Inject(method = "total(Cart)",
            at = @At(value = Point.INVOKE, target = "#priceOf"))
    void lookup(Cart cart) {
        System.out.println("price lookup");
    }
}
// @end
