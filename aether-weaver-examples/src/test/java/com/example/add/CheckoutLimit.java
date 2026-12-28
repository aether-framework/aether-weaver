// @start region="add-fields-weave"
package com.example.add;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Unique;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutLimit {

    @Unique
    private int count;

    @Inject(method = "total(long)", at = @At(Point.HEAD))
    void countTotal(long cents) {
        count++;
        if (count > 2) {
            report();
        }
    }

    private void report() {
        System.out.println("total() call " + count + " is over the limit of 2");
    }
}
// @end
