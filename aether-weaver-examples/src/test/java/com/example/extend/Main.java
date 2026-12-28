package com.example.extend;

import java.util.List;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        System.out.println(new Checkout().total(new Cart(List.of(250, 1000))));
    }
}
