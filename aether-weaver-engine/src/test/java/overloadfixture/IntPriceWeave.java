package overloadfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

/** Selects one overload, {@code price(int)}, with a handler that captures its argument. */
@Weave(Shop.class)
public final class IntPriceWeave {

    @Inject(method = "price(int)", at = @At(Point.HEAD))
    private void onIntPrice(final int amount) {
        Calls.record("handler for price(int) " + amount);
    }
}
