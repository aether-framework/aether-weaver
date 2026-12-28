package de.splatgames.aether.weaver.examples.docs;

import com.example.policy.SwingWeaving;
import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.api.spi.WeavePolicy;
import de.splatgames.aether.weaver.api.spi.WeaveTarget;
import de.splatgames.aether.weaver.engine.policy.DefaultWeavePolicy;
import de.splatgames.aether.weaver.examples.support.SecuritySamples;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The page "What the weave policy refuses": a weave of a class in {@code java.*} compiles and the engine refuses
 * it, and a policy built in code reopens exactly one JDK package.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WhatTheWeavePolicyRefusesTest {

    @Test
    @DisplayName("a weave of BigDecimal passes the processor, and the engine refuses the target with AW3001")
    void javaPackagesAreRefused(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        final String compiled = SecuritySamples.compileSamples(classes, true, "policy/AmountLog.java.sample");
        assertThat(compiled).as("the processor has nothing against the weave")
                .doesNotContain("ERROR").doesNotContain("WARNING");

        try (URLClassLoader loader = new URLClassLoader(new URL[]{classes.toUri().toURL()},
                getClass().getClassLoader())) {
            final WeaveResult result = Weaving.of(loader.loadClass("com.example.policy.AmountLog"))
                    .weave(BigDecimal.class);

            assertThat(result.wasWoven()).isFalse();
            SecuritySamples.assertPrints(result.diagnostics().stream().map(Diagnostic::format)
                    .collect(Collectors.joining("\n", "", "\n")), "policy/refused.txt");
        }
    }

    @Test
    @DisplayName("a policy built with allowPackage reopens exactly one package, never a subpackage or java.*")
    void reopenedInCode() {
        final DefaultWeavePolicy policy = SwingWeaving.policy();
        final StringBuilder printed = new StringBuilder();
        for (final String target : List.of("javax/swing/JButton", "javax/swing/text/JTextComponent",
                "javax/sql/RowSet", "java/math/BigDecimal")) {
            final WeavePolicy.Decision decision = policy.decide(new WeaveTarget(target, 69, false, false));
            printed.append(target.replace('/', '.')).append(": ")
                    .append(decision instanceof WeavePolicy.Decision.Deny denied ? denied.code().code() : "allowed")
                    .append('\n');
        }
        SecuritySamples.assertPrints(printed.toString(), "policy/reopened.txt");
        assertThat(SwingWeaving.weaver(List.of())).isNotNull();
        assertThatThrownBy(() -> DefaultWeavePolicy.builder().allowPackage("java.math"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> DefaultWeavePolicy.builder().allowPackage("javax.*"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
