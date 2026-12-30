package de.splatgames.aether.weaver.engine.inject.point;

import de.splatgames.aether.weaver.engine.WovenFixture;
import loopfixture.Lines;
import loopfixture.LinesWeave;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Code injected at {@code HEAD} carries the line of the method's first statement, so a stack trace
 * through a HEAD handler names that line in the target's frame.
 *
 * @author Erik Pförtner
 * @since 0.1.4
 */
class HeadLineNumberTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "plain, 7",
        "loop,  11"
    })
    @DisplayName("a HEAD handler's stack trace names the method's first line in the target frame")
    void targetFrameNamesTheFirstLine(@NotNull final String method, final int line) throws Exception {
        final Class<?> lines = WovenFixture.weave(Lines.class, LinesWeave.class).define();
        final Object receiver = lines.getConstructor().newInstance();

        final InvocationTargetException thrown = catchThrowableOfType(InvocationTargetException.class,
                () -> lines.getMethod(method, int.class).invoke(receiver, 3));

        final StackTraceElement frame = Arrays.stream(thrown.getCause().getStackTrace())
                .filter(element -> element.getClassName().equals("loopfixture.Lines")
                        && element.getMethodName().equals(method))
                .findFirst()
                .orElseThrow();
        assertThat(frame.getLineNumber()).isEqualTo(line);
    }
}
