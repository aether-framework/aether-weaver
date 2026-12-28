// @start region="when-several-weaves-meet-sale"
package com.example.order;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, priority = 5)
public final class SalePrice {

    @Redirect(method = "total(String)",
            at = @At(value = Point.INVOKE, target = "PriceList.price"))
    static long salePrice(PriceList prices, String item) {
        return 900;
    }
}
// @end
