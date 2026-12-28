package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class RedirectFieldRead {

    @Redirect(method = "total(Cart)", at = @At(value = Point.FIELD, target = "discount", access = At.Access.GET))
    private static int noDiscount(Checkout checkout) {
        return 0;
    }
}
