static WeaverConfig configFromSystemProperties(DiagnosticListener listener) {
    return ConfigLayers.of()
            .add("system properties",
                    ConfigParser.ofSystemProperties(System.getProperties(), listener::report))
            .resolve();
}
