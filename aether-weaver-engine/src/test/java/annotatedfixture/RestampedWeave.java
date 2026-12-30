package annotatedfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

/** Any weave at all for {@link Restamped}. */
@Weave(Restamped.class)
public final class RestampedWeave {

    @Inject(method = "post()", at = @At(Point.HEAD))
    private static void onPost() {
        // Nothing to do; the class only has to be woven.
    }
}
