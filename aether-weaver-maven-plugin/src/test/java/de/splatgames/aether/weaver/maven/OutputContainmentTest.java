package de.splatgames.aether.weaver.maven;

import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.api.manifest.ManifestWriter;
import de.splatgames.aether.weaver.api.manifest.WeaveManifest;
import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.engine.extension.ExtensionIndex;
import org.apache.maven.artifact.DefaultArtifact;
import org.apache.maven.artifact.handler.DefaultArtifactHandler;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.logging.SystemStreamLog;
import org.apache.maven.project.MavenProject;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.lang.classfile.ClassFile;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * The plugin writes class files only below its output directories, whatever name a jar or a
 * manifest supplies for them.
 *
 * @author Erik Pförtner
 * @since 0.1.4
 */
class OutputContainmentTest {

    /** A receiver every test class path holds, so an extension on it rewrites a call. */
    private static final Class<?> RECEIVER = Manifests.class;

    @Nested
    @DisplayName("weaveDependencies, with the class name taken from a jar entry")
    class DependencyEntries {

        @Test
        @DisplayName("a plain entry name is written below the output directory")
        void plainNameIsWritten(@TempDir final Path directory) throws Exception {
            final Path output = directory.resolve("dependencies");

            final int written = weave(output, jar(directory, "probe/Caller.class"));

            assertThat(written).isEqualTo(1);
            assertThat(output.resolve("probe/Caller.class")).isRegularFile();
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
            "../escaped/probe/Caller.class",
            "probe/../../escaped/Caller.class",
            "..\\escaped\\probe\\Caller.class",
            "C:/escaped/probe/Caller.class",
            "probe//Caller.class",
            "./probe/Caller.class"
        })
        @DisplayName("a name that is not a plain class name is refused, and nothing is written")
        void unusualNameIsRefused(@NotNull final String entry, @TempDir final Path directory)
                throws Exception {
            final Path output = Files.createDirectories(directory.resolve("out").resolve("dependencies"));
            final Path jar = jar(directory, entry);

            assertThatThrownBy(() -> weave(output, jar))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("writes only below its output directories")
                    .hasMessageContaining(entry.substring(0, entry.length() - ".class".length()));
            assertThat(classFilesBelow(directory)).isEmpty();
        }

        @Test
        @DisplayName("an absolute entry name is refused, and nothing is written there")
        void absoluteNameIsRefused(@TempDir final Path directory) throws Exception {
            final Path output = directory.resolve("dependencies");
            final Path elsewhere = directory.resolve("elsewhere");
            final Path jar = jar(directory, elsewhere + "/probe/Caller.class");

            assertThatThrownBy(() -> weave(output, jar))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("writes only below its output directories");
            assertThat(elsewhere.resolve("probe/Caller.class")).doesNotExist();
        }

        @Test
        @DisplayName("a parent directory that is a symbolic link is refused, and nothing is written through it")
        void symlinkedParentIsRefused(@TempDir final Path directory) throws Exception {
            final Path output = directory.resolve("dependencies");
            final Path elsewhere = Files.createDirectories(directory.resolve("elsewhere"));
            Files.createDirectories(output);
            Files.createSymbolicLink(output.resolve("probe"), elsewhere);
            final Path jar = jar(directory, "probe/Caller.class");

            assertThatThrownBy(() -> weave(output, jar))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("writes only below its output directories");
            assertThat(elsewhere.resolve("Caller.class")).doesNotExist();
        }
    }

    @Nested
    @DisplayName("the weave goal with weaveDependencies")
    class WeaveGoal {

        @Test
        @DisplayName("a refused entry name fails the goal with a message naming the entry and the artefact")
        void refusalFailsTheGoal(@TempDir final Path directory) throws Exception {
            final Path classes = Files.createDirectories(directory.resolve("classes"));
            final Path output = directory.resolve("dependencies");
            final Path jar = jar(directory, "../escaped/probe/Caller.class");

            assertThatThrownBy(() -> weaveGoal(directory, classes, output, jar))
                    .isInstanceOf(MojoExecutionException.class)
                    .hasMessage("Aether Weaver writes only below its output directories: the class name "
                            + "'../escaped/probe/Caller' from library.jar does not name a class file below "
                            + output);
            assertThat(classFilesBelow(directory)).isEmpty();
        }
    }

    @Nested
    @DisplayName("stubs, with the class name taken from a manifest's receiver")
    class StubReceivers {

        @Test
        @DisplayName("an absolute receiver is refused with a build error, and the file there is left alone")
        void absoluteReceiverIsRefused(@TempDir final Path directory) throws Exception {
            final Path elsewhere = Files.createDirectories(directory.resolve("elsewhere"));
            final String receiver = elsewhere.resolve("Dropped").toString();
            assumeFalse(receiver.contains("."), "a binary name turns every dot into a slash");
            final Path planted = Path.of(receiver + ".class");
            final byte[] original = emptyClass("x.Dropped");
            Files.write(planted, original);

            assertThatThrownBy(() -> stubs(directory, extensionOn(receiver)))
                    .isInstanceOf(MojoExecutionException.class)
                    .hasMessageContaining("writes only below its output directories")
                    .hasMessageContaining(receiver);
            assertThat(planted).hasBinaryContent(original);
        }

        @Test
        @DisplayName("a parent directory that is a symbolic link is refused, and nothing is written through it")
        void symlinkedParentIsRefused(@TempDir final Path directory) throws Exception {
            final Path elsewhere = Files.createDirectories(directory.resolve("elsewhere"));
            final Path classpath = Files.createDirectories(directory.resolve("stubs").resolve("classpath"));
            Files.createSymbolicLink(classpath.resolve("de"), elsewhere);

            assertThatThrownBy(() -> stubs(directory, extensionOn(RECEIVER.getName())))
                    .isInstanceOf(MojoExecutionException.class)
                    .hasMessageContaining("writes only below its output directories");
            assertThat(classFilesBelow(elsewhere)).isEmpty();
        }

        @Test
        @DisplayName("a receiver on the class path is still stubbed into the classpath directory")
        void plainReceiverIsStubbed(@TempDir final Path directory) throws Exception {
            final Path stubs = stubs(directory, extensionOn(RECEIVER.getName()));

            assertThat(stubs.resolve("classpath/de/splatgames/aether/weaver/maven/Manifests.class"))
                    .isRegularFile();
        }
    }

    @Nested
    @DisplayName("the message of a refusal")
    class RefusalMessage {

        @Test
        @DisplayName("control characters of the name and its source are escaped, so the message stays one line")
        void controlCharactersAreEscaped() {
            final Path root = Path.of("out");

            assertThatThrownBy(() -> OutputPaths.classFile(root,
                    "../x\n[INFO] BUILD SUCCESS\n\u001b[2Ky\u0085\u202e\u007f", "the extension a\rb"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Aether Weaver writes only below its output directories: the class name "
                            + "'../x\\u000a[INFO] BUILD SUCCESS\\u000a\\u001b[2Ky\\u0085\\u202e\\u007f' "
                            + "from the extension a\\u000db does not name a class file below out");
        }
    }

    @Nested
    @DisplayName("receiver lookup on the class path")
    class ReceiverLookup {

        @Test
        @DisplayName("a name that leaves the class path entry is not looked up there")
        void nameLeavingTheEntryIsNotFound(@TempDir final Path directory) throws Exception {
            final Path entry = Files.createDirectories(directory.resolve("entry"));
            final Path outside = Files.createDirectories(directory.resolve("outside"));
            Files.write(outside.resolve("Secret.class"), emptyClass("x.Secret"));
            final Receivers receivers = new Receivers(List.of(entry));

            assertThat(receivers.find("../outside/Secret")).isEmpty();
            assertThat(receivers.find(outside.resolve("Secret").toString())).isEmpty();
        }

        @Test
        @DisplayName("a plain name is found in the entry")
        void plainNameIsFound(@TempDir final Path directory) throws Exception {
            final Path entry = Files.createDirectories(directory.resolve("entry").resolve("x"));
            final byte[] bytes = emptyClass("x.Found");
            Files.write(entry.resolve("Found.class"), bytes);
            final Receivers receivers = new Receivers(List.of(directory.resolve("entry")));

            assertThat(receivers.find("x/Found")).hasValue(bytes);
        }
    }

    // --- the harness ---------------------------------------------------------------------------

    private static int weave(@NotNull final Path output, @NotNull final Path jar) {
        final List<Diagnostic> reported = new ArrayList<>();
        final Weaver weaver = Weaver.builder()
                .extensions(ExtensionIndex.of(List.of(extensionOn(RECEIVER.getName()))))
                .diagnostics(reported::add)
                .build();
        return new DependencyWeaver(weaver, output, false, reported::add,
                OutputContainmentTest.class.getClassLoader()).weave(List.of(jar));
    }

    private static void weaveGoal(@NotNull final Path directory, @NotNull final Path classes,
                                  @NotNull final Path output, @NotNull final Path jar) throws Exception {
        final Path dependency = directory.resolve("dependency");
        final Path manifest = dependency.resolve(WeaveManifest.RESOURCE);
        Files.createDirectories(manifest.getParent());
        Files.writeString(manifest, ManifestWriter.write(
                WeaveManifest.of("test", List.of(), List.of(extensionOn(RECEIVER.getName())))));

        final List<String> classpath = new ArrayList<>();
        classpath.add(dependency.toString());
        classpath.addAll(List.of(System.getProperty("java.class.path").split(File.pathSeparator)));

        final DefaultArtifact artefact = new DefaultArtifact("com.acme", "library", "1.0", "runtime",
                "jar", null, new DefaultArtifactHandler("jar"));
        artefact.setFile(jar.toFile());
        final MavenProject project = new MavenProject() {
            @Override
            public List<String> getCompileClasspathElements() {
                return classpath;
            }
        };
        project.setArtifacts(Set.of(artefact));

        final WeaveMojo mojo = new WeaveMojo();
        mojo.setLog(new SystemStreamLog());
        set(mojo, "classesDirectory", classes.toFile());
        set(mojo, "project", project);
        set(mojo, "weaveDependencies", true);
        set(mojo, "dependencyOutputDirectory", output.toFile());
        mojo.execute();
    }

    @NotNull
    private static Path jar(@NotNull final Path directory, @NotNull final String entry)
            throws Exception {
        final Path jar = directory.resolve("library.jar");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new ZipEntry(entry));
            out.write(caller());
            out.closeEntry();
        }
        return jar;
    }

    @NotNull
    private static Path stubs(@NotNull final Path directory,
                              @NotNull final WeaveManifest.Extension extension) throws Exception {
        final Path dependency = directory.resolve("dependency");
        final Path manifest = dependency.resolve(WeaveManifest.RESOURCE);
        Files.createDirectories(manifest.getParent());
        Files.writeString(manifest, ManifestWriter.write(
                WeaveManifest.of("test", List.of(), List.of(extension))));

        final List<String> classpath = new ArrayList<>();
        classpath.add(dependency.toString());
        classpath.addAll(List.of(System.getProperty("java.class.path").split(File.pathSeparator)));

        final Path stubs = directory.resolve("stubs");
        final StubsMojo mojo = new StubsMojo();
        mojo.setLog(new SystemStreamLog());
        set(mojo, "outputDirectory", stubs.toFile());
        set(mojo, "project", new MavenProject() {
            @Override
            public List<String> getCompileClasspathElements() {
                return classpath;
            }
        });
        mojo.execute();
        return stubs;
    }

    @NotNull
    private static WeaveManifest.Extension extensionOn(@NotNull final String receiver) {
        return new WeaveManifest.Extension("com.acme.Helpers", receiver, "describe",
                "()Ljava/lang/String;");
    }

    private static byte @NotNull [] caller() {
        final ClassDesc receiver = ClassDesc.of(RECEIVER.getName());
        return ClassFile.of().build(ClassDesc.of("probe.Caller"), builder -> builder
                .withMethodBody("call", MethodTypeDesc.of(ConstantDescs.CD_String, receiver),
                        ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC,
                        code -> code
                                .aload(0)
                                .invokevirtual(receiver, "describe",
                                        MethodTypeDesc.of(ConstantDescs.CD_String))
                                .areturn()));
    }

    private static byte @NotNull [] emptyClass(@NotNull final String name) {
        return ClassFile.of().build(ClassDesc.of(name), builder -> {
        });
    }

    @NotNull
    private static List<Path> classFilesBelow(@NotNull final Path directory) throws Exception {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(file -> file.toString().endsWith(".class")).toList();
        }
    }

    private static void set(@NotNull final Object mojo, @NotNull final String name,
                            @NotNull final Object value) throws Exception {
        Class<?> type = mojo.getClass();
        while (type != null) {
            try {
                final Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(mojo, value);
                return;
            } catch (final NoSuchFieldException notHere) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
