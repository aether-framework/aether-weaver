// @start region="return-early-or-change-the-result-main"
package com.example.callback;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        Checkout checkout = new Checkout();
        checkout.pay(new Cart("Ada", List.of(1000, 500, 500)));
        checkout.pay(new Cart("Bob", List.of(700)));
        checkout.pay(new Cart("Cleo", List.of()));
        System.out.println(checkout.total(new Cart("Dan", List.of())));
    }
}
// @end
