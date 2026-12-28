package de.splatgames.aether.weaver.examples.support;

import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.logging.Log;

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
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the drivers of the section "Apply weaves" the way a reader runs them: a goal of the Maven plugin with
 * parameters, the Java agent in a separate JVM, and a jar built from a directory of classes.
 *
 * <p>Everything that changes from run to run, such as the temporary directory of a test and the fingerprint of a
 * plan, is removed by {@link #withoutRunDetails(String, Path)} before a test compares a printed text with a data
 * file.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class Drivers {

    /** How long a child JVM may run before the sample counts as hanging. */
    private static final int TIMEOUT_SECONDS = 90;

    private Drivers() {
        throw new AssertionError("no instances");
    }

    /**
     * Runs one goal of the Maven plugin with the given parameters and returns what it logged.
     *
     * <p>The parameters are set on the fields Maven would inject. A goal that fails the build does not throw here:
     * the result ends with {@code [INFO] BUILD FAILURE} and its message after
     * {@code [ERROR]}, which Maven prints within a longer line.
     *
     * @param mojo       the goal, such as {@code new WeaveMojo()}
     * @param parameters the field names and their values
     * @return what the goal logged, one line per message
     */
    public static String goal(final AbstractMojo mojo, final Map<String, Object> parameters) {
        final PrintStream before = System.out;
        final ByteArrayOutputStream logged = new ByteArrayOutputStream();
        System.setOut(new PrintStream(logged, true, StandardCharsets.UTF_8));
        try {
            mojo.setLog(new MavenLog(System.out));
            for (final Map.Entry<String, Object> parameter : parameters.entrySet()) {
                set(mojo, parameter.getKey(), parameter.getValue());
            }
            try {
                mojo.execute();
            } catch (final MojoExecutionException failed) {
                System.out.println("[INFO] BUILD FAILURE");
                System.out.println("[ERROR] " + failed.getMessage());
            }
        } catch (final Exception unusable) {
            throw new AssertionError("the goal could not run", unusable);
        } finally {
            System.setOut(before);
        }
        return logged.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    /**
     * Writes a jar with the manifest the module {@code aether-weaver-agent} gives its own jar.
     *
     * <p>The jar holds no classes. The classes of the agent and of what it needs stand on the class path of the
     * child JVM, as they do in a reader's application.
     *
     * @param directory where the jar is written
     * @return the jar
     */
    public static Path agentJar(final Path directory) {
        final Manifest manifest = new Manifest();
        final Attributes main = manifest.getMainAttributes();
        main.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        main.putValue("Premain-Class", "de.splatgames.aether.weaver.agent.WeaverAgent");
        main.putValue("Agent-Class", "de.splatgames.aether.weaver.agent.WeaverAgent");
        main.putValue("Can-Retransform-Classes", "true");
        main.putValue("Can-Redefine-Classes", "true");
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
     * Packs a directory of classes into a jar, with further entries given as name and text.
     *
     * @param classes the directory
     * @param jar     the jar to write
     * @param extra   pairs of entry name and content, such as a signature file
     * @return the jar
     */
    public static Path jar(final Path classes, final Path jar, final String... extra) {
        try {
            Files.createDirectories(jar.getParent());
            try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(jar));
                 Stream<Path> files = Files.walk(classes)) {
                for (final Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                    final String name = classes.relativize(file).toString().replace(File.separatorChar, '/');
                    out.putNextEntry(new ZipEntry(name));
                    out.write(Files.readAllBytes(file));
                    out.closeEntry();
                }
                for (int i = 0; i + 1 < extra.length; i += 2) {
                    out.putNextEntry(new ZipEntry(extra[i]));
                    out.write(extra[i + 1].getBytes(StandardCharsets.UTF_8));
                    out.closeEntry();
                }
            }
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        return jar;
    }

    /**
     * Returns the class path of Aether Weaver in this build, without the samples themselves.
     *
     * <p>A child JVM gets this and the directory of its own sample, so it sees the classes of Aether Weaver but no
     * sample class of another page.
     *
     * @return the entries of {@code java.class.path} except the output directories of this module
     */
    public static List<Path> aetherWeaver() {
        final Path module = Samples.moduleRoot().toAbsolutePath().normalize();
        final List<Path> entries = new ArrayList<>();
        for (final String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            final Path path = Path.of(entry).toAbsolutePath().normalize();
            if (!path.startsWith(module.resolve("target"))) {
                entries.add(path);
            }
        }
        return entries;
    }

    /**
     * Joins class path entries.
     *
     * @param first the first entries
     * @param more  further entries
     * @return one list
     */
    public static List<Path> classpath(final List<Path> first, final Path... more) {
        final List<Path> all = new ArrayList<>(List.of(more));
        all.addAll(first);
        return all;
    }

    /**
     * Starts a separate JVM, waits for it, and returns its exit status and what it printed.
     *
     * <p>Standard output and standard error are joined and read as UTF-8, and the child is told to write UTF-8,
     * so the dash on the lines of the agent arrives as it does on a UTF-8 console.
     *
     * @param classpath  the class path of the child
     * @param jvmOptions options before the main class
     * @param mainClass  the main class
     * @param arguments  the arguments of {@code main}
     * @return the exit status and the printed text with line ends as {@code \n}
     */
    public static Exit java(final List<Path> classpath, final List<String> jvmOptions, final String mainClass,
                            final String... arguments) {
        final List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-Dstdout.encoding=UTF-8");
        command.add("-Dstderr.encoding=UTF-8");
        command.addAll(jvmOptions);
        command.add("-cp");
        command.add(String.join(File.pathSeparator, classpath.stream().map(Path::toString).toList()));
        command.add(mainClass);
        command.addAll(List.of(arguments));
        try {
            final Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            final String printed = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)).as("the sample did not finish").isTrue();
            return new Exit(process.exitValue(), printed.replace("\r\n", "\n"));
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        } catch (final InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted", interrupted);
        }
    }

    /**
     * Removes what changes from run to run: the directory of the test, plan fingerprints, and the version.
     *
     * <p>The directory becomes nothing, so a path below it reads as a path relative to the project. A fingerprint, any
     * run of at least 16 hexadecimal digits, becomes {@code <fingerprint>}.
     *
     * @param text the printed text
     * @param work the temporary directory of the test
     * @return the text without those parts
     */
    public static String withoutRunDetails(final String text, final Path work) {
        final String root = work.toAbsolutePath().toString();
        return text.replace(root + File.separator, "")
                .replace(root, ".")
                .replaceAll("\\b[0-9a-f]{16,}\\b", "<fingerprint>");
    }

    /**
     * Returns the lines of a text that contain a word, and the indented lines that follow each of them.
     *
     * @param text the text
     * @param word the word, such as a diagnostic code
     * @return those lines, each ending with a line end
     */
    public static String linesOf(final String text, final String word) {
        final StringBuilder kept = new StringBuilder();
        boolean inside = false;
        for (final String line : text.split("\n", -1)) {
            if (line.contains(word)) {
                inside = true;
            } else if (!line.startsWith(" ")) {
                inside = false;
            }
            if (inside) {
                kept.append(line).append('\n');
            }
        }
        return kept.toString();
    }

    /**
     * Asserts that a printed text equals a data file of the samples.
     *
     * <p>When they differ, the printed text is also written to {@code target/printed/} under the path of the data
     * file, so that a writer can look at what the run printed.
     *
     * <p>The printed text is compared in the form {@link Samples#asOnUnix(String)} gives it, the form the pages show.
     *
     * @param printed the text the run printed, already without run details
     * @param path    the data file below {@code com/example}, such as {@code buildtime/weave.txt}
     */
    public static void assertPrints(final String printed, final String path) {
        final String unix = Samples.asOnUnix(printed);
        final Path data = Samples.dataRoot().resolve(path);
        final String expected;
        try {
            expected = Files.exists(data) ? Files.readString(data).replace("\r\n", "\n") : null;
            if (!unix.equals(expected)) {
                final Path copy = Samples.moduleRoot().resolve("target").resolve("printed").resolve(path);
                Files.createDirectories(copy.getParent());
                Files.writeString(copy, unix);
            }
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        assertThat(unix).as("printed text against %s", path).isEqualTo(expected);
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

    /**
     * Logs the way Maven prints the log of a goal on the console: {@code [INFO]}, {@code [WARNING]} and
     * {@code [ERROR]} in front of the first line of each message, and no debug messages, as without {@code -X}.
     *
     * @author Erik Pförtner
     * @since 0.1.0
     */
    private static final class MavenLog implements Log {

        private final PrintStream out;

        MavenLog(final PrintStream out) {
            this.out = out;
        }

        private void print(final String level, final CharSequence content, final Throwable error) {
            if (content != null) {
                this.out.println("[" + level + "] " + content);
            }
            if (error != null) {
                this.out.println("[" + level + "] " + error);
            }
        }

        @Override
        public boolean isDebugEnabled() {
            return false;
        }

        @Override
        public void debug(final CharSequence content) {
            // Maven prints debug messages only with -X.
        }

        @Override
        public void debug(final CharSequence content, final Throwable error) {
            // Maven prints debug messages only with -X.
        }

        @Override
        public void debug(final Throwable error) {
            // Maven prints debug messages only with -X.
        }

        @Override
        public boolean isInfoEnabled() {
            return true;
        }

        @Override
        public void info(final CharSequence content) {
            print("INFO", content, null);
        }

        @Override
        public void info(final CharSequence content, final Throwable error) {
            print("INFO", content, error);
        }

        @Override
        public void info(final Throwable error) {
            print("INFO", null, error);
        }

        @Override
        public boolean isWarnEnabled() {
            return true;
        }

        @Override
        public void warn(final CharSequence content) {
            print("WARNING", content, null);
        }

        @Override
        public void warn(final CharSequence content, final Throwable error) {
            print("WARNING", content, error);
        }

        @Override
        public void warn(final Throwable error) {
            print("WARNING", null, error);
        }

        @Override
        public boolean isErrorEnabled() {
            return true;
        }

        @Override
        public void error(final CharSequence content) {
            print("ERROR", content, null);
        }

        @Override
        public void error(final CharSequence content, final Throwable error) {
            print("ERROR", content, error);
        }

        @Override
        public void error(final Throwable error) {
            print("ERROR", null, error);
        }
    }

    /**
     * The end of a child JVM.
     *
     * @param status  the exit status
     * @param printed what it printed to standard output and standard error
     * @author Erik Pförtner
     * @since 0.1.0
     */
    public record Exit(int status, String printed) {
    }

    /**
     * Returns an unmodifiable map of goal parameters, in the order given.
     *
     * @param pairs name and value, alternating
     * @return the map
     */
    public static Map<String, Object> parameters(final Object... pairs) {
        final Map<String, Object> map = new java.util.LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put((String) pairs[i], pairs[i + 1]);
        }
        return map;
    }
}
