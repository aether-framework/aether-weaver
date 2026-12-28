public static Weaver discoveringWeaver(Class<?> weave, ClassLoader plugins)
        throws IOException {
    byte[] bytes = classFile(weave);
    return Weaver.builder()
            .weaves(List.of(parse(weave, bytes)))
            .classSource(ClassSource.ofMap(
                    Map.of(internalName(weave), bytes)))
            .discoverPlugins(plugins)
            .diagnostics(d -> System.out.println(d.format()))
            .build();
}
