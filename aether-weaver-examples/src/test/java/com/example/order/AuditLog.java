// @start region="when-several-weaves-meet-audit"
package com.example.order;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

@Weave(value = Checkout.class, priority = 10)
public final class AuditLog {

    @Inject(method = "total(String)", at = @At(Point.HEAD))
    void auditAtHead(String item) {
        System.out.println("AuditLog, priority 10");
    }
}
// @end
