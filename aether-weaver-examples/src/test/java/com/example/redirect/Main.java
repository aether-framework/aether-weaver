// @start region="replace-a-call-or-a-field-access-main"
package com.example.redirect;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        Checkout checkout = new Checkout();
        checkout.setDiscount(100);
        System.out.println(checkout.total(new Cart("Ada", List.of("apple", "bread"))));
    }
}
// @end
