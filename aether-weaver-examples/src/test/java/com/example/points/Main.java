// @start region="inject-at-a-call-a-field-or-a-throw-main"
package com.example.points;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        Checkout checkout = new Checkout();
        System.out.println(checkout.total(new Cart("Ada", List.of("apple", "bread"))));
        try {
            checkout.total(new Cart("Bob", List.of()));
        } catch (IllegalArgumentException refused) {
            System.out.println(refused.getMessage());
        }
        System.out.println(checkout.cheaper("bread", "apple"));
    }
}
// @end
