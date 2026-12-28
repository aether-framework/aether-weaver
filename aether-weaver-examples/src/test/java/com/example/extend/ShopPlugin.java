package com.example.extend;

import de.splatgames.aether.weaver.api.spi.PluginContext;
import de.splatgames.aether.weaver.api.spi.PluginId;
import de.splatgames.aether.weaver.api.spi.WeaverApi;
import de.splatgames.aether.weaver.api.spi.WeaverPlugin;

// @start region="extend-plugin"
public final class ShopPlugin implements WeaverPlugin {

    private static final PluginId ID =
            new PluginId("shop", "Shop Weaving", "1.0.0");

    @Override
    public PluginId id() {
        return ID;
    }

    @Override
    public int apiLevel() {
        return WeaverApi.LEVEL;
    }

    @Override
    public void contribute(PluginContext ctx) {
        ctx.points(new ShopPoints()).injectors(new ShopInjectors());
    }
}
// @end
