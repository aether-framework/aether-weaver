// @start region="fail-when-nothing-matches-weave"
package com.example.require;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class PriceLookups {

    @Inject(method = "total(String,String)",
            at = @At(value = Point.INVOKE, target = "PriceList.price"),
            require = 2, allow = 2)
    void beforeLookup(String first, String second) {
        System.out.println("price lookup in total(" + first + ", " + second + ")");
    }
}
// @end
