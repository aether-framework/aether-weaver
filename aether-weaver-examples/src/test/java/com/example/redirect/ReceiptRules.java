// @start region="replace-a-call-or-a-field-access-others"
package com.example.redirect;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

import java.util.Locale;

@Weave(Checkout.class)
public final class ReceiptRules {

    @Redirect(method = "total(Cart)",
              at = @At(value = Point.FIELD, target = "discount", access = At.Access.GET))
    private static int noDiscount(Checkout checkout) {
        return 0;
    }

    @Redirect(method = "setDiscount(int)",
              at = @At(value = Point.FIELD, target = "discount", access = At.Access.PUT))
    private static void ignoreDiscount(Checkout checkout, int cents) {
        System.out.println("discount of " + cents + " ignored");
    }

    @Redirect(method = "total(Cart)", at = @At(value = Point.NEW, target = "Receipt"))
    private static Receipt receiptInCents(String customer, int cents) {
        return new Receipt(customer.toUpperCase(Locale.ROOT), cents);
    }
}
// @end
