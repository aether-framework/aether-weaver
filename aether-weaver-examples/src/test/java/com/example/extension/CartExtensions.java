// @start region="add-extension-methods-holder"
package com.example.extension;

import de.splatgames.aether.weaver.api.experimental.Extension;
import de.splatgames.aether.weaver.api.experimental.Nulls;
import de.splatgames.aether.weaver.api.experimental.Receiver;

@Extension
public final class CartExtensions {

    private CartExtensions() {
        throw new AssertionError("no instances");
    }

    public static long sum(@Receiver(nulls = Nulls.CHECKED) Cart cart) {
        long sum = 0;
        for (long cents : cart.prices()) {
            sum += cents;
        }
        return sum;
    }
}
// @end
