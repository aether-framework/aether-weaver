// @start region="add-extension-methods-cart"
package com.example.extension;

import java.util.ArrayList;
import java.util.List;

public class Cart {

    private final List<Long> prices = new ArrayList<>();

    public void add(long cents) {
        prices.add(cents);
    }

    public List<Long> prices() {
        return List.copyOf(prices);
    }
}
// @end
