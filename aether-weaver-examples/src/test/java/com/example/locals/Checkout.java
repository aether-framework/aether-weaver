// @start region="read-and-change-local-variables-checkout"
package com.example.locals;

import java.util.ArrayList;
import java.util.List;

public class Checkout {

    private final List<String> customers = new ArrayList<>();

    public int total(Cart cart) {
        int sum = 0;
        for (int price : cart.prices()) {
            sum += price;
        }
        int shipping = sum >= 5000 ? 0 : 490;
        customers.add(cart.customer());
        return sum + shipping;
    }

    public List<String> customers() {
        return List.copyOf(customers);
    }
}
// @end
