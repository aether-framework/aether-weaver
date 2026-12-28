package com.example.inject;

public class Checkout {

    public int total(Cart cart) {
        if (cart.prices().isEmpty()) {
            return 0;
        }
        int sum = 0;
        for (int price : cart.prices()) {
            sum += price;
        }
        return sum;
    }

    public int refund(Cart cart) {
        throw new UnsupportedOperationException("no refunds");
    }
}
