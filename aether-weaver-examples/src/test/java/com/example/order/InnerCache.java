// @start region="when-several-weaves-meet-inner"
package com.example.order;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.Wrap;
import de.splatgames.aether.weaver.api.callback.Operation;

@Weave(value = Checkout.class, priority = 0)
public final class InnerCache {

    @Wrap(method = "total(String)",
            at = @At(value = Point.INVOKE, target = "PriceList.price"))
    static long innerPrice(PriceList prices, String item, Operation<Long> price) {
        System.out.println("InnerCache before, priority 0");
        long cents = price.call(prices, item);
        System.out.println("InnerCache after");
        return cents;
    }
}
// @end
