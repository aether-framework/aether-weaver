// @start region="add-fields-constant"
package com.example.add;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class CheckoutBanner {

    public static final String SHOP = "Corner Shop";

    @Inject(method = "total(long)", at = @At(Point.HEAD))
    void printBanner(long cents) {
        System.out.println(SHOP);
    }
}
// @end
