package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class RedirectStaticCall {

    @Redirect(method = "label(Cart)", at = @At(value = Point.INVOKE, target = "Checkout.currency()"))
    private static String dollars() {
        return "USD";
    }
}
