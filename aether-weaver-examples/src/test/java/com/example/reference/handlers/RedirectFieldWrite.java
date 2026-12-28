package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class RedirectFieldWrite {

    @Redirect(method = "grant(int)", at = @At(value = Point.FIELD, target = "discount", access = At.Access.PUT))
    private static void refuseDiscount(Checkout checkout, int amount) {
        HandlerTrace.add("refused " + amount);
    }
}
