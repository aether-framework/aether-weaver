// @start region="select-the-method-to-change-pricelist"
package com.example.selectors;

public class PriceList {

    public int priceOf(String item) {
        return item.equals("bread") ? 250 : 100;
    }

    public int priceOf(String item, int quantity) {
        return priceOf(item) * quantity;
    }
}
// @end
