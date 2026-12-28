// @start region="extend-point-weave"
package com.example.extend;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutExitLog {

    @Inject(method = "total(Cart)", at = @At(custom = "shop:LAST_RETURN"))
    void beforeLastReturn(Cart cart) {
        System.out.println("total() leaves by its last return");
    }
}
// @end
