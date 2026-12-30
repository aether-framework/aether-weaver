package de.splatgames.aether.weaver.engine;

import de.splatgames.aether.weaver.api.Woven;
import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.api.model.Origin;
import de.splatgames.aether.weaver.api.spi.ClassSource;
import de.splatgames.aether.weaver.engine.model.WeaveClass;
import de.splatgames.aether.weaver.engine.parse.WeaveClassParser;
import de.splatgames.aether.weaver.engine.verify.VerificationPolicy;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.classfile.ClassFile;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Weaves a compiled fixture class with real weave classes, the way every driver does, and defines the
 * result in a throwaway loader so that the JVM's own verifier and the woven code both run.
 *
 * <p>Weave classes and targets are ordinary test sources, so they are compiled by the build with its
 * debug information, and the weave is parsed from its class file exactly as a driver parses it.
 *
 * @author Erik Pförtner
 * @since 0.1.4
 */
public final class WovenFixture {

    /** Everything the parser and the weaver reported. */
    private final List<Diagnostic> reported = new ArrayList<>();

    /** The woven target, or {@code null} when the weaver left it unchanged. */
    private final byte @Nullable [] woven;

    /** The target's binary name. */
    private final String targetName;

    private WovenFixture(@NotNull final Class<?> target, final byte @NotNull [] targetBytes,
                         @NotNull final Class<?> weave, @NotNull final Woven.Detail detail) {
        this.targetName = target.getName();
        final byte[] weaveBytes = bytesOf(weave);
        final WeaveClass parsed = new WeaveClassParser(this.reported::add)
                .parse(ClassFile.of().parse(weaveBytes), Origin.of("test", weave.getName()))
                .orElseThrow(() -> new AssertionError(weave.getName() + " must parse: " + this.reported));
        final Weaver weaver = Weaver.builder()
                .weaves(List.of(parsed))
                .classSource(ClassSource.ofMap(Map.of(internalName(weave), weaveBytes)))
                .verification(VerificationPolicy.STRICT)
                .diagnostics(this.reported::add)
                .wovenDetail(detail)
                .build();
        this.woven = weaver.weave(internalName(target), targetBytes);
    }

    /**
     * Weaves one target with one weave class.
     *
     * @param target the class to weave
     * @param weave  the weave class
     * @return the outcome
     */
    @NotNull
    public static WovenFixture weave(@NotNull final Class<?> target, @NotNull final Class<?> weave) {
        return new WovenFixture(target, bytesOf(target), weave, Woven.Detail.SUMMARY);
    }

    /**
     * Weaves given bytes of a target with one weave class, writing the {@code @Woven} annotation at
     * the given detail level.
     *
     * @param target      the class the bytes describe
     * @param targetBytes the class file to weave, which may already be woven
     * @param weave       the weave class
     * @param detail      how much the {@code @Woven} annotation carries
     * @return the outcome
     */
    @NotNull
    public static WovenFixture weave(@NotNull final Class<?> target, final byte @NotNull [] targetBytes,
                                     @NotNull final Class<?> weave, @NotNull final Woven.Detail detail) {
        return new WovenFixture(target, targetBytes, weave, detail);
    }

    /**
     * Returns what the parser and the weaver reported, rendered one diagnostic per entry.
     *
     * @return the diagnostics
     */
    @NotNull
    public List<String> reported() {
        return this.reported.stream().map(Diagnostic::toString).toList();
    }

    /**
     * Returns the woven bytes.
     *
     * @return the woven class file
     * @throws AssertionError when the weaver left the class unchanged
     */
    public byte @NotNull [] bytes() {
        if (this.woven == null) {
            throw new AssertionError(this.targetName + " was not woven: " + reported());
        }
        return this.woven;
    }

    /**
     * Defines the woven class in a fresh loader that delegates every other class to the test's own.
     *
     * @return the woven class, linked by the JVM
     * @throws AssertionError when the weaver left the class unchanged
     */
    @NotNull
    public Class<?> define() {
        final byte[] bytes = bytes();
        final String name = this.targetName;
        final ClassLoader loader = new ClassLoader(WovenFixture.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(final String requested, final boolean resolve)
                    throws ClassNotFoundException {
                if (!name.equals(requested)) {
                    return super.loadClass(requested, resolve);
                }
                synchronized (getClassLoadingLock(requested)) {
                    final Class<?> loaded = findLoadedClass(requested);
                    return loaded != null ? loaded : defineClass(requested, bytes, 0, bytes.length);
                }
            }
        };
        try {
            return Class.forName(name, true, loader);
        } catch (final ClassNotFoundException impossible) {
            throw new AssertionError(impossible);
        }
    }

    /**
     * Reads a class's own class file from its loader.
     *
     * @param type the class
     * @return its bytes
     */
    public static byte @NotNull [] bytesOf(@NotNull final Class<?> type) {
        final String resource = internalName(type) + ".class";
        try (InputStream in = type.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new AssertionError("no class file for " + type.getName());
            }
            return in.readAllBytes();
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    @NotNull
    private static String internalName(@NotNull final Class<?> type) {
        return type.getName().replace('.', '/');
    }
}
