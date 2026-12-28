// @start region="return-early-or-change-the-result-checkout"
package com.example.callback;

public class Checkout {

    public int total(Cart cart) {
        System.out.println("adding up " + cart.prices().size() + " prices");
        int sum = 0;
        for (int price : cart.prices()) {
            sum += price;
        }
        return sum;
    }

    public void pay(Cart cart) {
        System.out.println("charging " + cart.customer() + " " + total(cart));
    }
}
// @end
