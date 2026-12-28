// @start region="attach-the-agent-to-a-running-jvm-static"
package com.example.attach;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, kind = Weave.Kind.STATIC)
public final class CheckoutTrace {

    @Inject(method = "total()", at = @At(Point.HEAD))
    static void beforeTotal() {
        System.out.println("total() was called");
    }
}
// @end
