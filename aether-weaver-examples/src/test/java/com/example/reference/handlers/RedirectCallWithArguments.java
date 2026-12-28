package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class RedirectCallWithArguments {

    @Redirect(method = "total(Cart)", at = @At(value = Point.INVOKE, target = "PriceList.price"))
    private static int bulkPrice(PriceList prices, String item, Cart cart) {
        return cart.items().size() > 2 ? 1 : prices.price(item);
    }
}
