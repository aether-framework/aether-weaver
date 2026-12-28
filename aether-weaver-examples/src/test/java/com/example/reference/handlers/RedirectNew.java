package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class RedirectNew {

    @Redirect(method = "total(Cart)", at = @At(value = Point.NEW, target = "Receipt"))
    private static Receipt rounded(int amount) {
        return new Receipt(amount / 10 * 10);
    }
}
