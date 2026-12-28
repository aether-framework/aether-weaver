// @start region="who-can-change-receipt-audit"
package com.example.trust;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(Checkout.class)
public final class ReceiptAudit {

    @Inject(method = "total()", at = @At(Point.HEAD))
    void beforeTotal() {
        System.out.println("receipt-audit.jar saw total()");
    }
}
// @end
