package com.example.reference.selectors;

import com.example.reference.handlers.Checkout;
import com.example.reference.handlers.HandlerTrace;
import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, kind = Weave.Kind.STATIC)
public final class StringConstant {

    @Inject(method = "currency()", at = @At(value = Point.CONSTANT, target = "string:EUR"))
    public static void beforeCurrency() {
        HandlerTrace.add("string:EUR");
    }
}
