package annotatedfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

/** Any weave at all: the stamp it causes is what the test is about. */
@Weave(Ledger.class)
public final class LedgerWeave {

    @Inject(method = "post()", at = @At(Point.HEAD))
    private static void onPost() {
        // Nothing to do; the class only has to be woven.
    }
}
