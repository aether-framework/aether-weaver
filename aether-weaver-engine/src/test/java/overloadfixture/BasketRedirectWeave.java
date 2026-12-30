package overloadfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Redirect;
import de.splatgames.aether.weaver.api.Weave;

/** Replaces the call of {@code lookup} in {@code total(String)} only. */
@Weave(Basket.class)
public final class BasketRedirectWeave {

    @Redirect(method = "total(String)", at = @At(value = Point.INVOKE, target = "lookup"))
    private static int insteadOfLookup(final Basket basket, final String item) {
        return 100;
    }
}
