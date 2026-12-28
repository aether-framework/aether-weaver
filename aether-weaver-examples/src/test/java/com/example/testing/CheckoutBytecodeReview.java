package com.example.testing;

import de.splatgames.aether.weaver.testkit.GoldenFiles;
import de.splatgames.aether.weaver.testkit.WeaverExtension;
import de.splatgames.aether.weaver.testkit.Weaves;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.file.Path;

@ExtendWith(WeaverExtension.class)
@Weaves(CheckoutAudit.class)
class CheckoutBytecodeReview {

    // @start region="golden-verify"
    private static final GoldenFiles GOLDEN =
            GoldenFiles.in(Path.of("src", "test", "golden"));

    @Test
    void matchesTheReviewedBytecode(Weaving weaving) {
        GOLDEN.verify("checkout-audited", weaving.weave(Checkout.class));
    }
    // @end
}
