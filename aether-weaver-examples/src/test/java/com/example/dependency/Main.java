package com.example.dependency;

import com.example.dependency.shop.Checkout;

public class Main {

    public static void main(String[] args) {
        System.out.println(new Checkout().total());
    }
}
