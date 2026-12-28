public static Weaver weaverFor(byte[] weaveClass, List<Diagnostic> diagnostics) {
    WeaveClass weave = new WeaveClassParser(diagnostics::add)
            .parse(ClassFile.of().parse(weaveClass), Origin.of("checkout patcher", null))
            .orElseThrow(() -> new IllegalArgumentException("not a weave: " + diagnostics));

    return Weaver.builder()
            .weaves(List.of(weave))
            .classSource(ClassSource.ofMap(Map.of("com/example/api/CheckoutLog", weaveClass)))
            .diagnostics(diagnostics::add)
            .build();
}
