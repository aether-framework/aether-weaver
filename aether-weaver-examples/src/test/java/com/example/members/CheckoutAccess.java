// @start region="use-private-members-accessor"
package com.example.members;

import de.splatgames.aether.weaver.api.Accessor;
import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Invoker;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public abstract class CheckoutAccess {

    @Accessor
    public abstract int getDiscountPercent();

    @Accessor("discountPercent")
    public abstract void changeDiscount(int percent);

    @Invoker
    public abstract String callFormat(long cents);

    @Inject(method = "total(long)", at = @At(Point.HEAD))
    void capDiscount(long cents) {
        if (getDiscountPercent() > 5) {
            changeDiscount(5);
            System.out.println("discount capped, list price "
                    + callFormat(cents));
        }
    }
}
// @end
