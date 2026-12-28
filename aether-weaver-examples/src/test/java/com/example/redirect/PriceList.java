package com.example.redirect;

public class PriceList {

    public int priceOf(String item) {
        System.out.println("price list asked for " + item);
        return item.equals("bread") ? 250 : 100;
    }
}
