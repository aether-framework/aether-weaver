package com.example.loader.plugin;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, kind = Weave.Kind.STATIC)
public final class CheckoutAudit {

    @Inject(method = "total()", at = @At(Point.RETURN))
    static void afterTotal() {
        System.out.println("total() returned");
    }
}
