package com.example.points;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class WatchTotal {

    @Inject(method = "total(Cart)",
            at = @At(value = Point.INVOKE, target = "PriceList.priceOf"))
    private void beforeLookup() {
        System.out.println("  before the call");
    }

    @Inject(method = "total(Cart)",
            at = @At(value = Point.INVOKE_AFTER, target = "PriceList.priceOf"))
    private void afterLookup() {
        System.out.println("  after the call");
    }
