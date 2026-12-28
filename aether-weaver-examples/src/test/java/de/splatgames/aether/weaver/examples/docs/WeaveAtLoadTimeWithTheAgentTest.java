package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Weave at load time with the Java agent": a JVM started with {@code -javaagent} weaves the class as it
 * loads, prints the closing line of the agent first, halts with status 70 when weaving a class throws, and writes
 * a dump when asked to.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WeaveAtLoadTimeWithTheAgentTest {

    private static final String PACKAGE = "com.example.loadtime";

    private static final String MAIN = PACKAGE + ".Main";

    @Test
    @DisplayName("with -javaagent the agent prints its closing line, then Main prints the line of the weave")
    void theAgentWeavesWhenTheClassLoads(@TempDir final Path work) {
        final Path classes = compiled(work);

        final Drivers.Exit exit = Drivers.java(Drivers.classpath(Drivers.aetherWeaver(), classes),
                List.of("-javaagent:" + Drivers.agentJar(work)), MAIN);

        assertThat(exit.status()).isZero();
        Drivers.assertPrints(Drivers.withoutRunDetails(exit.printed(), work), "loadtime/agent.txt");
    }

    @Test
    @DisplayName("without the agent the same class files print only the total")
    void withoutTheAgentNothingIsWoven(@TempDir final Path work) {
        final Path classes = compiled(work);

        final Drivers.Exit exit = Drivers.java(Drivers.classpath(Drivers.aetherWeaver(), classes), List.of(), MAIN);

        assertThat(exit.printed()).isEqualTo("12.50 EUR\n");
    }

    @Test
    @DisplayName("without the processor the agent finds no manifest and prints no weaves to apply")
    void withoutAManifestThereIsNothingToApply(@TempDir final Path work) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, false, Samples.sources(PACKAGE));

        final Drivers.Exit exit = Drivers.java(Drivers.classpath(Drivers.aetherWeaver(), classes),
                List.of("-javaagent:" + Drivers.agentJar(work)), MAIN);

        Drivers.assertPrints(exit.printed(), "loadtime/no-weaves.txt");
    }

    @Test
    @DisplayName("dump writes the original, the woven class, and a diff for each woven class")
    void dumpWritesTheWovenClass(@TempDir final Path work) {
        final Path classes = compiled(work);
        final Path dump = work.resolve("woven");

        Drivers.java(Drivers.classpath(Drivers.aetherWeaver(), classes),
                List.of("-javaagent:" + Drivers.agentJar(work) + "=dump=" + dump), MAIN);

        assertThat(dump.resolve("com/example/loadtime/Checkout.original.class")).exists();
        assertThat(dump.resolve("com/example/loadtime/Checkout.woven.class")).exists();
        assertThat(dump.resolve("com/example/loadtime/Checkout.diff.txt")).exists();
    }

    @Test
    @DisplayName("when weaving a class throws, onError=fail (the default) halts the JVM with status 70")
    void aFailureHaltsTheJvm(@TempDir final Path work) throws Exception {
        final Path classes = compiled(work);
        // Bytes that no class file parser accepts: weaving them throws inside the transformer.
        Files.write(classes.resolve("com/example/loadtime/Checkout.class"), new byte[] {1, 2, 3});

        final Drivers.Exit exit = Drivers.java(Drivers.classpath(Drivers.aetherWeaver(), classes),
                List.of("-javaagent:" + Drivers.agentJar(work)), MAIN);

        assertThat(exit.status()).isEqualTo(70);
        Drivers.assertPrints(Drivers.linesOf(exit.printed(), "halting"), "loadtime/halt.txt");
    }

    @Test
    @DisplayName("with onError=report the JVM goes on and defines the class from its original bytes")
    void reportHandsBackTheOriginalBytes(@TempDir final Path work) throws Exception {
        final Path classes = compiled(work);
        Files.write(classes.resolve("com/example/loadtime/Checkout.class"), new byte[] {1, 2, 3});

        final Drivers.Exit exit = Drivers.java(Drivers.classpath(Drivers.aetherWeaver(), classes),
                List.of("-javaagent:" + Drivers.agentJar(work) + "=onError=report"), MAIN);

        assertThat(exit.status()).isNotEqualTo(70);
        assertThat(exit.printed())
                .as("the JVM itself refuses the original bytes, which proves that it was handed them")
                .contains("ClassFormatError")
                .doesNotContain("halting")
                .as("the agent prints no diagnostic raised after its closing line")
                .doesNotContain("AW4090");
    }

    private static Path compiled(final Path work) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE));
        return classes;
    }
}
