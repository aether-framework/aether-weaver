// @start region="wrap-a-call-main"
package com.example.wrap;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        Checkout checkout = new Checkout();
        System.out.println(checkout.total(new Cart("Ada", List.of("apple", "free bag", "bread"))));
    }
}
// @end
