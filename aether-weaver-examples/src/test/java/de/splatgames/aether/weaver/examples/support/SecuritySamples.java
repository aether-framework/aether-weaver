package de.splatgames.aether.weaver.examples.support;

import de.splatgames.aether.weaver.agent.WeaverAgent;
import de.splatgames.aether.weaver.api.Weave;
import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.runtime.WeavingClassLoader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Stream;

/**
 * Helpers for the samples of the sections "Security and limits" and "Reference".
 *
 * <p>They put the Java agent in front of a separate JVM with nothing of the test class path but the four modules the
 * agent needs, pack a directory of class files into a jar the way a dependency arrives, compile samples that are kept
 * as data files, and keep what a sample printed for the writer.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class SecuritySamples {

    private SecuritySamples() {
        throw new AssertionError("no instances");
    }

    /**
     * Writes an empty jar whose manifest names the agent, as the published agent jar does.
     *
     * <p>The agent classes themselves come from {@link #agentClasspath()}, so the jar needs no entries.
     *
     * @param directory where the jar goes
     * @return the jar, for {@code -javaagent:}
     */
    public static Path agentJar(final Path directory) {
        final Manifest manifest = new Manifest();
        final Attributes main = manifest.getMainAttributes();
        main.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        main.putValue("Premain-Class", WeaverAgent.class.getName());
        main.putValue("Can-Retransform-Classes", "true");
        final Path jar = directory.resolve("aether-weaver-agent.jar");
        try {
            Files.createDirectories(directory);
            try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
                out.flush();
            }
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        return jar;
    }

    /**
     * Returns the class path entries of the agent and the modules below it: agent, runtime, engine, and API.
     *
     * @return the four locations, jars or class directories of the reactor
     */
    public static List<Path> agentClasspath() {
        return List.of(locationOf(WeaverAgent.class), locationOf(WeavingClassLoader.class),
                locationOf(Weaver.class), locationOf(Weave.class));
    }

    /**
     * Returns the class path entry that holds a class.
     *
     * @param type the class
     * @return its jar or class directory
     */
    public static Path locationOf(final Class<?> type) {
        try {
            return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (final URISyntaxException unusable) {
            throw new IllegalStateException(unusable);
        }
    }

    /**
     * Packs every file of a directory into a jar, as a build packs a dependency.
     *
     * @param directory the class files and resources
     * @param jar       the jar to write
     * @return {@code jar}
     */
    public static Path jar(final Path directory, final Path jar) {
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar));
             Stream<Path> files = Files.walk(directory)) {
            for (final Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                out.putNextEntry(new JarEntry(directory.relativize(file).toString().replace('\\', '/')));
                out.write(Files.readAllBytes(file));
                out.closeEntry();
            }
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        return jar;
    }

    /**
     * Compiles samples that are kept as data files, such as {@code limits/CheckoutCounter.java.sample}.
     *
     * <p>A sample that the build must not compile with the other test sources, because it shows a mistake or a
     * refusal, is a data file. It is copied to a source file of its own name next to {@code output} and compiled from
     * there, with the test class path, so it can use the classes of its sample package.
     *
     * @param output    the directory for the class files
     * @param processor whether the annotation processor runs
     * @param paths     the data files below {@code com/example}
     * @return the warnings and errors that {@code javac} printed
     */
    public static String compileSamples(final Path output, final boolean processor, final String... paths) {
        final Path sources = output.resolveSibling(output.getFileName() + "-sources");
        final List<Path> files = new java.util.ArrayList<>();
        try {
            for (final String path : paths) {
                final String name = Path.of(path).getFileName().toString().replace(".java.sample", ".java");
                final Path file = sources.resolve(Path.of(path).getParent().toString()).resolve(name);
                Files.createDirectories(file.getParent());
                Files.writeString(file, Samples.data(path), StandardCharsets.UTF_8);
                files.add(file);
            }
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        return Samples.compile(output, processor, files);
    }

    /**
     * Compares printed text with a data file of the samples, and keeps the printed text for the writer.
     *
     * <p>The text is also written below {@code target/printed}, so that a writer who changed a sample can see what
     * it prints now and decide whether the data file, and with it the page, must change.
     *
     * <p>The printed text is compared in the form {@link Samples#asOnUnix(String)} gives it, the form the pages show.
     *
     * @param printed what the sample printed
     * @param path    the data file below {@code com/example}, such as {@code policy/refused.txt}
     */
    public static void assertPrints(final String printed, final String path) {
        final String unix = Samples.asOnUnix(printed);
        final Path kept = Samples.moduleRoot().resolve("target").resolve("printed").resolve(path);
        try {
            Files.createDirectories(kept.getParent());
            Files.writeString(kept, unix, StandardCharsets.UTF_8);
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        org.assertj.core.api.Assertions.assertThat(unix).as("%s, printed text kept in %s", path, kept)
                .isEqualTo(Samples.data(path));
    }
}
