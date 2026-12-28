package com.example.reference.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Slice;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class SlicedReturn {

    @Inject(method = "total(Cart)", slice = @Slice(), at = @At(Point.RETURN))
    private void record() {
        PointTrace.add("SLICED RETURN");
    }
}
