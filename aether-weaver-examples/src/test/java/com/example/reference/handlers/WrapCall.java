package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.Wrap;
import de.splatgames.aether.weaver.api.callback.Operation;

@Weave(Checkout.class)
public final class WrapCall {

    @Wrap(method = "total(Cart)", at = @At(value = Point.INVOKE, target = "PriceList.price"))
    private static int doubled(PriceList prices, String item, Operation<Integer> operation) {
        return 2 * operation.call(prices, item);
    }
}
