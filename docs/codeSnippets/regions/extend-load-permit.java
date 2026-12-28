public static Weaver reviewedPluginsOnly(Class<?> weave, ClassLoader plugins)
        throws IOException {
    Set<String> reviewed = Set.of("shop");
    byte[] bytes = classFile(weave);
    return Weaver.builder()
            .weaves(List.of(parse(weave, bytes)))
            .classSource(ClassSource.ofMap(
                    Map.of(internalName(weave), bytes)))
            .discoverPlugins(plugins)
            .permitPlugins(id -> reviewed.contains(id.namespace()))
            .diagnostics(d -> System.out.println(d.format()))
            .build();
}
