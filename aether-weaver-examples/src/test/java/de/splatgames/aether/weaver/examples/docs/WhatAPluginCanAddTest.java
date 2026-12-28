package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Diagnosing;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "What a plugin can add to the engine": the goal {@code weave} of the Maven plugin does not load a plugin
 * from a service file, so a weave naming a contributed point fails the build with {@code AW1101}; the Java agent does
 * not load it either.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WhatAPluginCanAddTest {

    @Test
    @DisplayName("the goal weave ignores a service file and reports the contributed point as unknown")
    void theGoalDoesNotDiscoverPlugins(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        assertThat(Diagnosing.compileAlone(classes, true, Samples.sources("com.example.extend")))
                .endsWith("compiled: true\n");
        final Path service = classes.resolve("META-INF/services/de.splatgames.aether.weaver.api.spi.WeaverPlugin");
        Files.createDirectories(service.getParent());
        Files.copy(Samples.dataRoot().resolve("extend/services/de.splatgames.aether.weaver.api.spi.WeaverPlugin"),
                service);

        Diagnosing.assertMatchesData("extend/goal-without-plugins.txt",
                Diagnosing.weaveAtBuildTime(classes, false, null));
    }

    @Test
    @DisplayName("the Java agent ignores a service file too: its plugin list holds only the built-in plugin")
    void theAgentDoesNotDiscoverPlugins(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        assertThat(Diagnosing.compileAlone(classes, true, Samples.sources("com.example.extend")))
                .endsWith("compiled: true\n");
        final Path service = classes.resolve("META-INF/services/de.splatgames.aether.weaver.api.spi.WeaverPlugin");
        Files.createDirectories(service.getParent());
        Files.copy(Samples.dataRoot().resolve("extend/services/de.splatgames.aether.weaver.api.spi.WeaverPlugin"),
                service);

        final String printed = Diagnosing.runUnderAgent(work, classes, "explain=true", "com.example.extend.Main");

        assertThat(printed).contains("plugins:\n  Aether Weaver (" + Samples.variable("version") + ")\nAether Weaver ")
                .doesNotContain("Shop Weaving")
                .doesNotContain("total() leaves by its last return")
                .endsWith("1250\n");
    }
}
