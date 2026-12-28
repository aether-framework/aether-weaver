package de.splatgames.aether.weaver.examples.support;

import de.splatgames.aether.weaver.maven.WeaveMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.logging.SystemStreamLog;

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
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the samples of the test-and-diagnose section where they go wrong on purpose.
 *
 * <p>{@link Samples} asserts that a sample compiles and that the goal {@code weave} succeeds. The pages of
 * "Test and diagnose" show what a reader sees when neither holds: the compiler's diagnostics, the log of a failed
 * goal, the explain report and the dump. These helpers run the same tools and return what they printed instead of
 * failing.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class Diagnosing {

    private Diagnosing() {
        throw new AssertionError("no instances");
    }

    /**
     * Compiles source files and returns what {@code javac} printed, whether or not the compilation succeeded.
     *
     * @param output    the directory for the class files
     * @param processor whether the annotation processor runs
     * @param files     the source files; a file whose name does not end in {@code .java} is copied to one that does
     * @return one block per diagnostic, {@code KIND: message}, and a last line {@code compiled: true} or {@code false}
     */
    public static String compile(final Path output, final boolean processor, final List<Path> files) {
        return compile(output, processor, files, System.getProperty("java.class.path"));
    }

    /**
     * Compiles source files as {@link #compile(Path, boolean, List)} does, as a project of their own: the test classes
     * of this module stay off the class path, so that every class the sources name comes from the sources.
     *
     * @param output    the directory for the class files
     * @param processor whether the annotation processor runs
     * @param files     the source files
     * @return what {@link #compile(Path, boolean, List)} returns
     */
    public static String compileAlone(final Path output, final boolean processor, final List<Path> files) {
        return compile(output, processor, files, withoutTestClasses());
    }

    private static String withoutTestClasses() {
        final List<String> entries = new ArrayList<>();
        for (final String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            if (!entry.contains("test-classes")) {
                entries.add(entry);
            }
        }
        return String.join(File.pathSeparator, entries);
    }

    private static String compile(final Path output, final boolean processor, final List<Path> files,
                                  final String classpath) {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null,
                StandardCharsets.UTF_8)) {
            Files.createDirectories(output);
            manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(output));
            final List<String> options = List.of("-classpath",
                    output + File.pathSeparator + classpath,
                    "--release", "25", processor ? "-proc:full" : "-proc:none");
            final boolean compiled = compiler.getTask(null, manager, diagnostics, options, null,
                    manager.getJavaFileObjectsFromPaths(asJava(output, files))).call();
            final StringBuilder printed = new StringBuilder();
            for (final Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                printed.append(diagnostic.getKind()).append(": ").append(diagnostic.getMessage(null)).append('\n');
            }
            return printed.append("compiled: ").append(compiled).append('\n').toString().replace("\r\n", "\n");
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /**
     * Runs the goal {@code weave} over a directory of class files and returns its log, also when it fails the build.
     *
     * @param classes the directory, which plays {@code target/classes}
     * @param explain the value of {@code aether.weaver.explain}
     * @param dump    the value of {@code aether.weaver.dump}, or {@code null} for none
     * @return every line the goal logged on either stream as Maven's console prints it, without the debug lines that
     *         Maven hides unless it runs with {@code -X}, then {@code BUILD FAILURE: message} if the goal failed
     */
    public static String weaveAtBuildTime(final Path classes, final boolean explain, final Path dump) {
        return weaveAtBuildTime(classes, explain, dump, true);
    }

    /**
     * Runs the goal {@code weave} as {@link #weaveAtBuildTime(Path, boolean, Path)} does, with a chosen value of
     * {@code aether.weaver.failOnError}.
     *
     * @param classes     the directory, which plays {@code target/classes}
     * @param explain     the value of {@code aether.weaver.explain}
     * @param dump        the value of {@code aether.weaver.dump}, or {@code null} for none
     * @param failOnError the value of {@code aether.weaver.failOnError}
     * @return what {@link #weaveAtBuildTime(Path, boolean, Path)} returns
     */
    public static String weaveAtBuildTime(final Path classes, final boolean explain, final Path dump,
                                          final boolean failOnError) {
        final PrintStream out = System.out;
        final PrintStream err = System.err;
        final ByteArrayOutputStream logged = new ByteArrayOutputStream();
        final PrintStream both = new PrintStream(logged, true, StandardCharsets.UTF_8);
        System.setOut(both);
        System.setErr(both);
        String failure = "";
        try {
            final WeaveMojo mojo = new WeaveMojo();
            mojo.setLog(new SystemStreamLog());
            set(mojo, "classesDirectory", classes.toFile());
            set(mojo, "explain", explain);
            set(mojo, "failOnError", failOnError);
            if (dump != null) {
                set(mojo, "dumpDirectory", dump.toFile());
            }
            mojo.execute();
        } catch (final MojoExecutionException failed) {
            failure = "BUILD FAILURE: " + failed.getMessage() + "\n";
        } catch (final Exception failed) {
            throw new AssertionError("the goal weave could not run", failed);
        } finally {
            System.setOut(out);
            System.setErr(err);
        }
        return asMavenPrintsIt(logged.toString(StandardCharsets.UTF_8)) + failure;
    }

    /**
     * Turns the log of {@link SystemStreamLog} into what Maven's console prints for the same messages.
     *
     * <p>{@link SystemStreamLog} writes {@code [info]} where Maven writes {@code [INFO]}, and it prints debug messages
     * that Maven shows only with {@code -X}. A message of several lines keeps its lines.
     *
     * @param log the captured log
     * @return the log with Maven's level names and without debug messages
     */
    private static String asMavenPrintsIt(final String log) {
        final StringBuilder printed = new StringBuilder();
        boolean debug = false;
        for (final String line : log.replace("\r\n", "\n").split("\n", -1)) {
            if (line.startsWith("[")) {
                debug = line.startsWith("[debug] ");
            }
            if (debug || line.isEmpty() && printed.isEmpty()) {
                continue;
            }
            printed.append(line.replaceFirst("^\\[info\\] ?", "[INFO] ")
                    .replaceFirst("^\\[warn\\] ?", "[WARNING] ")
                    .replaceFirst("^\\[error\\] ?", "[ERROR] ").stripTrailing()).append('\n');
        }
        return printed.toString().replaceAll("\n+$", "\n");
    }

    /**
     * Runs a main class in a child JVM under the Java agent, with only the given directory and Aether Weaver itself on
     * the class path.
     *
     * <p>The agent jar holds nothing but its manifest; the agent classes come from the class path, as in the
     * cross-driver test of the project. The test classes of this module stay off the class path, because their
     * manifest names the weaves of every sample.
     *
     * @param work      a directory for the agent jar
     * @param classes   the class directory of the sample
     * @param arguments the agent arguments, such as {@code explain=true}
     * @param mainClass the main class
     * @return what the child printed on both streams
     */
    public static String runUnderAgent(final Path work, final Path classes, final String arguments,
                                       final String mainClass) {
        final Path jar = work.resolve("agent.jar");
        final Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().putValue("Premain-Class", "de.splatgames.aether.weaver.agent.WeaverAgent");
        manifest.getMainAttributes().putValue("Can-Retransform-Classes", "true");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
            out.flush();
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        final List<Path> classpath = new ArrayList<>();
        classpath.add(classes);
        for (final String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            if (!entry.contains("test-classes")) {
                classpath.add(Path.of(entry));
            }
        }
        return Samples.run(classpath, List.of("-javaagent:" + jar + "=" + arguments), mainClass);
    }

    /**
     * Asserts that a printed text equals a data file of the samples.
     *
     * <p>On a difference the printed text is also written below {@code target/docs-actual/com/example}, so that a
     * writer can read what the run printed and decide whether the data file or the sample is wrong.
     *
     * <p>The printed text is compared in the form {@link Samples#asOnUnix(String)} gives it, the form the pages show.
     *
     * @param path    the data file below {@code com/example}, such as {@code diagnose/explain.txt}
     * @param printed what the run printed
     */
    public static void assertMatchesData(final String path, final String printed) {
        final String unix = Samples.asOnUnix(printed);
        final Path data = Samples.dataRoot().resolve(path);
        final String expected;
        try {
            expected = Files.exists(data) ? Samples.data(path) : "(no data file " + path + ")";
            if (!expected.equals(unix)) {
                final Path actual = Samples.moduleRoot().resolve("target").resolve("docs-actual")
                        .resolve("com").resolve("example").resolve(path);
                Files.createDirectories(actual.getParent());
                Files.writeString(actual, unix, StandardCharsets.UTF_8);
            }
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        assertThat(unix).as("what the sample printed, against %s", path).isEqualTo(expected);
    }

    private static List<Path> asJava(final Path output, final List<Path> files) throws IOException {
        final Path sources = Files.createDirectories(output.resolveSibling(output.getFileName() + "-sources"));
        final List<Path> java = new ArrayList<>();
        for (final Path file : files) {
            final String name = file.getFileName().toString();
            if (name.endsWith(".java")) {
                java.add(file);
            } else {
                java.add(Files.copy(file, sources.resolve(name.substring(0, name.indexOf('.')) + ".java")));
            }
        }
        return java;
    }

    private static void set(final Object target, final String name, final Object value) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                final Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (final NoSuchFieldException notHere) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
