package com.example.model;

public class Main {

    public static void main(String[] args) {
        Checkout first = new Checkout();
        Checkout second = new Checkout();
        System.out.println(first.pay(500));
        System.out.println(first.pay(250));
        System.out.println(second.pay(100));
    }
}
