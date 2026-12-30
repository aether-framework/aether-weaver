package de.splatgames.aether.weaver.engine.inject.point;

import de.splatgames.aether.weaver.engine.WovenFixture;
import loopfixture.Heads;
import loopfixture.LoopHeadWeave;
import loopfixture.Loops;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code HEAD} runs once per call, before the body, also when the body starts with a loop whose back
 * edge jumps to the first instruction.
 *
 * @author Erik Pförtner
 * @since 0.1.4
 */
class HeadPlacementTest {

    private static WovenFixture woven;

    private static Class<?> loops;

    @BeforeAll
    static void weaveOnce() {
        woven = WovenFixture.weave(Loops.class, LoopHeadWeave.class);
        loops = woven.define();
    }

    @BeforeEach
    void forgetEarlierCalls() {
        Heads.RECORD.clear();
    }

    @Test
    @DisplayName("the weave is applied with nothing reported but the range note for the try inside the loop")
    void wovenWithOnlyTheRangeNote() {
        // AW1131 is the engine's note for a HEAD position at the start of a protected range. It
        // was reported before this placement changed and is not what the test is about.
        assertThat(woven.reported()).containsExactly(
                "AW1131 INFO loopfixture/Loops.whileTrueTry has 1 protected range split around injected code");
    }

    @ParameterizedTest(name = "{0}(3)")
    @CsvSource({
        "whileLoop,    whileLoop 3",
        "doLoop,       doLoop 3",
        "forEver,      forEver 3",
        "whileTrueTry, whileTrueTry 3",
        "staticWhile,  staticWhile 3",
        "named,        named 3"
    })
    @DisplayName("HEAD runs once and sees the argument when the body starts with a loop")
    void headRunsOnceBeforeTheLoop(@NotNull final String method, @NotNull final String expected)
            throws Exception {
        final Object result = call(method, 3);

        assertThat(Heads.RECORD).containsExactly(expected);
        assertThat(result).isEqualTo(0);
    }

    @NotNull
    private static Object call(@NotNull final String name, final int argument) throws Exception {
        final Method method = loops.getMethod(name, int.class);
        final Object receiver = Modifier.isStatic(method.getModifiers())
                ? null
                : loops.getConstructor().newInstance();
        return method.invoke(receiver, argument);
    }
}
