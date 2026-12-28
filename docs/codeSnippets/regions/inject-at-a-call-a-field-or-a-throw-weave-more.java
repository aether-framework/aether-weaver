    @Inject(method = "total(Cart)",
            at = @At(value = Point.FIELD, target = "discountPercent", access = At.Access.GET))
    private void beforeDiscount() {
        System.out.println("  reading discountPercent");
    }

    @Inject(method = "total(Cart)", at = @At(value = Point.NEW, target = "Receipt"))
    private void beforeReceipt() {
        System.out.println("  creating the receipt");
    }

    @Inject(method = "total(Cart)", at = @At(value = Point.CONSTANT, target = "int:100"))
    private void beforeConstant() {
        System.out.println("  loading the constant 100");
    }

    @Inject(method = "total(Cart)", at = @At(value = Point.THROW))
    private void beforeThrow(Cart cart) {
        System.out.println("  refusing the cart of " + cart.customer());
    }
}
