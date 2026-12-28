// @start region="read-and-change-local-variables-weave"
package com.example.locals;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Local;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.callback.LocalIntRef;

@Weave(Checkout.class)
public final class FreeShipping {

    @Inject(method = "total(Cart)", at = @At(value = Point.INVOKE, target = "List.add"))
    private void adjustShipping(Cart cart,
                                @Local(name = "sum") int sum,
                                @Local(name = "shipping", mutable = true) LocalIntRef shipping) {
        System.out.println(cart.customer() + ": sum " + sum + ", shipping " + shipping.get());
        if (cart.customer().equals("Ada")) {
            shipping.set(0);
        }
    }
}
// @end
