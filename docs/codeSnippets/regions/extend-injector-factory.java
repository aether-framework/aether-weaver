public final class ShopInjectors implements InjectorFactory {

    @Override
    public String namespace() {
        return "shop";
    }

    @Override
    public Set<InjectorKind> kinds() {
        return Set.of(TraceInjector.TRACE);
    }

    @Override
    public Injector create(InjectorKind kind) {
        return new TraceInjector();
    }
}
