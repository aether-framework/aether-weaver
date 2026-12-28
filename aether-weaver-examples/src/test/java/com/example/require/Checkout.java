// @start region="fail-when-nothing-matches-checkout"
package com.example.require;

public class Checkout {

    private final PriceList prices = new PriceList();

    public String total(String first, String second) {
        long cents = prices.price(first) + prices.price(second);
        return cents / 100 + " EUR";
    }
}
// @end
