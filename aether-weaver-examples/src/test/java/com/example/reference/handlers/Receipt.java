package com.example.reference.handlers;

public class Receipt {

    private final int amount;

    public Receipt(int amount) {
        this.amount = amount;
    }

    public int amount() {
        return this.amount;
    }
}
