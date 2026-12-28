package com.example.dependency.shop;

public class Checkout {

    public String total() {
        return new PriceList().price("coffee");
    }
}
