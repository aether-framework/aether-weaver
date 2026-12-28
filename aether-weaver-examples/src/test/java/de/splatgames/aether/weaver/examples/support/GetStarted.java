package de.splatgames.aether.weaver.examples.support;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Helpers for the pages of the section "Get started": a first compilation, what a class declares, and what a program
 * prints when it fails.
 *
 * <p>{@link Samples} covers runs that succeed. The pages of "Get started" also show the note of a reader's first
 * compilation, the members of a class before and after weaving, and the first line a JVM prints when a class that
 * the woven code needs is missing.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class GetStarted {

    /** How long a child JVM may run before the sample counts as hanging. */
    private static final int TIMEOUT_SECONDS = 60;

    private GetStarted() {
        throw new AssertionError("no instances");
    }

    /**
     * Lists the fields and methods of a class file, private ones included, as {@code javap -p} prints them.
     *
     * @param classFile the class file
     * @return the listing with line ends as {@code \n}
     */
    public static String members(final Path classFile) {
        final java.util.spi.ToolProvider javap = java.util.spi.ToolProvider.findFirst("javap")
                .orElseThrow(() -> new AssertionError("javap is not in this JDK"));
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();
        final int status;
        try (PrintWriter outWriter = new PrintWriter(out, true, StandardCharsets.UTF_8);
             PrintWriter errWriter = new PrintWriter(err, true, StandardCharsets.UTF_8)) {
            status = javap.run(outWriter, errWriter, "-p", classFile.toString());
        }
        assertThat(status).as("javap failed: %s", err.toString(StandardCharsets.UTF_8)).isZero();
        return out.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    /**
     * Compiles source files with the annotation processor on a class path without the compiled samples.
     *
     * <p>{@link Samples#compile} uses the class path of the tests, which holds every sample class that Maven compiled
     * already. A reader's first build has none of them, so the processor cannot read the class file of a target that
     * is compiled in the same run. This method compiles the way that first build does.
     *
     * @param output the directory for the class files
     * @param files  the source files
     * @return the warnings, notes, and errors that {@code javac} printed, one per line
     */
    public static String compileAlone(final Path output, final List<Path> files) {
        final String classpath = String.join(File.pathSeparator, Stream.of(
                        System.getProperty("java.class.path").split(Pattern.quote(File.pathSeparator)))
                .filter(entry -> !Path.of(entry).endsWith("test-classes"))
                .toList());
        return compile(output, files, List.of("-classpath", classpath, "--release", "25", "-proc:full"));
    }

    /**
     * Compiles source files with the processor on the class path and no {@code -proc} option, as a Maven build does
     * without {@code <proc>full</proc>}.
     *
     * @param output the directory for the class files
     * @param files  the source files
     * @return the warnings, notes, and errors that {@code javac} printed, one per line
     */
    public static String compileWithoutProcOption(final Path output, final List<Path> files) {
        return compile(output, files, List.of("-classpath", System.getProperty("java.class.path"), "--release", "25"));
    }

    private static String compile(final Path output, final List<Path> files, final List<String> options) {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null,
                StandardCharsets.UTF_8)) {
            Files.createDirectories(output);
            manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(output));
            final boolean compiled = compiler.getTask(null, manager, diagnostics, options, null,
                    manager.getJavaFileObjectsFromPaths(files)).call();
            final StringBuilder printed = new StringBuilder();
            for (final Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                printed.append(diagnostic.getKind()).append(": ").append(diagnostic.getMessage(null)).append('\n');
            }
            assertThat(compiled).as("the sample must compile:%n%s", printed).isTrue();
            return printed.toString();
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /**
     * Starts a separate JVM that is expected to fail, and returns what it printed.
     *
     * @param classpath the class path of the child, and nothing else
     * @param mainClass the main class
     * @return standard output and standard error together, with line ends as {@code \n}
     */
    public static String runFailing(final List<Path> classpath, final String mainClass) {
        final List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-cp");
        command.add(String.join(File.pathSeparator, classpath.stream().map(Path::toString).toList()));
        command.add(mainClass);
        try {
            final Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            final String printed = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)).as("the sample did not finish").isTrue();
            assertThat(process.exitValue()).as("the sample was expected to fail:%n%s", printed).isNotZero();
            return printed.replace("\r\n", "\n");
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        } catch (final InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted", interrupted);
        }
    }
}
