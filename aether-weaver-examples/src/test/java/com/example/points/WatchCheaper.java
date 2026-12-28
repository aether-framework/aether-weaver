// @start region="inject-at-a-call-a-field-or-a-throw-ordinal"
package com.example.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Slice;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class WatchCheaper {

    @Inject(method = "cheaper(String, String)",
            at = @At(value = Point.INVOKE, target = "PriceList.priceOf", ordinal = 1))
    private void secondLookup() {
        System.out.println("  second call, chosen by ordinal");
    }

    @Inject(method = "cheaper(String, String)",
            slice = @Slice(from = @At(value = Point.INVOKE, target = "PriceList.priceOf",
                                      ordinal = 1)),
            at = @At(value = Point.INVOKE, target = "PriceList.priceOf"))
    private void lookupsInSlice() {
        System.out.println("  second call, chosen by the slice");
    }
}
// @end
