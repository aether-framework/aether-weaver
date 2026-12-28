package com.example.reference.points;

public class Checkout {

    private final PriceList prices;
    private int discount;

    public Checkout(PriceList prices) {
        this.prices = prices;
    }

    public int total(Cart cart) {
        if (cart == null) {
            throw new IllegalArgumentException("no cart");
        }
        int sum = 0;
        for (String item : cart.items()) {
            sum += this.prices.price(item);
        }
        if (sum > 100) {
            return 100;
        }
        int amount = sum - this.discount;
        Receipt receipt = new Receipt(amount);
        return receipt.amount();
    }
}
