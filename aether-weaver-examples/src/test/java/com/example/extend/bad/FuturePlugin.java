package com.example.extend.bad;

import de.splatgames.aether.weaver.api.spi.PluginContext;
import de.splatgames.aether.weaver.api.spi.PluginId;
import de.splatgames.aether.weaver.api.spi.WeaverApi;
import de.splatgames.aether.weaver.api.spi.WeaverPlugin;

public final class FuturePlugin implements WeaverPlugin {

    @Override
    public PluginId id() {
        return new PluginId("future", "Future Plugin", "9.0.0");
    }

    @Override
    public int apiLevel() {
        return WeaverApi.LEVEL + 1;
    }

    @Override
    public void contribute(PluginContext ctx) {
    }
}
