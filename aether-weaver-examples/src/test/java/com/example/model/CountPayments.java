// @start region="how-a-weave-becomes-part-of-its-target-instance"
package com.example.model;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CountPayments {

    private int payments;

    @Inject(method = "pay(int)", at = @At(Point.HEAD))
    private void count(int cents) {
        payments++;
        System.out.println("payment " + payments + " of this checkout");
    }
}
// @end
