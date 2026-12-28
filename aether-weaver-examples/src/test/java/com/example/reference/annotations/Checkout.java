package com.example.reference.annotations;

public class Checkout {

    private int discount;
    private final String currency = "EUR";

    public int total(int sum) {
        if (sum > 100) {
            return 100;
        }
        return sum - this.discount;
    }

    public void reject() {
        throw new IllegalStateException("closed");
    }

    public String currency() {
        return this.currency;
    }
}
