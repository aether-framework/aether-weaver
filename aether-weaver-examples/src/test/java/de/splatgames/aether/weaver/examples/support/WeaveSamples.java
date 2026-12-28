package de.splatgames.aether.weaver.examples.support;

import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.api.diagnostic.Severity;
import de.splatgames.aether.weaver.testkit.WeaveResult;
import de.splatgames.aether.weaver.testkit.Weaving;

import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Runs the samples of the pages about writing weaves: weaves the targets in memory with the testkit, runs a
 * sample's {@code main} against the woven classes, and compiles a deliberately broken weave to read what the
 * annotation processor prints.
 *
 * <p>The samples are compiled by Maven but never woven by it, so the classes on the test class path are the
 * unwoven ones. {@link #runWoven(List, List, String)} defines the woven bytes and every other class of the
 * sample's package in a loader of its own, so {@code main} sees the woven target exactly as an application
 * would after the goal {@code weave}.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class WeaveSamples {

    private WeaveSamples() {
        throw new AssertionError("no instances");
    }

    /**
     * Weaves the targets with the given weaves and runs a main class against the result.
     *
     * @param weaves    the weave classes, and no others
     * @param targets   the classes to weave
     * @param mainClass the binary name of the class whose {@code main} runs
     * @return what {@code main} printed, and which classes of the package were loaded
     */
    public static Run runWoven(final List<Class<?>> weaves, final List<Class<?>> targets, final String mainClass) {
        final Weaving weaving = Weaving.of(weaves.toArray(Class<?>[]::new));
        final Map<String, byte[]> woven = new LinkedHashMap<>();
        for (final Class<?> target : targets) {
            final WeaveResult result = weaving.weave(target);
            assertNoErrors(result.diagnostics());
            assertThatWasWoven(result);
            woven.put(target.getName(), result.woven());
        }
        final String prefix = mainClass.substring(0, mainClass.lastIndexOf('.') + 1);
        final PackageLoader loader = new PackageLoader(prefix, woven);
        final String printed = Samples.printedBy(() -> {
            final Method main = loader.loadClass(mainClass).getMethod("main", String[].class);
            main.invoke(null, (Object) new String[0]);
        });
        return new Run(printed, Set.copyOf(loader.loaded));
    }

    /**
     * Weaves one target and returns the diagnostics as {@code Diagnostic.format()} prints them, one block each.
     *
     * @param target  the class to weave
     * @param atLeast the lowest severity to keep
     * @param weaves  the weave classes
     * @return the formatted diagnostics with line ends as {@code \n}, each block ending with a line end
     */
    public static String weaveDiagnostics(final Class<?> target, final Severity atLeast, final Class<?>... weaves) {
        final Weaving weaving = Weaving.of(weaves);
        final WeaveResult result = weaving.weave(target);
        return format(result.diagnostics(), atLeast);
    }

    /**
     * Formats diagnostics at or above a severity, one block each.
     *
     * @param diagnostics the diagnostics
     * @param atLeast     the lowest severity to keep
     * @return the formatted text with line ends as {@code \n}
     */
    public static String format(final List<Diagnostic> diagnostics, final Severity atLeast) {
        return diagnostics.stream()
                .filter(diagnostic -> diagnostic.severity().isAtLeast(atLeast))
                .map(diagnostic -> diagnostic.format().replace("\r\n", "\n") + "\n")
                .collect(Collectors.joining());
    }

    /**
     * Compiles source text from data files with the annotation processor, against the test class path, and
     * returns what {@code javac} printed whether or not the compilation succeeded.
     *
     * <p>The test class path holds every compiled sample, so a target of the sample's package is there as a class
     * file, as a class of a library is in a reader's build. The processor therefore checks the injection points
     * against its bytes while {@code javac} runs.
     *
     * @param output the directory for the class files
     * @param debug  whether to compile with {@code -g}, which writes the names of local variables
     * @param data   data files below {@code com/example}, each holding one class; the file name before the
     *               first dot is the class name
     * @return the result
     */
    public static Compiled compileData(final Path output, final boolean debug, final String... data) {
        return compileWith(output, debug, List.of(), data);
    }

    /**
     * Compiles sample sources together with source text from data files, as one compilation.
     *
     * @param output  the directory for the class files
     * @param debug   whether to compile with {@code -g}
     * @param sources source files of the samples, such as {@code Samples.sources(package, "Checkout")}
     * @param data    data files below {@code com/example}, each holding one class
     * @return the result, whether or not the compilation succeeded
     */
    public static Compiled compileWith(final Path output, final boolean debug, final List<Path> sources,
                                       final String... data) {
        try {
            final Path folder = Files.createDirectories(output.resolveSibling(output.getFileName() + "-src"));
            final List<Path> files = new ArrayList<>(sources);
            for (final String path : data) {
                final String fileName = path.substring(path.lastIndexOf('/') + 1);
                final Path file = folder.resolve(fileName.substring(0, fileName.indexOf('.')) + ".java");
                Files.writeString(file, Samples.data(path), StandardCharsets.UTF_8);
                files.add(file);
            }
            return compile(output, debug, files);
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /**
     * Compiles source files with the annotation processor against the test class path.
     *
     * @param output the directory for the class files
     * @param debug  whether to compile with {@code -g}
     * @param files  the source files
     * @return the result, whether or not the compilation succeeded
     */
    public static Compiled compile(final Path output, final boolean debug, final List<Path> files) {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        final DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null,
                StandardCharsets.UTF_8)) {
            Files.createDirectories(output);
            manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(output));
            final List<String> options = new ArrayList<>(List.of("-classpath",
                    System.getProperty("java.class.path"), "--release", "25", "-proc:full"));
            options.add(debug ? "-g" : "-g:none");
            final boolean compiled = compiler.getTask(null, manager, diagnostics, options, null,
                    manager.getJavaFileObjectsFromPaths(files)).call();
            final StringBuilder printed = new StringBuilder();
            for (final javax.tools.Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                printed.append(diagnostic.getKind()).append(": ")
                        .append(diagnostic.getMessage(null).replace("\r\n", "\n")).append('\n');
            }
            return new Compiled(compiled, printed.toString());
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    /**
     * Finds out when and how a broken weave from a data file is refused: compiles it with the processor against the
     * test class path, and when {@code javac} accepts it, weaves the target with it in memory.
     *
     * @param output the directory for the class files
     * @param target the class the weave names
     * @param data   the data file below {@code com/example} that holds the weave
     * @return when the weave was refused, and the diagnostics of that step at warning level and above
     */
    public static Diagnosis diagnose(final Path output, final Class<?> target, final String data) {
        return diagnose(output, target, data, new Class<?>[0]);
    }

    /**
     * Finds out when and how a broken weave from a data file is refused, woven together with other weaves.
     *
     * @param output    the directory for the class files
     * @param target    the class the weave names
     * @param data      the data file below {@code com/example} that holds the weave
     * @param alongside compiled weaves that the engine weaves together with it, after it
     * @return when the weave was refused, and the diagnostics of that step at warning level and above
     */
    public static Diagnosis diagnose(final Path output, final Class<?> target, final String data,
                                     final Class<?>... alongside) {
        final Compiled compiled = compileData(output, true, data);
        if (!compiled.succeeded()) {
            return new Diagnosis("compile", errorsOf(compiled.printed()));
        }
        final String fileName = data.substring(data.lastIndexOf('/') + 1);
        final String weave = target.getPackageName() + '.' + fileName.substring(0, fileName.indexOf('.'));
        try (URLClassLoader loader = new URLClassLoader(new URL[] {output.toUri().toURL()},
                WeaveSamples.class.getClassLoader())) {
            final Class<?>[] weaves = new Class<?>[alongside.length + 1];
            weaves[0] = loader.loadClass(weave);
            System.arraycopy(alongside, 0, weaves, 1, alongside.length);
            try {
                return new Diagnosis("weave", weaveDiagnostics(target, Severity.WARNING, weaves));
            } catch (final IllegalArgumentException refused) {
                return new Diagnosis("weave", refused.getMessage().replace("\r\n", "\n") + "\n");
            }
        } catch (final IOException | ClassNotFoundException failed) {
            throw new AssertionError(failed);
        }
    }

    /**
     * Compiles weaves of a sample again, alone, so that their targets come from the test class path as class files, as
     * the classes of a library do in a reader's build, and fails when the processor reports an error or a warning.
     *
     * @param output      the directory for the class files
     * @param packageName the package of the sample
     * @param names       the simple names of the weave classes
     */
    public static void assertCompilesAgainstClassFiles(final Path output, final String packageName,
                                                       final String... names) {
        final Compiled compiled = compile(output, true, Samples.sources(packageName, names));
        if (!compiled.succeeded() || !errorsOf(compiled.printed()).isEmpty()) {
            throw new AssertionError("the processor refused the weaves:\n" + compiled.printed());
        }
    }

    /**
     * Diagnoses several broken weaves of one folder, one block each headed by the class name and the time.
     *
     * @param work   a directory for the class files
     * @param target the class the weaves name
     * @param folder the folder below {@code com/example}, such as {@code points}
     * @param names  the class names; each is the data file {@code NAME.java.sample}
     * @return the blocks, each starting with {@code == NAME (compile)} or {@code == NAME (weave)}
     */
    public static String diagnoseAll(final Path work, final Class<?> target, final String folder,
                                     final String... names) {
        final StringBuilder text = new StringBuilder();
        for (final String name : names) {
            final Diagnosis diagnosis = diagnose(work.resolve(name), target, folder + '/' + name + ".java.sample");
            text.append("== ").append(name).append(" (").append(diagnosis.time()).append(")\n")
                    .append(diagnosis.diagnostics());
        }
        return text.toString();
    }

    /**
     * Returns the blocks of a {@code javac} output that are errors or warnings, without the kind in front.
     *
     * @param printed what {@code javac} printed, as {@link Compiled#printed()} holds it
     * @return each error or warning with its detail lines, as the processor wrote it
     */
    public static String errorsOf(final String printed) {
        final StringBuilder kept = new StringBuilder();
        boolean keeping = false;
        for (final String line : printed.split("\n")) {
            final int colon = line.indexOf(": ");
            final boolean header = colon > 0 && line.substring(0, colon).matches("[A-Z_]+");
            if (header) {
                final String kind = line.substring(0, colon);
                keeping = kind.equals("ERROR") || kind.contains("WARNING");
                if (keeping) {
                    kept.append(line.substring(colon + 2)).append('\n');
                }
            } else if (keeping) {
                kept.append(line).append('\n');
            }
        }
        return kept.toString();
    }

    /**
     * Compares a text with a data file. With the system property {@code samples.record} set and the file absent,
     * writes the file instead; a run without the property then compares it, after the writer has reviewed it.
     *
     * @param path   the data file below {@code com/example}
     * @param actual the text the sample produced
     */
    public static void assertData(final String path, final String actual) {
        final Path file = Samples.dataRoot().resolve(path);
        try {
            if (!Files.exists(file) && Boolean.getBoolean("samples.record")) {
                Files.writeString(file, actual, StandardCharsets.UTF_8);
                return;
            }
            final String expected = Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
            if (!expected.equals(actual)) {
                throw new AssertionError("data file " + path + " differs; expected:\n" + expected
                        + "\nbut the sample produced:\n" + actual);
            }
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    private static void assertNoErrors(final List<Diagnostic> diagnostics) {
        final String errors = format(diagnostics, Severity.ERROR);
        if (!errors.isEmpty()) {
            throw new AssertionError("weaving reported errors:\n" + errors);
        }
    }

    private static void assertThatWasWoven(final WeaveResult result) {
        if (!result.wasWoven()) {
            throw new AssertionError(result.binaryName() + " was not woven");
        }
    }

    /**
     * What a run printed and which classes of the sample's package it loaded.
     *
     * @param printed the text {@code main} printed, line ends as {@code \n}
     * @param loaded  the binary names of the classes of the package that were loaded
     */
    public record Run(String printed, Set<String> loaded) {
    }

    /**
     * The outcome of a compilation.
     *
     * @param succeeded whether {@code javac} produced class files
     * @param printed   each diagnostic as {@code KIND: message}, line ends as {@code \n}
     */
    public record Compiled(boolean succeeded, String printed) {
    }

    /**
     * When a broken weave was refused, and what was reported.
     *
     * @param time        {@code compile} when the annotation processor refused it, {@code weave} when the engine did
     * @param diagnostics the diagnostics, line ends as {@code \n}
     */
    public record Diagnosis(String time, String diagnostics) {
    }

    /** Defines the classes of one package itself, the woven targets from their woven bytes. */
    private static final class PackageLoader extends ClassLoader {

        private final String prefix;
        private final Map<String, byte[]> woven;
        private final Set<String> loaded = ConcurrentHashMap.newKeySet();

        PackageLoader(final String prefix, final Map<String, byte[]> woven) {
            super(WeaveSamples.class.getClassLoader());
            this.prefix = prefix;
            this.woven = woven;
        }

        @Override
        protected Class<?> loadClass(final String name, final boolean resolve) throws ClassNotFoundException {
            if (!name.startsWith(this.prefix) || name.substring(this.prefix.length()).contains(".")) {
                return super.loadClass(name, resolve);
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> type = findLoadedClass(name);
                if (type == null) {
                    final byte[] bytes = this.woven.containsKey(name) ? this.woven.get(name) : bytesOf(name);
                    type = defineClass(name, bytes, 0, bytes.length);
                    this.loaded.add(name);
                }
                if (resolve) {
                    resolveClass(type);
                }
                return type;
            }
        }

        private byte[] bytesOf(final String name) throws ClassNotFoundException {
            final String resource = name.replace('.', '/') + ".class";
            try (InputStream in = getParent().getResourceAsStream(resource)) {
                if (in == null) {
                    throw new ClassNotFoundException(name);
                }
                return in.readAllBytes();
            } catch (final IOException failed) {
                throw new ClassNotFoundException(name + " is unreadable", failed);
            }
        }
    }
}
