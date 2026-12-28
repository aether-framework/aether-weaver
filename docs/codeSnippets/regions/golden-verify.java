private static final GoldenFiles GOLDEN =
        GoldenFiles.in(Path.of("src", "test", "golden"));

@Test
void matchesTheReviewedBytecode(Weaving weaving) {
    GOLDEN.verify("checkout-audited", weaving.weave(Checkout.class));
}
