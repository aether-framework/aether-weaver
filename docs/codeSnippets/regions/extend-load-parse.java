public static WeaveClass parse(Class<?> weave, byte[] bytes) {
    WeaveClassParser parser =
            new WeaveClassParser(d -> System.out.println(d.format()));
    Origin origin = Origin.of("shop", weave.getName());
    return parser.parse(ClassFile.of().parse(bytes), origin)
            .orElseThrow();
}
