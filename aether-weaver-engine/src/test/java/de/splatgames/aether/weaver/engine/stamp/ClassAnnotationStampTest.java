package de.splatgames.aether.weaver.engine.stamp;

import annotatedfixture.Ledger;
import annotatedfixture.LedgerWeave;
import annotatedfixture.Mark;
import annotatedfixture.Restamped;
import annotatedfixture.RestampedWeave;
import de.splatgames.aether.weaver.api.Woven;
import de.splatgames.aether.weaver.engine.WovenFixture;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Stamping a woven class keeps the class's own runtime-visible annotations next to {@code @Woven}.
 *
 * @author Erik Pförtner
 * @since 0.1.4
 */
class ClassAnnotationStampTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(Woven.Detail.class)
    @DisplayName("the woven class keeps @Deprecated and @Mark at every detail level")
    void ownAnnotationsSurviveTheStamp(@NotNull final Woven.Detail detail) {
        final WovenFixture woven = WovenFixture.weave(Ledger.class, WovenFixture.bytesOf(Ledger.class),
                LedgerWeave.class, detail);
        final Class<?> type = woven.define();

        assertThat(woven.reported()).isEmpty();
        assertThat(type.getAnnotation(Deprecated.class).since()).isEqualTo("9");
        assertThat(type.getAnnotation(Mark.class).value()).isEqualTo("keep");
    }

    @Test
    @DisplayName("the default stamp adds @Woven after the class's own annotations")
    void wovenIsAddedAfterTheOwnAnnotations() {
        final Class<?> type = WovenFixture.weave(Ledger.class, LedgerWeave.class).define();

        assertThat(annotationTypes(type)).containsExactly(
                "java.lang.Deprecated",
                "annotatedfixture.Mark",
                "de.splatgames.aether.weaver.api.Woven");
    }

    @Test
    @DisplayName("a @Woven the class already carries is replaced, not repeated")
    void staleWovenIsReplaced() {
        final Class<?> type = WovenFixture.weave(Restamped.class, RestampedWeave.class).define();

        assertThat(annotationTypes(type)).containsExactly(
                "annotatedfixture.Mark",
                "de.splatgames.aether.weaver.api.Woven");
        assertThat(type.getAnnotation(Woven.class).weaves()).containsExactly("annotatedfixture.RestampedWeave");
    }

    @NotNull
    private static List<String> annotationTypes(@NotNull final Class<?> type) {
        return Arrays.stream(type.getDeclaredAnnotations())
                .map(Annotation::annotationType)
                .map(Class::getName)
                .toList();
    }
}
