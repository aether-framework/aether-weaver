// @start region="add-fields-checkout"
package com.example.add;

public class Checkout {

    private final String currency;
    private int count;

    public Checkout(String currency) {
        this.currency = currency;
    }

    public String total(long cents) {
        count++;
        return cents / 100 + " " + currency;
    }
}
// @end
