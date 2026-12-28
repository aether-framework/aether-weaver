package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.Samples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Modules and versions": the BOM, the floors of Java and Maven, and the JUnit version that the page names
 * agree with the build of the library.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class ModulesAndVersionsTest {

    private static final Pattern ARTIFACT = Pattern.compile("<artifactId>([^<]+)</artifactId>");

    @Test
    @DisplayName("the BOM manages the six library modules and not the Maven plugin")
    void theBomManagesTheLibraryModules() throws Exception {
        final String bom = pom("aether-weaver-bom");
        final String managed = bom.substring(bom.indexOf("<dependencyManagement>"));
        final List<String> artifacts = new ArrayList<>();
        final Matcher matcher = ARTIFACT.matcher(managed);
        while (matcher.find()) {
            artifacts.add(matcher.group(1));
        }
        assertThat(artifacts).containsExactly(
                Samples.variable("api-module"), Samples.variable("engine"), Samples.variable("runtime"),
                Samples.variable("agent"), Samples.variable("processor"), Samples.variable("testkit"));
        assertThat(artifacts).doesNotContain(Samples.variable("maven-plugin"));
    }

    @Test
    @DisplayName("the build asks for the Java and Maven versions of docs/v.list")
    void theFloorsMatch() throws Exception {
        final String root = Files.readString(repository().resolve("pom.xml"));
        assertThat(root)
                .contains("<maven.compiler.release>" + Samples.variable("java") + "</maven.compiler.release>")
                .contains("<version>[" + Samples.variable("java") + ",)</version>")
                .contains("<version>[" + Samples.variable("maven") + ",)</version>")
                .contains("<junit.version>" + Samples.variable("junit") + "</junit.version>");
        assertThat(pom("aether-weaver-maven-plugin"))
                .contains("<maven>" + Samples.variable("maven") + "</maven>");
    }

    @Test
    @DisplayName("the testkit leaves JUnit to the project, and the two modules of the repository are not published")
    void scopesAndUnpublishedModules() throws Exception {
        final String testkit = pom("aether-weaver-testkit");
        assertThat(testkit.substring(testkit.indexOf("<artifactId>junit-jupiter-api</artifactId>")))
                .startsWith("<artifactId>junit-jupiter-api</artifactId>\n            <scope>provided</scope>");
        assertThat(Files.readString(repository().resolve("pom.xml")))
                .as("the release leaves both modules out of the bundle for Maven Central")
                .contains("<excludeArtifact>aether-weaver-tests</excludeArtifact>")
                .contains("<excludeArtifact>aether-weaver-examples</excludeArtifact>");
    }

    private static String pom(final String module) throws Exception {
        return Files.readString(repository().resolve(module).resolve("pom.xml")).replace("\r\n", "\n");
    }

    private static Path repository() {
        return Samples.moduleRoot().getParent();
    }
}
