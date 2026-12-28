// @start region="read-and-change-local-variables-main"
package com.example.locals;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        Checkout checkout = new Checkout();
        System.out.println(checkout.total(new Cart("Ada", List.of(1000, 200))));
        System.out.println(checkout.total(new Cart("Bob", List.of(1000, 200))));
    }
}
// @end
