    @Inject(method = "total(Cart)", at = @At(Point.HEAD))
    private void freeWhenEmpty(Cart cart, ReturnableCallback<Integer> callback) {
        if (cart.prices().isEmpty()) {
            callback.cancel(0);
        }
    }

    @Inject(method = "total(Cart)", at = @At(Point.RETURN))
    private void discountLargeCarts(Cart cart, ReturnableCallback<Integer> callback) {
        if (cart.prices().size() >= 3) {
            callback.cancel(callback.value() * 9 / 10);
        }
    }
}
