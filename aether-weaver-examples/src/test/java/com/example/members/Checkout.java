// @start region="use-private-members-checkout"
package com.example.members;

public class Checkout {

    private int discountPercent = 10;

    public String total(long cents) {
        return format(cents - cents * discountPercent / 100);
    }

    private String format(long cents) {
        return cents / 100 + "." + String.format("%02d", cents % 100) + " EUR";
    }
}
// @end
