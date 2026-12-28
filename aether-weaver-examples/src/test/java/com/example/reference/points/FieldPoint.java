package com.example.reference.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class FieldPoint {

    @Inject(method = "total(Cart)", at = @At(value = Point.FIELD, target = "discount", access = At.Access.GET))
    private void record() {
        PointTrace.add("FIELD");
    }
}
