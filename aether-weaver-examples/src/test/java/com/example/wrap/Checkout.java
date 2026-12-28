// @start region="wrap-a-call-checkout"
package com.example.wrap;

public class Checkout {

    private final PriceList prices = new PriceList();

    public int total(Cart cart) {
        int sum = 0;
        for (String item : cart.items()) {
            sum += prices.priceOf(item);
        }
        return sum;
    }
}
// @end
