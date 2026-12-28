// @start region="weave-without-new-members-weave"
package com.example.statics;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, kind = Weave.Kind.STATIC)
public final class CheckoutTrace {

    private static int calls;

    @Inject(method = "total(long)", at = @At(Point.HEAD))
    public static void beforeTotal(long cents) {
        calls++;
        System.out.println("total(" + cents + "), call " + calls);
    }
}
// @end
