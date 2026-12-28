package com.example.reference.points;

public class PriceList {

    public int price(String item) {
        PointTrace.add("price " + item);
        return item.length();
    }
}
