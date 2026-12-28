package com.example.extend;

import de.splatgames.aether.weaver.api.spi.InjectionPoint;
import de.splatgames.aether.weaver.api.spi.InjectionPointFactory;

import java.util.Set;

// @start region="extend-point-factory"
public final class ShopPoints implements InjectionPointFactory {

    private static final InjectionPoint LAST_RETURN = new LastReturnPoint();

    @Override
    public String namespace() {
        return "shop";
    }

    @Override
    public Set<String> ids() {
        return Set.of(LastReturnPoint.ID);
    }

    @Override
    public InjectionPoint create(String id) {
        return LAST_RETURN;
    }
}
// @end
