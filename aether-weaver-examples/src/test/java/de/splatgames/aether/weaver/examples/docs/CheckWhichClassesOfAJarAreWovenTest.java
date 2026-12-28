package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.maven.AuditMojo;
import de.splatgames.aether.weaver.maven.WeaveMojo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Check which classes of a jar are woven": the goal {@code audit} prints what the page shows for a woven
 * jar, an unwoven jar, and a missing one.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class CheckWhichClassesOfAJarAreWovenTest {

    private static final String PACKAGE = "com.example.buildtime";

    @Test
    @DisplayName("a jar woven at build time lists Checkout and the weave that changed it")
    void aWovenJarIsListed(@TempDir final Path work) {
        final Path classes = work.resolve("target/classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE));
        Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile()));
        final Path jar = Drivers.jar(classes, work.resolve("target/checkout-1.0.jar"));

        final String log = Drivers.goal(new AuditMojo(), Drivers.parameters("artifact", jar.toFile()));

        Drivers.assertPrints(Drivers.withoutRunDetails(log, work), "buildtime/audit.txt");
    }

    @Test
    @DisplayName("a jar that was never woven gets one line")
    void anUnwovenJarGetsOneLine(@TempDir final Path work) {
        final Path classes = work.resolve("target/classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE));
        final Path jar = Drivers.jar(classes, work.resolve("target/checkout-1.0.jar"));

        final String log = Drivers.goal(new AuditMojo(), Drivers.parameters("artifact", jar.toFile()));

        Drivers.assertPrints(log, "buildtime/audit-unwoven.txt");
    }

    @Test
    @DisplayName("a directory of classes is read like a jar")
    void aDirectoryIsReadLikeAJar(@TempDir final Path work) {
        final Path classes = work.resolve("target/classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE));
        Drivers.goal(new WeaveMojo(), Drivers.parameters("classesDirectory", classes.toFile()));
        final Path jar = Drivers.jar(classes, work.resolve("target/checkout-1.0.jar"));

        final String fromDirectory = Drivers.goal(new AuditMojo(), Drivers.parameters("artifact", classes.toFile()));
        final String fromJar = Drivers.goal(new AuditMojo(), Drivers.parameters("artifact", jar.toFile()));

        assertThat(fromDirectory).isEqualTo(fromJar);
    }

    @Test
    @DisplayName("a path that does not exist fails the goal and names the property")
    void aMissingArtifactFails(@TempDir final Path work) {
        final String log = Drivers.goal(new AuditMojo(),
                Drivers.parameters("artifact", work.resolve("target/checkout-1.0.jar").toFile()));

        Drivers.assertPrints(Drivers.withoutRunDetails(log, work), "buildtime/audit-missing.txt");
    }
}
