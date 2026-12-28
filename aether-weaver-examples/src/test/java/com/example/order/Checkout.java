// @start region="when-several-weaves-meet-checkout"
package com.example.order;

public class Checkout {

    private final PriceList prices = new PriceList();

    public String total(String item) {
        long cents = prices.price(item);
        return cents / 100 + " EUR";
    }
}
// @end
