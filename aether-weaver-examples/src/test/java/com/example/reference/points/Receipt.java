package com.example.reference.points;

public class Receipt {

    private final int amount;

    public Receipt(int amount) {
        PointTrace.add("receipt " + amount);
        this.amount = amount;
    }

    public int amount() {
        return this.amount;
    }
}
