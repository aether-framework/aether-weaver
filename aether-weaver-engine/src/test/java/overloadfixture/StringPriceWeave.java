package overloadfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

/** Selects one overload, {@code price(String)}, with a handler that takes nothing. */
@Weave(Shop.class)
public final class StringPriceWeave {

    @Inject(method = "price(String)", at = @At(Point.HEAD))
    private void onStringPrice() {
        Calls.record("handler for price(String)");
    }
}
