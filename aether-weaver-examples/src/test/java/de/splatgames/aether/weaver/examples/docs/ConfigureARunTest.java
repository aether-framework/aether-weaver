package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The page "Configure a run": system properties and agent arguments reach the agent, the agent argument wins over
 * the property, a tag filter and a per-weave switch keep a weave out, and a key that cannot be read is reported.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class ConfigureARunTest {

    private static final String PACKAGE = "com.example.loadtime";

    @Test
    @DisplayName("a property and an agent argument ask for the same setting")
    void aPropertyAndAnArgumentMeanTheSame(@TempDir final Path work) {
        Drivers.assertPrints(agent(work, List.of("-Daether.weaver.onError=report"), ""), "loadtime/property.txt");
        Drivers.assertPrints(agent(work, List.of(), "=onError=report"), "loadtime/property.txt");
    }

    @Test
    @DisplayName("the agent argument wins: enabled=true in the argument beats enabled=false as a property")
    void theArgumentWins(@TempDir final Path work) {
        Drivers.assertPrints(agent(work, List.of("-Daether.weaver.enabled=false"), "=enabled=true"),
                "loadtime/argument-wins.txt");
        Drivers.assertPrints(agent(work, List.of("-Daether.weaver.enabled=true"), "=enabled=false"),
                "loadtime/disabled.txt");
    }

    @Test
    @DisplayName("tags.exclude=audit keeps the weave tagged audit out, and the agent has nothing to apply")
    void aTagFilterKeepsTheWeaveOut(@TempDir final Path work) {
        Drivers.assertPrints(agent(work, List.of(), "=tags.exclude=audit"), "loadtime/tags.txt");
    }

    @Test
    @DisplayName("weave[...].enabled=false switches one weave off by its binary name")
    void oneWeaveIsSwitchedOff(@TempDir final Path work) {
        final String property = "-Daether.weaver.weave[com.example.loadtime.CheckoutLog].enabled=false";
        Drivers.assertPrints(agent(work, List.of(property), ""), "loadtime/weave-off.txt");
    }

    @Test
    @DisplayName("a misspelt key is reported as AW2310 with the nearest key, and the run goes on")
    void aMisspeltKeyIsReported(@TempDir final Path work) {
        Drivers.assertPrints(agent(work, List.of(), "=explian=true"), "loadtime/unknown-key.txt");
    }

    @Test
    @DisplayName("a comma ends an agent argument, so a second tag needs the system property")
    void aCommaEndsAnArgument(@TempDir final Path work) {
        Drivers.assertPrints(agent(work, List.of(), "=tags.include=audit,metrics"), "loadtime/comma.txt");
    }

    @Test
    @DisplayName("a value that is not true or false is reported and left to the layer below")
    void aWrongValueIsReported(@TempDir final Path work) {
        Drivers.assertPrints(agent(work, List.of(), "=enabled=ture"), "loadtime/wrong-value.txt");
    }

    private static String agent(final Path work, final List<String> properties, final String arguments) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE));
        final List<String> options = new ArrayList<>(properties);
        options.add("-javaagent:" + Drivers.agentJar(work) + arguments);
        final Drivers.Exit exit = Drivers.java(Drivers.classpath(Drivers.aetherWeaver(), classes), options,
                PACKAGE + ".Main");
        return Drivers.withoutRunDetails(exit.printed(), work);
    }
}
