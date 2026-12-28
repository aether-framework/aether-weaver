package de.splatgames.aether.weaver.examples.support;

import de.splatgames.aether.weaver.maven.WeaveMojo;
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
import java.io.InputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the samples of the documentation the way a reader runs them.
 *
 * <p>A sample is a set of source files below {@code src/test/java/com/example}. The helpers here compile those files
 * from their text with {@code javac}, with or without the annotation processor, run the real build-time goal over
 * the result, and start a separate JVM on it. What a page shows as output is what one of these runs printed.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class Samples {

    /** How long a child JVM may run before the sample counts as hanging. */
    private static final int TIMEOUT_SECONDS = 60;

    /** The source root of the samples, relative to the module. */
    private static final Path SOURCES = Path.of("src", "test", "java");

    /** The resource root of the data files of the samples, relative to the module. */
    private static final Path RESOURCES = Path.of("src", "test", "resources");

    private Samples() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the source files of one sample package, sorted by name.
     *
     * @param packageName the package, such as {@code com.example.quickstart}
     * @param names       the simple names of the classes to take; all of the package when empty
     * @return the files
     */
    public static List<Path> sources(final String packageName, final String... names) {
        final Path folder = moduleRoot().resolve(SOURCES).resolve(packageName.replace('.', File.separatorChar));
        if (names.length > 0) {
            final List<Path> files = new ArrayList<>();
            for (final String name : names) {
                files.add(folder.resolve(name + ".java"));
            }
            return files;
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> file.toString().endsWith(".java")).sorted().toList();
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /**
     * Compiles source files into a directory, as {@code javac} in a reader's build does.
     *
     * @param output    the directory for the class files
     * @param processor whether the annotation processor runs, as with {@code <proc>full</proc>}
     * @param files     the source files
     * @return the warnings and errors that {@code javac} printed, one per line
     */
    public static String compile(final Path output, final boolean processor, final List<Path> files) {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null,
                StandardCharsets.UTF_8)) {
            Files.createDirectories(output);
            manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(output));
            final List<String> options = List.of("-classpath", System.getProperty("java.class.path"),
                    "--release", "25", processor ? "-proc:full" : "-proc:none");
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
     * Runs the goal {@code weave} of the Maven plugin over a directory of class files, in place.
     *
     * @param classes the directory, which plays {@code target/classes}
     * @return what the goal logged, one line per message
     */
    public static String weaveAtBuildTime(final Path classes) {
        final PrintStream before = System.out;
        final ByteArrayOutputStream logged = new ByteArrayOutputStream();
        System.setOut(new PrintStream(logged, true, StandardCharsets.UTF_8));
        try {
            final WeaveMojo mojo = new WeaveMojo();
            mojo.setLog(new SystemStreamLog());
            set(mojo, "classesDirectory", classes.toFile());
            mojo.execute();
        } catch (final Exception failed) {
            throw new AssertionError("the goal weave failed", failed);
        } finally {
            System.setOut(before);
        }
        return normalized(logged.toString(StandardCharsets.UTF_8));
    }

    /**
     * Starts a separate JVM and returns what it printed to standard output and standard error.
     *
     * <p>The child writes both streams as UTF-8, whatever the console encoding of the system is, so that a dash or an
     * arrow on a line of the agent arrives as it does on a UTF-8 console and not as a question mark.
     *
     * @param classpath the class path of the child, and nothing else
     * @param jvmOptions options before the main class, such as {@code -javaagent:...}
     * @param mainClass the main class
     * @return the printed text with line ends as {@code \n}
     */
    public static String run(final List<Path> classpath, final List<String> jvmOptions, final String mainClass) {
        final List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-Dstdout.encoding=UTF-8");
        command.add("-Dstderr.encoding=UTF-8");
        command.addAll(jvmOptions);
        command.add("-cp");
        command.add(String.join(File.pathSeparator, classpath.stream().map(Path::toString).toList()));
        command.add(mainClass);
        try {
            final Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            final String printed = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)).as("the sample did not finish").isTrue();
            assertThat(process.exitValue()).as("the sample failed:%n%s", printed).isZero();
            return normalized(printed);
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        } catch (final InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted", interrupted);
        }
    }

    /**
     * Runs code in this JVM and returns what it printed to standard output.
     *
     * @param program the code
     * @return the printed text with line ends as {@code \n}
     */
    public static String printedBy(final Program program) {
        final PrintStream before = System.out;
        final ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        try {
            program.run();
        } catch (final Exception failed) {
            throw new AssertionError("the sample failed", failed);
        } finally {
            System.setOut(before);
        }
        return normalized(printed.toString(StandardCharsets.UTF_8));
    }

    /**
     * Reads a data file of the samples, below {@code src/test/resources/com/example}.
     *
     * @param path the path below {@code com/example}, such as {@code quickstart/output.txt}
     * @return the content with line ends as {@code \n}
     */
    public static String data(final String path) {
        try (InputStream in = Samples.class.getResourceAsStream("/com/example/" + path)) {
            assertThat(in).as("data file %s", path).isNotNull();
            return normalized(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /**
     * Returns the value of one variable of {@code docs/v.list}, such as {@code version}.
     *
     * @param name the variable
     * @return its value
     */
    public static String variable(final String name) {
        try {
            final String list = Files.readString(moduleRoot().getParent().resolve("docs").resolve("v.list"));
            final Matcher matcher = Pattern.compile("name=\"" + Pattern.quote(name) + "\" value=\"([^\"]+)\"")
                    .matcher(list);
            assertThat(matcher.find()).as("variable %s in docs/v.list", name).isTrue();
            return matcher.group(1);
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /**
     * Returns the directory of this module, whatever directory the build runs in.
     *
     * @return the directory that holds {@code src/test/java}
     */
    public static Path moduleRoot() {
        Path candidate = Path.of("").toAbsolutePath();
        for (int depth = 0; depth < 4 && candidate != null; depth++) {
            if (Files.isDirectory(candidate.resolve(SOURCES).resolve("com").resolve("example"))) {
                return candidate;
            }
            final Path child = candidate.resolve("aether-weaver-examples");
            if (Files.isDirectory(child.resolve(SOURCES))) {
                return child;
            }
            candidate = candidate.getParent();
        }
        throw new IllegalStateException("cannot find aether-weaver-examples from " + Path.of("").toAbsolutePath());
    }

    /**
     * Returns the resource root of the samples.
     *
     * @return {@code src/test/resources/com/example} of this module
     */
    public static Path dataRoot() {
        return moduleRoot().resolve(RESOURCES).resolve("com").resolve("example");
    }

    /**
     * Returns printed text in the form the pages show, which is the form Linux and macOS print.
     *
     * <p>Windows prints the same text with two differences. Lines that the code joins with
     * {@link System#lineSeparator()}, as {@code Diagnostic.format()} does, end with {@code \r\n}, and a relative path
     * such as {@code target/woven} has backslashes. Both are turned into their Unix form here; on Linux and macOS only
     * the line ends are touched, and those are already {@code \n}. No data file of the samples holds a backslash, so
     * the replacement cannot hide a difference that a page would show.
     *
     * <p>Remove run details such as the temporary directory before calling this, because they are matched in the form
     * the system printed them.
     *
     * @param printed the printed text
     * @return the text with {@code \n} line ends and {@code /} between the parts of a path
     */
    public static String asOnUnix(final String printed) {
        final String lines = normalized(printed);
        return File.separatorChar == '/' ? lines : lines.replace(File.separatorChar, '/');
    }

    private static String normalized(final String text) {
        return text.replace("\r\n", "\n");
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

    /** Code that may throw, run for its printed output. */
    @FunctionalInterface
    public interface Program {

        /**
         * Runs the code.
         *
         * @throws Exception whatever the code throws
         */
        void run() throws Exception;
    }
}
