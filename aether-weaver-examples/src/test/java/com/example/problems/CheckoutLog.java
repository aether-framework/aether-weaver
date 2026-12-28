// @start region="weave-declaration-problems-weave"
package com.example.problems;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutLog {

    @Inject(method = "total(String)", at = @At(Point.HEAD))
    void beforeTotal(String item) {
        System.out.println("total of " + item);
    }
}
// @end
