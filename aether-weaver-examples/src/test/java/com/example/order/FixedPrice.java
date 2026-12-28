// @start region="when-several-weaves-meet-fixed"
package com.example.order;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, priority = 0)
public final class FixedPrice {

    @Redirect(method = "total(String)",
            at = @At(value = Point.INVOKE, target = "PriceList.price"))
    static long fixedPrice(PriceList prices, String item) {
        return 500;
    }
}
// @end
