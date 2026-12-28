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
