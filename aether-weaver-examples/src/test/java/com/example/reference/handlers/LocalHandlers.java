package com.example.reference.handlers;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Local;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.callback.LocalIntRef;

@Weave(Checkout.class)
public final class LocalHandlers {

    @Inject(method = "total(Cart)", at = @At(value = Point.NEW, target = "Receipt"))
    private void addFee(Cart cart, @Local(name = "sum", mutable = true) LocalIntRef sum) {
        sum.set(sum.get() + 100);
    }
}
