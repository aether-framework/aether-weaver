package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Attach the agent to a running JVM": a shop that has already loaded {@code Checkout} is attached to from
 * a second JVM. A static weave reaches the loaded class; an instance weave is refused with {@code AW2101}.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class AttachTheAgentToARunningJvmTest {

    private static final String PACKAGE = "com.example.attach";

    private static final int TIMEOUT_SECONDS = 90;

    @Test
    @DisplayName("a static weave reaches Checkout, which was loaded before the attach")
    void aStaticWeaveReachesTheLoadedClass(@TempDir final Path work) throws Exception {
        final String printed = attach(work, "CheckoutTrace", List.of("-XX:+EnableDynamicAgentLoading"));

        Drivers.assertPrints(Drivers.withoutRunDetails(printed, work), "attach/static.txt");
    }

    @Test
    @DisplayName("an instance weave over the loaded Checkout is refused with AW2101, and Checkout stays as it was")
    void anInstanceWeaveIsRefused(@TempDir final Path work) throws Exception {
        final String printed = attach(work, "CheckoutLog", List.of("-XX:+EnableDynamicAgentLoading"));

        Drivers.assertPrints(Drivers.withoutRunDetails(printed, work), "attach/instance.txt");
    }

    @Test
    @DisplayName("without -XX:+EnableDynamicAgentLoading the JVM warns about the agent and still loads it")
    void withoutTheFlagTheJvmWarns(@TempDir final Path work) throws Exception {
        final String printed = attach(work, "CheckoutTrace", List.of());

        assertThat(printed).contains("WARNING: A Java agent has been loaded dynamically")
                .contains("total() was called");
    }

    private static String attach(final Path work, final String weave, final List<String> shopOptions)
            throws Exception {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE, "Checkout", weave, "Shop", "Attach"));
        final List<Path> classpath = Drivers.classpath(Drivers.aetherWeaver(), classes);
        final Path agent = Drivers.agentJar(work);

        final List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-Dstdout.encoding=UTF-8");
        command.addAll(shopOptions);
        command.add("-cp");
        command.add(String.join(File.pathSeparator, classpath.stream().map(Path::toString).toList()));
        command.add(PACKAGE + ".Shop");
        final Process shop = new ProcessBuilder(command).redirectErrorStream(true).start();
        try {
            final BufferedReader out = new BufferedReader(
                    new InputStreamReader(shop.getInputStream(), StandardCharsets.UTF_8));
            final StringBuilder printed = new StringBuilder();
            String line;
            while ((line = out.readLine()) != null) {
                printed.append(line).append('\n');
                if (line.startsWith("--- waiting")) {
                    break;
                }
            }

            final Drivers.Exit attached = Drivers.java(classpath, List.of(), PACKAGE + ".Attach",
                    String.valueOf(shop.pid()), agent.toString());
            assertThat(attached.status()).as("the attach failed: %s", attached.printed()).isZero();

            try (OutputStream in = shop.getOutputStream()) {
                in.write('\n');
            }
            while ((line = out.readLine()) != null) {
                printed.append(line).append('\n');
            }
            assertThat(shop.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)).as("the shop did not finish").isTrue();
            assertThat(shop.exitValue()).as("the shop failed: %s", printed).isZero();
            return printed.toString();
        } catch (final IOException failed) {
            shop.destroyForcibly();
            throw failed;
        }
    }
}
