package com.example.reference.handlers;

public class Checkout {

    private final PriceList prices;
    private int discount;

    public Checkout(PriceList prices) {
        this.prices = prices;
    }

    public void grant(int amount) {
        this.discount = amount;
    }

    public int total(Cart cart) {
        int sum = 0;
        for (String item : cart.items()) {
            sum += this.prices.price(item);
        }
        Receipt receipt = new Receipt(sum - this.discount);
        return receipt.amount();
    }

    public String label(Cart cart) {
        return Checkout.currency() + " " + total(cart);
    }

    public static String currency() {
        return "EUR";
    }
}
