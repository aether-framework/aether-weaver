// @start region="wrap-a-call-weave"
package com.example.wrap;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.Wrap;
import de.splatgames.aether.weaver.api.callback.Operation;

@Weave(Checkout.class)
public final class RetryPrices {

    @Wrap(method = "total(Cart)",
          at = @At(value = Point.INVOKE, target = "PriceList.priceOf"))
    private static int retryOnce(PriceList prices, String item, Operation<Integer> lookup) {
        if (item.startsWith("free ")) {
            return 0;
        }
        try {
            return lookup.call(prices, item);
        } catch (IllegalStateException busy) {
            System.out.println("retrying " + item + " after: " + busy.getMessage());
            return lookup.call(prices, item);
        }
    }
}
// @end
