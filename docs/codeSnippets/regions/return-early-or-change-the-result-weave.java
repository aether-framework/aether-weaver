package com.example.callback;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.callback.Callback;
import de.splatgames.aether.weaver.api.callback.ReturnableCallback;

@Weave(Checkout.class)
public final class CartRules {

    @Inject(method = "pay(Cart)", at = @At(Point.HEAD))
    private void refuseEmpty(Cart cart, Callback callback) {
        if (cart.prices().isEmpty()) {
            callback.cancel();
            System.out.println("refused an empty cart of " + cart.customer());
        }
    }
