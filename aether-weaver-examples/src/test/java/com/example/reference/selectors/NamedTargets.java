package com.example.reference.selectors;

import com.example.reference.handlers.Checkout;
import com.example.reference.handlers.HandlerTrace;
import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class NamedTargets {

    @Inject(method = "total(Cart)", at = @At(value = Point.INVOKE, target = "#price"))
    private void beforePrice() {
        HandlerTrace.add("#price");
    }

    @Inject(method = "grant(int)",
            at = @At(value = Point.FIELD, target = "Checkout.discount", access = At.Access.PUT))
    private void beforeDiscount(int amount) {
        HandlerTrace.add("Checkout.discount " + amount);
    }
}
