package loopfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

/** HEAD handlers that throw, one per method of {@link Lines}. */
@Weave(Lines.class)
public final class LinesWeave {

    @Inject(method = "plain(int)", at = @At(Point.HEAD))
    private static void onPlain() {
        throw new IllegalStateException("from the HEAD handler of plain");
    }

    @Inject(method = "loop(int)", at = @At(Point.HEAD))
    private static void onLoop() {
        throw new IllegalStateException("from the HEAD handler of loop");
    }
}
