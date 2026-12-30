package overloadfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.api.Wrap;
import de.splatgames.aether.weaver.api.callback.Operation;

/** Wraps the call of {@code lookup} in {@code total(String)} only. */
@Weave(Basket.class)
public final class BasketWrapWeave {

    @Wrap(method = "total(String)", at = @At(value = Point.INVOKE, target = "lookup"))
    private static int aroundLookup(final Basket basket, final String item, final Operation<Integer> op) {
        return op.call(basket, item) * 10;
    }
}
