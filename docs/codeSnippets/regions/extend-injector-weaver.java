public static Weaver traceWeaver() throws IOException {
    WeaveClass parsed =
            parse(CheckoutTrace.class, classFile(CheckoutTrace.class));
    WeaveClass traced =
            TraceDeclarations.withKind(parsed, TraceInjector.TRACE);
    return Weaver.builder()
            .weaves(List.of(traced))
            .plugin(new ShopPlugin())
            .diagnostics(d -> System.out.println(d.format()))
            .build();
}
