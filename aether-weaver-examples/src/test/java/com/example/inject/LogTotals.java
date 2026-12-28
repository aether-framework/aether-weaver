// @start region="run-code-when-a-method-starts-or-returns-weave"
package com.example.inject;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class LogTotals {

    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    private void starts(Cart cart) {
        System.out.println("total() starts for " + cart.customer());
    }

    @Inject(method = "total(Cart)", at = @At(Point.RETURN))
    private void returns() {
        System.out.println("total() returns");
    }

    @Inject(method = "total(Cart)", at = @At(Point.TAIL))
    private void returnsAtTheEnd() {
        System.out.println("total() returns at its last return");
    }
}
// @end
