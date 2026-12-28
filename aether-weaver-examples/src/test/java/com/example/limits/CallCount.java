// @start region="limits-of-weaving-call-count"
package com.example.limits;

import java.util.concurrent.atomic.AtomicInteger;

public final class CallCount {

    private static final AtomicInteger TOTALS = new AtomicInteger();

    private CallCount() {
    }

    public static void total() {
        TOTALS.incrementAndGet();
    }

    public static int totals() {
        return TOTALS.get();
    }
}
// @end
