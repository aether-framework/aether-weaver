// @start region="select-the-method-to-change-call"
package com.example.selectors;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class LogCalls {

    @Inject(method = "total(String, int)",
            at = @At(value = Point.INVOKE, target = "PriceList.priceOf"))
    private void beforeLookup(String item, int quantity) {
        System.out.println("Checkout asks the price list");
    }
}
// @end
