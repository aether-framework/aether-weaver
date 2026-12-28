package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.api.manifest.ManifestReader;
import de.splatgames.aether.weaver.api.manifest.ManifestWriter;
import de.splatgames.aether.weaver.api.manifest.WeaveManifest;
import de.splatgames.aether.weaver.api.spi.Reporter;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.SecuritySamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "The weave manifest": the processor writes the manifest that the page shows, and reading it back gives the
 * same document.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class WeaveManifestTest {

    @Test
    @DisplayName("compiling CheckoutAudit with the processor writes the manifest of the page")
    void theProcessorWritesTheManifest(@TempDir final Path work) throws Exception {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources("com.example.manifest"));
        final String written = Files.readString(classes.resolve(WeaveManifest.RESOURCE));

        SecuritySamples.assertPrints(written, "manifest/weaves.json");
        final WeaveManifest read = ManifestReader.read(written, "the sample", Reporter.NOOP);
        assertThat(read).isNotNull();
        assertThat(ManifestWriter.write(read)).as("writer and reader are inverses").isEqualTo(written);
    }

    @Test
    @DisplayName("a module without weaves gets no manifest")
    void noWeavesNoManifest(@TempDir final Path work) {
        final Path classes = work.resolve("classes");
        Samples.compile(classes, true, Samples.sources("com.example.manifest", "Checkout", "PriceList"));
        assertThat(classes.resolve(WeaveManifest.RESOURCE)).doesNotExist();
    }

    @Test
    @DisplayName("an unknown field is ignored, a newer version is refused with AW2301")
    void tolerantReading() {
        final StringBuilder reported = new StringBuilder();
        final String unknownField = "{\"version\": 1, \"generator\": \"x\", \"comment\": \"hand-written\","
                + " \"weaves\": [{\"class\": \"com.example.manifest.CheckoutAudit\", \"color\": \"red\"}]}";
        final WeaveManifest read = ManifestReader.read(unknownField, "a.jar",
                diagnostic -> reported.append(diagnostic.format()).append('\n'));
        assertThat(read).isNotNull();
        assertThat(read.weaves()).hasSize(1);
        assertThat(reported).isEmpty();

        final WeaveManifest newer = ManifestReader.read("{\"version\": 2, \"weaves\": []}", "b.jar",
                diagnostic -> reported.append(diagnostic.format()).append('\n'));
        assertThat(newer).isNull();
        SecuritySamples.assertPrints(reported.toString(), "manifest/version-too-new.txt");
    }
}
