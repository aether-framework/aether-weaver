package com.example.manifest;

public class Checkout {

    private final PriceList prices = new PriceList();

    public String total(String item) {
        return prices.priceOf(item) + " EUR";
    }
}
