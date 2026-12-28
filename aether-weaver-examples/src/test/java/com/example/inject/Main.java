// @start region="run-code-when-a-method-starts-or-returns-main"
package com.example.inject;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        Checkout checkout = new Checkout();
        System.out.println(checkout.total(new Cart("Ada", List.of(250, 1000))));
        System.out.println(checkout.total(new Cart("Bob", List.of())));
    }
}
// @end
