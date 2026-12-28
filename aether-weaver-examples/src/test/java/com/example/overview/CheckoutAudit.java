// @start region="what-static-weave"
package com.example.overview;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, kind = Weave.Kind.STATIC)
public final class CheckoutAudit {

    @Inject(method = "total()", at = @At(Point.HEAD))
    public static void beforeTotal() {
        System.out.println("audit: total()");
    }
}
// @end
