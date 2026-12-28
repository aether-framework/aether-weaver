package com.example.loader;

import de.splatgames.aether.weaver.api.spi.DiagnosticListener;
import de.splatgames.aether.weaver.runtime.WeavingClassLoader;
import de.splatgames.aether.weaver.runtime.config.ConfigLayers;
import de.splatgames.aether.weaver.runtime.config.ConfigParser;
import de.splatgames.aether.weaver.runtime.config.WeaverConfig;

import java.net.URL;
import java.nio.file.Path;

public final class PluginHost {

    // @start region="weave-in-a-class-loader-of-your-own-host"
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
    // @end

    // @start region="configure-a-run-loader"
    static WeaverConfig configFromSystemProperties(DiagnosticListener listener) {
        return ConfigLayers.of()
                .add("system properties",
                        ConfigParser.ofSystemProperties(System.getProperties(), listener::report))
                .resolve();
    }
    // @end
}
