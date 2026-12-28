package de.splatgames.aether.weaver.examples.support;

import de.splatgames.aether.weaver.maven.StubsMojo;
import de.splatgames.aether.weaver.maven.WeaveMojo;
import org.apache.maven.model.Build;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.logging.SystemStreamLog;
import org.apache.maven.project.MavenProject;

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
import java.util.Locale;

/**
 * Compiles weave declarations that may be wrong, and runs the goals of the Maven plugin over them, without
 * requiring that anything succeeds.
 *
 * <p>The pages about weave declarations show what {@code javac} and the goal {@code weave} print for a mistake.
 * {@link Samples#compile} fails on a compilation error, so these helpers keep the printed text instead: the
 * diagnostics of {@code javac} as the console prints them after the file name and line, and the lines that the
 * goals log. A broken sample is a data file below {@code src/test/resources/com/example}, so that the build of
 * this module does not compile it.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class Declarations {

    private Declarations() {
        throw new AssertionError("no instances");
    }

    /**
     * Writes the text of a data file as a source file, so that {@code javac} can read it.
     *
     * @param folder    the source root to write below
     * @param data      the data file below {@code com/example}, such as {@code problems/MethodNotFound.java.sample}
     * @param className the binary name of the class the text declares
     * @return the written file
     */
    public static Path source(final Path folder, final String data, final String className) {
        final Path file = folder.resolve(className.replace('.', File.separatorChar) + ".java");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, Samples.data(data), StandardCharsets.UTF_8);
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
        return file;
    }

    /**
     * Compiles a library without the annotation processor, as a jar on the reader's class path was compiled.
     *
     * @param output the directory for the class files
     * @param files  the source files
     * @return {@code output}
     */
    public static Path library(final Path output, final List<Path> files) {
        final Compiled compiled = compile(output, List.of(), false, files);
        if (!compiled.succeeded()) {
            throw new AssertionError("the library must compile:\n" + compiled.printed());
        }
        return output;
    }

    /**
     * Compiles source files with the annotation processor and keeps what {@code javac} printed, whether or not
     * the compilation succeeded.
     *
     * @param output    the directory for the class files
     * @param classpath further class path entries in front of the test class path, such as a library
     * @param files     the source files
     * @return the outcome and the printed diagnostics
     */
    public static Compiled compileWithProcessor(final Path output, final List<Path> classpath,
                                                final List<Path> files) {
        return compile(output, classpath, true, files);
    }

    /**
     * Runs the goal {@code weave} over a directory of class files and keeps what it logged, whether or not it
     * failed the build.
     *
     * @param classes   the directory, which plays {@code target/classes}
     * @param classpath the compile class path of the project, searched for extension declarations
     * @return the outcome and the logged lines
     */
    public static GoalRun weave(final Path classes, final List<Path> classpath) {
        final WeaveMojo mojo = new WeaveMojo();
        return run(mojo, () -> {
            set(mojo, "classesDirectory", classes.toFile());
            set(mojo, "project", project(classpath, classes));
        });
    }

    /**
     * Runs the goal {@code stubs} for a compile class path and keeps what it logged.
     *
     * @param output    the directory for the stubs, which plays {@code target/aether-weaver/stubs}
     * @param classpath the compile class path of the project
     * @param ownOutput the output directory of the project, or {@code null} when it has none
     * @return the outcome and the logged lines
     */
    public static GoalRun stubs(final Path output, final List<Path> classpath, final Path ownOutput) {
        final StubsMojo mojo = new StubsMojo();
        return run(mojo, () -> {
            set(mojo, "outputDirectory", output.toFile());
            set(mojo, "project", project(classpath, ownOutput));
        });
    }

    private static Compiled compile(final Path output, final List<Path> classpath, final boolean processor,
                                    final List<Path> files) {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null,
                StandardCharsets.UTF_8)) {
            Files.createDirectories(output);
            manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(output));
            final List<String> entries = new ArrayList<>();
            for (final Path entry : classpath) {
                entries.add(entry.toString());
            }
            entries.add(System.getProperty("java.class.path"));
            final List<String> options = List.of("-classpath", String.join(File.pathSeparator, entries),
                    "--release", "25", processor ? "-proc:full" : "-proc:none");
            final boolean succeeded = compiler.getTask(null, manager, diagnostics, options, null,
                    manager.getJavaFileObjectsFromPaths(files)).call();
            final StringBuilder printed = new StringBuilder();
            for (final Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                printed.append(kind(diagnostic.getKind())).append(": ")
                        .append(diagnostic.getMessage(Locale.ROOT)).append('\n');
            }
            return new Compiled(succeeded, normalized(printed.toString()));
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    private static String kind(final Diagnostic.Kind kind) {
        return switch (kind) {
            case ERROR -> "error";
            case WARNING, MANDATORY_WARNING -> "warning";
            case NOTE -> "Note";
            case OTHER -> "other";
        };
    }

    private static GoalRun run(final AbstractMojo mojo, final Setup setup) {
        final PrintStream out = System.out;
        final PrintStream err = System.err;
        final ByteArrayOutputStream logged = new ByteArrayOutputStream();
        final PrintStream capture = new PrintStream(logged, true, StandardCharsets.UTF_8);
        System.setOut(capture);
        System.setErr(capture);
        boolean failed = false;
        String failure = "";
        try {
            setup.apply();
            mojo.setLog(new SystemStreamLog());
            mojo.execute();
        } catch (final org.apache.maven.plugin.MojoExecutionException refused) {
            failed = true;
            failure = refused.getMessage();
        } catch (final Exception broken) {
            throw new AssertionError("the goal could not run", broken);
        } finally {
            System.setOut(out);
            System.setErr(err);
        }
        return new GoalRun(!failed, normalized(logged.toString(StandardCharsets.UTF_8)), failure);
    }

    private static MavenProject project(final List<Path> classpath, final Path ownOutput) {
        final List<String> elements = new ArrayList<>();
        for (final Path entry : classpath) {
            elements.add(entry.toString());
        }
        final MavenProject project = new MavenProject() {
            @Override
            public List<String> getCompileClasspathElements() {
                return elements;
            }
        };
        if (ownOutput != null) {
            final Build build = new Build();
            build.setOutputDirectory(ownOutput.toString());
            project.setBuild(build);
        }
        return project;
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

    /** Sets the parameters of a goal before it runs. */
    @FunctionalInterface
    private interface Setup {

        /**
         * Sets the parameters.
         *
         * @throws Exception if a parameter cannot be set
         */
        void apply() throws Exception;
    }

    /**
     * What a compilation printed.
     *
     * @param succeeded whether {@code javac} produced class files
     * @param printed   one diagnostic per entry, each as {@code kind: message}, with line ends as {@code \n}
     */
    public record Compiled(boolean succeeded, String printed) {
    }

    /**
     * What a goal logged.
     *
     * @param succeeded whether the goal let the build continue
     * @param logged    the logged lines, with line ends as {@code \n}
     * @param failure   the message the build failed with, or an empty string
     */
    public record GoalRun(boolean succeeded, String logged, String failure) {

        /**
         * Returns the lines a reader sees in a build log at the default level.
         *
         * <p>Debug lines are left out, because Maven does not print them unless asked, and so are the lines of
         * the logging library that the test class path brings along.
         *
         * @return the lines at info level and above, each ending with {@code \n}
         */
        public String reported() {
            final StringBuilder lines = new StringBuilder();
            boolean debug = false;
            for (final String line : this.logged.split("\n", -1)) {
                if (line.startsWith("[")) {
                    debug = line.startsWith("[debug]");
                }
                if (debug || line.startsWith("SLF4J:") || line.isEmpty()) {
                    continue;
                }
                lines.append(line).append('\n');
            }
            return lines.toString();
        }
    }
}
