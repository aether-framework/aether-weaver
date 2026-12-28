package com.example.reference.selectors;

import com.example.reference.handlers.Cart;
import com.example.reference.handlers.Checkout;
import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.callback.ReturnableCallback;

@Weave(Checkout.class)
public final class DescriptorSelector {

    @Inject(method = "desc:com/example/reference/handlers/Checkout.total(Lcom/example/reference/handlers/Cart;)I",
            at = @At(Point.HEAD))
    private void refuseEmpty(Cart cart, ReturnableCallback<Integer> callback) {
        if (cart.items().isEmpty()) {
            callback.cancel(-1);
        }
    }
}
