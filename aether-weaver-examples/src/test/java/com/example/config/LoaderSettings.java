package com.example.config;

import de.splatgames.aether.weaver.api.spi.DiagnosticListener;
import de.splatgames.aether.weaver.runtime.config.ConfigLayers;
import de.splatgames.aether.weaver.runtime.config.ConfigParser;
import de.splatgames.aether.weaver.runtime.config.WeaverConfig;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class LoaderSettings {

    private LoaderSettings() {
    }

    // @start region="configuration-keys-loader"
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
    // @end
}
