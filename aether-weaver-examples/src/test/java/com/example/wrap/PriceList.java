// @start region="wrap-a-call-pricelist"
package com.example.wrap;

public class PriceList {

    private int calls;

    public int priceOf(String item) {
        calls++;
        if (calls == 1) {
            throw new IllegalStateException("price list busy");
        }
        System.out.println("price list asked for " + item);
        return item.equals("bread") ? 250 : 100;
    }
}
// @end
