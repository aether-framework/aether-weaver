package com.example.diagnose;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        System.out.println(new Checkout().total(new Cart(List.of("tea", "milk"))));
    }
}
