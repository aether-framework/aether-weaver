package com.example.extend;

import de.splatgames.aether.weaver.api.model.InjectorKind;
import de.splatgames.aether.weaver.api.spi.Injector;
import de.splatgames.aether.weaver.api.spi.InjectorFactory;

import java.util.Set;

// @start region="extend-injector-factory"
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
// @end
