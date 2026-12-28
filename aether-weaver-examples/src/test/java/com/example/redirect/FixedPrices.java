// @start region="replace-a-call-or-a-field-access-weave"
package com.example.redirect;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class FixedPrices {

    @Redirect(method = "total(Cart)",
              at = @At(value = Point.INVOKE, target = "PriceList.priceOf"))
    private static int fixedPrice(PriceList prices, String item) {
        System.out.println("fixed price for " + item);
        return 200;
    }
}
// @end
