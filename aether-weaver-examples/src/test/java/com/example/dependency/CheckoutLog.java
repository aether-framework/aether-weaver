// @start region="weave-the-classes-of-a-dependency-weave"
package com.example.dependency;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import com.example.dependency.shop.Checkout;

@Weave(Checkout.class)
public final class CheckoutLog {

    @Inject(method = "total()", at = @At(Point.HEAD))
    void beforeTotal() {
        System.out.println("total() was called");
    }
}
// @end
