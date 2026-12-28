// @start region="inject-at-a-call-a-field-or-a-throw-weave"
package com.example.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class WatchTotal {

    @Inject(method = "total(Cart)",
            at = @At(value = Point.INVOKE, target = "PriceList.priceOf"))
    private void beforeLookup() {
        System.out.println("  before the call");
    }

    @Inject(method = "total(Cart)",
            at = @At(value = Point.INVOKE_AFTER, target = "PriceList.priceOf"))
    private void afterLookup() {
        System.out.println("  after the call");
    }
// @end

// @start region="inject-at-a-call-a-field-or-a-throw-weave-more"
    @Inject(method = "total(Cart)",
            at = @At(value = Point.FIELD, target = "discountPercent", access = At.Access.GET))
    private void beforeDiscount() {
        System.out.println("  reading discountPercent");
    }

    @Inject(method = "total(Cart)", at = @At(value = Point.NEW, target = "Receipt"))
    private void beforeReceipt() {
        System.out.println("  creating the receipt");
    }

    @Inject(method = "total(Cart)", at = @At(value = Point.CONSTANT, target = "int:100"))
    private void beforeCurrency() {
        System.out.println("  loading the constant 100");
    }

    @Inject(method = "total(Cart)", at = @At(value = Point.THROW))
    private void beforeThrow(Cart cart) {
        System.out.println("  refusing the cart of " + cart.customer());
    }
}
// @end
