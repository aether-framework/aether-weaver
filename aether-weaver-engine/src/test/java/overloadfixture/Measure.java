package overloadfixture;

import java.util.function.Function;

/** A generic interface method: javac adds the bridge {@code apply(Object)} next to {@code apply(String)}. */
public class Measure implements Function<String, Integer> {

    @Override
    public Integer apply(final String text) {
        return text.length();
    }
}
