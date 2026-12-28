// @start region="select-the-method-to-change-checkout"
package com.example.selectors;

public class Checkout {

    private final PriceList prices = new PriceList();

    public int total(String item, int quantity) {
        return prices.priceOf(item, quantity);
    }
}
// @end
