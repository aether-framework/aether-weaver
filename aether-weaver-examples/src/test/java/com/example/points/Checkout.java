// @start region="inject-at-a-call-a-field-or-a-throw-checkout"
package com.example.points;

public class Checkout {

    private final PriceList prices = new PriceList();
    private int discountPercent = 10;

    public Receipt total(Cart cart) {
        if (cart.items().isEmpty()) {
            throw new IllegalArgumentException("empty cart");
        }
        int sum = 0;
        for (String item : cart.items()) {
            sum += prices.priceOf(item);
        }
        sum -= sum * discountPercent / 100;
        return new Receipt(cart.customer(), sum, "EUR");
    }

    public String cheaper(String first, String second) {
        int a = prices.priceOf(first);
        int b = prices.priceOf(second);
        return a <= b ? first : second;
    }

    public int quickTotal(Cart cart) {
        return cart.items().stream().mapToInt(prices::priceOf).sum();
    }
}
// @end
