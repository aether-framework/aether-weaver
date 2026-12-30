package overloadfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

/** Selects {@code apply(String)}, which has a compiler bridge of the same name. */
@Weave(Measure.class)
public final class MeasureWeave {

    @Inject(method = "apply(String)", at = @At(Point.HEAD))
    private void onApply(final String text) {
        Calls.record("handler for apply(String) " + text);
    }
}
