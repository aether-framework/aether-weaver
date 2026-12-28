package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.callback.ReturnableCallback;

@Weave(Checkout.class)
public final class InjectHandlers {

    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    private void refuseEmpty(Cart cart, ReturnableCallback<Integer> callback) {
        if (cart.items().isEmpty()) {
            callback.cancel(-1);
        }
    }
}
