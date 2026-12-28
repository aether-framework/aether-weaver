package de.splatgames.aether.weaver.examples.support;

import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Helpers for the samples of the reference pages: fixtures that must not compile cleanly, the codes a compilation or a
 * weave reports, and the text a page shows.
 *
 * <p>A fixture is a data file below {@code src/test/resources/com/example} whose name ends in {@code .java.sample}. It
 * holds one public class and any number of package-private weaves, each showing one mistake. Maven never compiles it;
 * a test copies it to a directory of its own, compiles it there, and weaves its classes from that directory.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class ReferenceSamples {

    /** A diagnostic code at the start of a message, as the annotation processor and the engine print it. */
    private static final Pattern CODE = Pattern.compile("^(ERROR|WARNING|NOTE|OTHER|MANDATORY_WARNING): (AW\\d{4})",
            Pattern.MULTILINE);

    private ReferenceSamples() {
        throw new AssertionError("no instances");
    }

    /**
     * Copies a fixture into a source tree below a directory, under the name {@code javac} expects.
     *
     * @param data      the fixture below {@code src/test/resources/com/example}, such as
     *                  {@code reference/handlers/EngineOnlyMistakes.java.sample}
     * @param directory the directory that receives the source tree
     * @return the copied source file
     */
    public static Path fixture(final String data, final Path directory) {
        final String text = Samples.data(data);
        final Matcher declared = Pattern.compile("^package ([\\w.]+);", Pattern.MULTILINE).matcher(text);
        assertThat(declared.find()).as("the fixture %s declares a package", data).isTrue();
        final String name = data.substring(data.lastIndexOf('/') + 1).replace(".java.sample", ".java");
        final Path file = directory.resolve(declared.group(1).replace('.', '/')).resolve(name);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        return file;
    }

    /**
     * Compiles source files whether or not {@code javac} accepts them, and returns what it printed.
     *
     * <p>The class path is the one of the running tests, so a fixture can name the targets of a sample package.
     *
     * @param output    the directory for the class files
     * @param processor whether the annotation processor runs
     * @param files     the source files
     * @return every diagnostic, one per entry, each starting with its kind, such as {@code ERROR: AW1041 ...}
     */
    public static String compileAnyway(final Path output, final boolean processor, final List<Path> files) {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null,
                StandardCharsets.UTF_8)) {
            Files.createDirectories(output);
            manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(output));
            final List<String> options = List.of("-g", "-classpath", System.getProperty("java.class.path"),
                    "--release", "25", processor ? "-proc:full" : "-proc:none");
            compiler.getTask(null, manager, diagnostics, options, null,
                    manager.getJavaFileObjectsFromPaths(files)).call();
            final StringBuilder printed = new StringBuilder();
            for (final Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                printed.append(diagnostic.getKind()).append(": ").append(diagnostic.getMessage(null)).append('\n');
            }
            return printed.toString();
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /**
     * Compiles a fixture twice: once with the annotation processor, to see what it reports while {@code javac} runs,
     * and once without, so that its weaves can be handed to the engine although the processor refuses them.
     *
     * @param data the fixture below {@code src/test/resources/com/example}
     * @param work an empty directory
     * @return what the processor printed, and the directory of the classes compiled without it
     */
    public static Compiled compileFixture(final String data, final Path work) {
        final Path source = fixture(data, work.resolve("src"));
        final String printed = compileAnyway(work.resolve("checked"), true, List.of(source));
        final Path classes = work.resolve("classes");
        final String unchecked = compileAnyway(classes, false, List.of(source));
        assertThat(codes(unchecked, "ERROR")).as(unchecked).isEmpty();
        assertThat(unchecked).as("%s compiles without the processor", data).doesNotContain("ERROR: ");
        return new Compiled(printed, classes);
    }

    /**
     * A fixture compiled by {@link #compileFixture(String, Path)}.
     *
     * @param processorOutput what {@code javac} printed while the annotation processor ran
     * @param classes         the class files compiled without the processor
     * @author Erik Pförtner
     * @since 0.1.0
     */
    public record Compiled(String processorOutput, Path classes) {

        /**
         * Lists the codes the annotation processor reported as errors.
         *
         * @return the codes in the order printed, each once
         */
        public Set<String> processorErrors() {
            return codes(this.processorOutput, "ERROR");
        }
    }

    /**
     * Lists the diagnostic codes in the output of {@link #compileAnyway(Path, boolean, List)}.
     *
     * @param printed the output
     * @param kind    the kind to keep, such as {@code ERROR}
     * @return the codes in the order printed, each once
     */
    public static Set<String> codes(final String printed, final String kind) {
        final Set<String> codes = new LinkedHashSet<>();
        final Matcher matcher = CODE.matcher(printed);
        while (matcher.find()) {
            if (matcher.group(1).equals(kind)) {
                codes.add(matcher.group(2));
            }
        }
        return codes;
    }

    /**
     * Opens a class loader over a directory of compiled fixtures, with the test class path as its parent.
     *
     * @param classes the directory
     * @return the loader; the caller closes it
     */
    public static URLClassLoader loader(final Path classes) {
        try {
            return new URLClassLoader(new URL[] {classes.toUri().toURL()},
                    ReferenceSamples.class.getClassLoader());
        } catch (final MalformedURLException failed) {
            throw new IllegalArgumentException(failed);
        }
    }

    /**
     * Weaves a target with one weave in memory, as the testkit does.
     *
     * <p>A weave whose declaration the engine refuses while reading it never reaches the target; the codes of that
     * refusal are returned instead, read from the message of the exception the testkit throws.
     *
     * @param weave  the weave class
     * @param target the target class
     * @return the codes the engine reported, in order, each once
     */
    public static List<String> engineCodes(final Class<?> weave, final Class<?> target) {
        final Weaving weaving;
        try {
            weaving = Weaving.of(weave);
        } catch (final IllegalArgumentException refused) {
            final List<String> codes = new ArrayList<>();
            final Matcher matcher = Pattern.compile("AW\\d{4}").matcher(String.valueOf(refused.getMessage()));
            while (matcher.find()) {
                if (!codes.contains(matcher.group())) {
                    codes.add(matcher.group());
                }
            }
            return codes;
        }
        final WeaveResult result = weaving.weave(target);
        return List.copyOf(new LinkedHashSet<>(result.codes(Severity.DEBUG)));
    }

    /**
     * Asserts that a page of the guide shows each text, after its character entities are resolved.
     *
     * @param topic the topic below {@code docs/topics}, such as {@code reference/selector-syntax.topic}
     * @param texts the texts
     */
    public static void assertPageShows(final String topic, final String... texts) {
        final Path file = Samples.moduleRoot().getParent().resolve("docs/topics").resolve(topic);
        final String page;
        try {
            page = Files.readString(file, StandardCharsets.UTF_8)
                    .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&amp;", "&");
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        for (final String text : texts) {
            assertThat(page).as("%s shows %s", topic, text).contains(text);
        }
    }
}
