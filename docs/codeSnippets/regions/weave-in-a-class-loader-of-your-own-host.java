public static void main(String[] args) throws Exception {
    URL[] roots = {Path.of(args[0]).toUri().toURL()};
    ClassLoader parent = PluginHost.class.getClassLoader();
    DiagnosticListener listener = diagnostic -> System.out.println(diagnostic.format());
    WeaverConfig config = configFromSystemProperties(listener);

    try (WeavingClassLoader loader = WeavingClassLoader.create(roots, parent, config, listener)) {
        Class<?> type = loader.loadClass("com.example.loader.plugin.CheckoutPlugin");
        Runnable plugin = (Runnable) type.getDeclaredConstructor().newInstance();
        plugin.run();
    }
}
