@ExtendWith(WeaverExtension.class)
@Weaves(CheckoutAudit.class)
class CheckoutAuditTest {

    @Test
    void auditsEveryTotal(Weaving weaving) {
        WeaveResult result = weaving.weave(Checkout.class);

        AuditTrail.clear();
        assertThatWoven(result)
                .wasWoven()
                .reportsNothing(Severity.WARNING)
                .satisfiesEveryInvariant()
                .preservesUntargetedMethods("total")
                .loadsAndRuns(type -> {
                    Object checkout =
                            type.getDeclaredConstructor().newInstance();
                    Object sum = type.getMethod("total", Cart.class)
                            .invoke(checkout, new Cart(List.of(250, 1000)));
                    assertThat(sum).isEqualTo(1250);
                });
        assertThat(AuditTrail.entries()).containsExactly("total of 2 items");
    }
}
