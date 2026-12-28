package com.example.diagnose;

public class PriceList {

    public int priceOf(String item) {
        return lookUp(item);
    }

    public int lookUp(String item) {
        return item.length() * 100;
    }
}
