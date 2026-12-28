// @start region="extend-injector-weave"
package com.example.extend;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, kind = Weave.Kind.STATIC)
public final class CheckoutTrace {

    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    public static void trace() {
    }
}
// @end
