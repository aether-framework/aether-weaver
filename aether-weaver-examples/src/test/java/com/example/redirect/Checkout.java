// @start region="replace-a-call-or-a-field-access-checkout"
package com.example.redirect;

public class Checkout {

    private final PriceList prices = new PriceList();
    private int discount = 50;

    public Receipt total(Cart cart) {
        int sum = 0;
        for (String item : cart.items()) {
            sum += prices.priceOf(item);
        }
        return new Receipt(cart.customer(), sum - discount);
    }

    public void setDiscount(int cents) {
        this.discount = cents;
    }
}
// @end
