// @start region="when-several-weaves-meet-outer"
package com.example.order;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.Wrap;
import de.splatgames.aether.weaver.api.callback.Operation;

@Weave(value = Checkout.class, priority = 10)
public final class OuterTimer {

    @Wrap(method = "total(String)",
            at = @At(value = Point.INVOKE, target = "PriceList.price"))
    static long outerPrice(PriceList prices, String item, Operation<Long> price) {
        System.out.println("OuterTimer before, priority 10");
        long cents = price.call(prices, item);
        System.out.println("OuterTimer after");
        return cents;
    }
}
// @end
