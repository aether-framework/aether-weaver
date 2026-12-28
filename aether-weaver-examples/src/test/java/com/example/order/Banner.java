// @start region="when-several-weaves-meet-banner"
package com.example.order;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, priority = 0)
public final class Banner {

    @Inject(method = "total(String)", at = @At(Point.HEAD))
    void bannerAtHead(String item) {
        System.out.println("Banner, priority 0");
    }
}
// @end
