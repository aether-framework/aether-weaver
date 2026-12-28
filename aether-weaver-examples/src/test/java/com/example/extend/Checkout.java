// @start region="extend-checkout"
package com.example.extend;

public class Checkout {

    public int total(Cart cart) {
        if (cart.pricesInCents().isEmpty()) {
            return 0;
        }
        int sum = 0;
        for (int price : cart.pricesInCents()) {
            sum += price;
        }
        return sum;
    }
}
// @end
