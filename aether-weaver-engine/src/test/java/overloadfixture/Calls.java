package overloadfixture;

import java.util.ArrayList;
import java.util.List;

/**
 * What the woven fixtures record, read back by the test.
 *
 * <p>Loaded by the test's own loader, never by the throwaway loader that defines a woven target, so
 * a mark made inside the woven class reaches the test.
 */
public final class Calls {

    /** The marks, in the order they were made. */
    public static final List<String> RECORD = new ArrayList<>();

    private Calls() {
        throw new AssertionError("no instances");
    }

    /**
     * Records one mark.
     *
     * @param what the mark
     */
    public static void record(final String what) {
        RECORD.add(what);
    }
}
