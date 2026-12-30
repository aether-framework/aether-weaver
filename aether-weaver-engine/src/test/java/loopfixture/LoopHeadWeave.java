package loopfixture;

import de.splatgames.aether.weaver.api.At;
import de.splatgames.aether.weaver.api.Inject;
import de.splatgames.aether.weaver.api.Local;
import de.splatgames.aether.weaver.api.Point;
import de.splatgames.aether.weaver.api.Weave;

/** One HEAD injection per loop shape, each recording the argument it sees. */
@Weave(Loops.class)
public final class LoopHeadWeave {

    @Inject(method = "whileLoop(int)", at = @At(Point.HEAD))
    private void onWhile(final int n) {
        Heads.record("whileLoop " + n);
    }

    @Inject(method = "doLoop(int)", at = @At(Point.HEAD))
    private void onDo(final int n) {
        Heads.record("doLoop " + n);
    }

    @Inject(method = "forEver(int)", at = @At(Point.HEAD))
    private void onFor(final int n) {
        Heads.record("forEver " + n);
    }

    @Inject(method = "whileTrueTry(int)", at = @At(Point.HEAD))
    private void onWhileTrueTry(final int n) {
        Heads.record("whileTrueTry " + n);
    }

    @Inject(method = "staticWhile(int)", at = @At(Point.HEAD))
    private static void onStaticWhile(final int n) {
        Heads.record("staticWhile " + n);
    }

    @Inject(method = "named(int)", at = @At(Point.HEAD))
    private void onNamed(@Local(name = "count") final int count) {
        Heads.record("named " + count);
    }
}
