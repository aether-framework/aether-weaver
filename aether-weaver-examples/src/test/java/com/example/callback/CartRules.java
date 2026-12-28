// @start region="return-early-or-change-the-result-weave"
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
// @end

// @start region="return-early-or-change-the-result-weave-value"
    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    private void freeWhenEmpty(Cart cart, ReturnableCallback<Integer> callback) {
        if (cart.prices().isEmpty()) {
            callback.cancel(0);
        }
    }

    @Inject(method = "total(Cart)", at = @At(Point.RETURN))
    private void discountLargeCarts(Cart cart, ReturnableCallback<Integer> callback) {
        if (cart.prices().size() >= 3) {
            callback.cancel(callback.value() * 9 / 10);
        }
    }
}
// @end
