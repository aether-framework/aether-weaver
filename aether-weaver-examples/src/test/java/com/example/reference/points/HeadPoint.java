package com.example.reference.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class HeadPoint {

    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    private void record() {
        PointTrace.add("HEAD");
    }
}
