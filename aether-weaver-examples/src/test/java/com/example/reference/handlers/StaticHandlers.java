package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, kind = Weave.Kind.STATIC)
public final class StaticHandlers {

    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    public static void count(Cart cart) {
        HandlerTrace.add("items " + cart.items().size());
    }
}
