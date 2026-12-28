// @start region="attach-the-agent-to-a-running-jvm-instance"
package com.example.attach;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutLog {

    @Inject(method = "total()", at = @At(Point.HEAD))
    void beforeTotal() {
        System.out.println("total() was called");
    }
}
// @end
