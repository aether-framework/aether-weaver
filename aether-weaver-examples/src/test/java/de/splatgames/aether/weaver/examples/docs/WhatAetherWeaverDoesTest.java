package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.api.manifest.WeaveManifest;
import de.splatgames.aether.weaver.examples.support.GetStarted;
import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "What Aether Weaver does": the manifest of one weave, the members its target gains, and what the woven
 * class needs when it runs.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WhatAetherWeaverDoesTest {

    private static final String PACKAGE = "com.example.overview";

    private static final String MAIN = PACKAGE + ".Main";

    private static final Path CHECKOUT = Path.of("com", "example", "overview", "Checkout.class");

    private static final Path LOG = Path.of("com", "example", "overview", "CheckoutLog.class");

    private static final Path AUDIT = Path.of("com", "example", "overview", "CheckoutAudit.class");

    @Test
    @DisplayName("the processor writes the manifest of the page for the instance weave")
    void theProcessorWritesTheManifest(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE, "Checkout", "CheckoutLog", "Main"));

        assertThat(Files.readString(classes.resolve(WeaveManifest.RESOURCE)).replace("\r\n", "\n"))
                .isEqualTo(Samples.data("overview/weaves.json"));
    }

    @Test
    @DisplayName("the woven Checkout declares the field and the handler of the instance weave")
    void theTargetGainsTheMembersOfTheWeave(@TempDir final Path work) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE, "Checkout", "CheckoutLog", "Main"));
        assertThat(GetStarted.members(classes.resolve(CHECKOUT)))
                .isEqualTo(Samples.data("overview/checkout-unwoven.txt"));

        Samples.weaveAtBuildTime(classes);

        assertThat(GetStarted.members(classes.resolve(CHECKOUT)))
                .isEqualTo(Samples.data("overview/checkout-woven.txt"));
    }

    @Test
    @DisplayName("an instance weave runs without its own class file and without Aether Weaver on the class path")
    void anInstanceWeaveNeedsNothingAtRunTime(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE, "Checkout", "CheckoutLog", "Main"));
        Samples.weaveAtBuildTime(classes);

        Files.delete(classes.resolve(LOG));

        assertThat(Samples.run(List.of(classes), List.of(), MAIN))
                .isEqualTo(Samples.data("overview/output.txt"));
    }

    @Test
    @DisplayName("a static weave stays a class of its own, and the woven class fails without it")
    void aStaticWeaveMustShipItsClass(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE, "Checkout", "CheckoutAudit", "Main"));
        Samples.weaveAtBuildTime(classes);

        assertThat(Samples.run(List.of(classes), List.of(), MAIN))
                .isEqualTo(Samples.data("overview/static-output.txt"));

        Files.delete(classes.resolve(AUDIT));

        final String printed = GetStarted.runFailing(List.of(classes), MAIN);
        assertThat(printed.lines().findFirst().orElse("") + "\n")
                .isEqualTo(Samples.data("overview/static-missing.txt"));
    }
}
