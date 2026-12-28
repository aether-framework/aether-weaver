package com.example.reference.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class InvokeAfterPoint {

    @Inject(method = "total(Cart)", at = @At(value = Point.INVOKE_AFTER, target = "PriceList.price"))
    private void record() {
        PointTrace.add("INVOKE_AFTER");
    }
}
