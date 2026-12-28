package com.example.reference.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class ThrowPoint {

    @Inject(method = "total(Cart)", at = @At(Point.THROW))
    private void record() {
        PointTrace.add("THROW");
    }
}
