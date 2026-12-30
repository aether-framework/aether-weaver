package overloadfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

/** Selects one constructor, {@code Shop(int)}, with a handler that captures its argument. */
@Weave(Shop.class)
public final class IntConstructorWeave {

    @Inject(method = "<init>(int)", at = @At(Point.HEAD))
    private void onIntConstructor(final int size) {
        Calls.record("handler for Shop(int) " + size);
    }
}
