public static Weaver weaver(Class<?> weave) throws IOException {
    byte[] bytes = classFile(weave);
    return Weaver.builder()
            .weaves(List.of(parse(weave, bytes)))
            .classSource(ClassSource.ofMap(
                    Map.of(internalName(weave), bytes)))
            .plugin(new ShopPlugin())
            .diagnostics(d -> System.out.println(d.format()))
            .build();
}
