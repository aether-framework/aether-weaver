package com.example.extend.bad;

import de.splatgames.aether.weaver.api.spi.PluginContext;
import de.splatgames.aether.weaver.api.spi.PluginId;
import de.splatgames.aether.weaver.api.spi.WeaverApi;
import de.splatgames.aether.weaver.api.spi.WeaverPlugin;

public final class PricePlugin implements WeaverPlugin {

    @Override
    public PluginId id() {
        return new PluginId("prices", "Price Plugin", "1.0.0");
    }

    @Override
    public int apiLevel() {
        return WeaverApi.LEVEL;
    }

    @Override
    public void contribute(PluginContext ctx) {
        throw new IllegalStateException("no price list configured");
    }
}
