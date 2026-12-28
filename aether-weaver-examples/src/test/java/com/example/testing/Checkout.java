package com.example.testing;

public class Checkout {

    public int total(Cart cart) {
        int sum = 0;
        for (int price : cart.pricesInCents()) {
            sum += price;
        }
        return sum;
    }

    public String currency() {
        return "EUR";
    }
}
