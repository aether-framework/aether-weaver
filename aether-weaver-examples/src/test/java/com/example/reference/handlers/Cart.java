package com.example.reference.handlers;

import java.util.List;

public class Cart {

    private final List<String> items;

    public Cart(List<String> items) {
        this.items = List.copyOf(items);
    }

    public List<String> items() {
        return this.items;
    }
}
