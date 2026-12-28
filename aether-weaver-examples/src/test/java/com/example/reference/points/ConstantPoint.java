package com.example.reference.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class ConstantPoint {

    @Inject(method = "total(Cart)", at = @At(value = Point.CONSTANT, target = "int:100"))
    private void record() {
        PointTrace.add("CONSTANT");
    }
}
