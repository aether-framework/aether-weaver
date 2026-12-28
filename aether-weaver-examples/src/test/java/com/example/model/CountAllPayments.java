// @start region="how-a-weave-becomes-part-of-its-target-static"
package com.example.model;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, kind = Weave.Kind.STATIC)
public final class CountAllPayments {

    private static int payments;

    @Inject(method = "pay(int)", at = @At(Point.HEAD))
    public static void count(int cents) {
        payments++;
        System.out.println("payment " + payments + " of all checkouts");
    }
}
// @end
