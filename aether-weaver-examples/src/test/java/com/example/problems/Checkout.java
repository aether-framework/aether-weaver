// @start region="weave-declaration-problems-checkout"
package com.example.problems;

public class Checkout {

    private final PriceList prices = new PriceList();
    private int count;

    public String total(String item) {
        count++;
        long cents = prices.price(item);
        return cents / 100 + " EUR";
    }

    public String total(String item, int quantity) {
        count++;
        long cents = prices.price(item) * quantity;
        return cents / 100 + " EUR";
    }
}
// @end
