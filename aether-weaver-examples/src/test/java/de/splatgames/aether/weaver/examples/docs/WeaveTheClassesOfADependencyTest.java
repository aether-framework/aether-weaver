package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Drivers;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.maven.WeaveMojo;
import org.apache.maven.artifact.Artifact;
import org.apache.maven.artifact.DefaultArtifact;
import org.apache.maven.artifact.handler.DefaultArtifactHandler;
import org.apache.maven.model.Dependency;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Weave the classes of a dependency": the goal {@code weave} with {@code weaveDependencies} writes the
 * woven class of the jar into a directory of its own, the jar stays as it was, and only a class path with that
 * directory first runs the woven class.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WeaveTheClassesOfADependencyTest {

    private static final String PACKAGE = "com.example.dependency";

    @Test
    @DisplayName("weaveDependencies writes the woven Checkout into its own directory and reports AW2501")
    void theWovenClassGoesIntoItsOwnDirectory(@TempDir final Path work) throws Exception {
        final Path jar = library(work, false);
        final byte[] before = Files.readAllBytes(jar);
        final Path classes = application(work);
        final Path output = work.resolve("target/aether-weaver/dependencies");

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters(
                "classesDirectory", classes.toFile(),
                "project", project(classes, jar),
                "weaveDependencies", true,
                "dependencyOutputDirectory", output.toFile()));

        Drivers.assertPrints(Drivers.withoutRunDetails(log, work), "dependency/weave.txt");
        assertThat(Files.readAllBytes(jar)).as("the jar stays as it was published").isEqualTo(before);
        assertThat(output.resolve("com/example/dependency/shop/Checkout.class")).exists();
        assertThat(output.resolve("com/example/dependency/shop/PriceList.class"))
                .as("a class no weave changes is not copied").doesNotExist();

        assertThat(Samples.run(List.of(output, classes, jar), List.of(), PACKAGE + ".Main"))
                .isEqualTo(Samples.data("dependency/output.txt"));
        assertThat(Samples.run(List.of(classes, jar, output), List.of(), PACKAGE + ".Main"))
                .as("behind the jar, the woven copy is never read")
                .isEqualTo(Samples.data("dependency/output-unwoven.txt"));
    }

    @Test
    @DisplayName("without weaveDependencies the goal warns that the planned target was not found")
    void withoutTheParameterTheTargetIsMissing(@TempDir final Path work) throws Exception {
        final Path jar = library(work, false);
        final Path classes = application(work);

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters(
                "classesDirectory", classes.toFile(),
                "project", project(classes, jar)));

        Drivers.assertPrints(log, "dependency/not-enabled.txt");
        assertThat(Samples.run(List.of(classes, jar), List.of(), PACKAGE + ".Main"))
                .isEqualTo(Samples.data("dependency/output-unwoven.txt"));
    }

    @Test
    @DisplayName("a signed jar is refused with AW3002 and fails the build")
    void aSignedJarIsRefused(@TempDir final Path work) throws Exception {
        final Path jar = library(work, true);
        final Path classes = application(work);
        final Path output = work.resolve("target/aether-weaver/dependencies");

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters(
                "classesDirectory", classes.toFile(),
                "project", project(classes, jar),
                "weaveDependencies", true,
                "dependencyOutputDirectory", output.toFile()));

        Drivers.assertPrints(Drivers.withoutRunDetails(log, work), "dependency/signed.txt");
        assertThat(output).doesNotExist();
    }

    @Test
    @DisplayName("allowSigned weaves the signed jar and reports AW3020 instead")
    void allowSignedWeavesIt(@TempDir final Path work) throws Exception {
        final Path jar = library(work, true);
        final Path classes = application(work);
        final Path output = work.resolve("target/aether-weaver/dependencies");

        final String log = Drivers.goal(new WeaveMojo(), Drivers.parameters(
                "classesDirectory", classes.toFile(),
                "project", project(classes, jar),
                "weaveDependencies", true,
                "allowSigned", true,
                "dependencyOutputDirectory", output.toFile()));

        Drivers.assertPrints(Drivers.withoutRunDetails(log, work), "dependency/allow-signed.txt");
        assertThat(output.resolve("com/example/dependency/shop/Checkout.class")).exists();
    }

    @Test
    @DisplayName("the pom of the page switches weaveDependencies on")
    void thePomSwitchesItOn() {
        assertThat(Samples.data("dependency/pom.xml"))
                .contains("<weaveDependencies>true</weaveDependencies>")
                .contains("<goal>weave</goal>");
    }

    private static Path library(final Path work, final boolean signed) {
        final Path classes = work.resolve("shop/classes");
        Samples.compile(classes, false, Samples.sources(PACKAGE + ".shop"));
        final Path jar = work.resolve("repository/shop-1.0.jar");
        if (signed) {
            return Drivers.jar(classes, jar, "META-INF/SHOP.SF", "Signature-Version: 1.0\n",
                    "META-INF/SHOP.RSA", "0");
        }
        return Drivers.jar(classes, jar);
    }

    private static Path application(final Path work) {
        final Path classes = work.resolve("target/classes");
        Samples.compile(classes, true, Samples.sources(PACKAGE, "CheckoutLog", "Main"));
        return classes;
    }

    private static MavenProject project(final Path classes, final Path jar) {
        final MavenProject project = new MavenProject();
        project.getBuild().setOutputDirectory(classes.toString());
        final Artifact shop = new DefaultArtifact("com.example", "shop", "1.0", Artifact.SCOPE_COMPILE, "jar", null,
                new DefaultArtifactHandler("jar"));
        shop.setFile(jar.toFile());
        project.setArtifacts(Set.of(shop));
        final Dependency dependency = new Dependency();
        dependency.setGroupId("com.example");
        dependency.setArtifactId("shop");
        dependency.setVersion("1.0");
        project.setDependencies(List.of(dependency));
        return project;
    }
}
