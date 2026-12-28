// @start region="weave-without-new-members-checkout"
package com.example.statics;

public class Checkout {

    private final String currency;

    public Checkout(String currency) {
        this.currency = currency;
    }

    public String total(long cents) {
        return cents / 100 + " " + currency;
    }
}
// @end
