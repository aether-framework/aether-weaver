public static WeaverConfig read(InputStream file, Properties system,
                                DiagnosticListener listener) throws IOException {
    Properties properties = new Properties();
    properties.load(file);
    return ConfigLayers.of()
            .add("weaver.properties",
                    ConfigParser.ofProperties(properties, listener::report))
            .add("system properties",
                    ConfigParser.ofSystemProperties(system, listener::report))
            .resolve();
}
