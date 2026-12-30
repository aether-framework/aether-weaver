package de.splatgames.aether.weaver.maven;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Turns a class name that came from a jar or a manifest into a class file below an output
 * directory, and refuses a name that would put it anywhere else.
 *
 * <p>The goals write class files under names they did not choose: a jar entry's name under
 * {@code weaveDependencies}, an extension's receiver under {@code stubs}. Such a name is data, and
 * nothing in a jar or a manifest guarantees that it is a class name at all. So a name is accepted
 * only when it is a plain internal name — segments separated by {@code /}, none of them empty,
 * {@code .} or {@code ..}, and no {@code \}, {@code :} or NUL anywhere — and the resolved file must
 * still lie below the output directory after normalisation. No directory between the output
 * directory and the file may be a symbolic link, and the file itself is opened without following
 * one, so an existing link cannot carry the write somewhere else. The output directory itself is
 * the user's configuration and may be a link.
 *
 * <p>The engine's class dump guards its own directory with a normalise-and-compare check; this
 * class uses that approach and adds the name, link and file checks above, so it refuses more than
 * the dump does.
 *
 * @author Erik Pförtner
 * @since 0.1.4
 */
final class OutputPaths {

    /**
     * Refuses instantiation.
     *
     * @throws AssertionError always
     */
    private OutputPaths() {
        throw new AssertionError("no instances");
    }

    /**
     * Reports whether a name is a plain internal class name that can only name a file below the
     * directory it is resolved against.
     *
     * @param internalName the name to check; must not be {@code null}
     * @return {@code true} for a name such as {@code com/acme/Ledger}
     */
    @Contract(pure = true)
    static boolean isPlain(@NotNull final String internalName) {
        if (internalName.isEmpty()
                || internalName.indexOf('\\') >= 0
                || internalName.indexOf(':') >= 0
                || internalName.indexOf('\0') >= 0) {
            return false;
        }
        for (final String segment : internalName.split("/", -1)) {
            if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Writes one class file below an output directory.
     *
     * @param root         the output directory; must not be {@code null}
     * @param internalName the class's internal name, which decides the path below {@code root};
     *                     must not be {@code null}
     * @param source       where the name came from, for the message of a refusal; must not be
     *                     {@code null}
     * @param bytes        the class file; must not be {@code null}
     * @throws OutsideOutputException if the name is not a plain internal name, or if the file would
     *                                not lie below {@code root}
     * @throws IOException            if the directories or the file cannot be created
     */
    static void write(@NotNull final Path root,
                      @NotNull final String internalName,
                      @NotNull final String source,
                      final byte[] bytes) throws IOException {
        final Path file = classFile(root, internalName, source);
        Files.createDirectories(file.getParent());
        Files.write(file, bytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
    }

    /**
     * Resolves the class file a name stands for below an output directory.
     *
     * @param root         the output directory; must not be {@code null}
     * @param internalName the class's internal name; must not be {@code null}
     * @param source       where the name came from, for the message of a refusal; must not be
     *                     {@code null}
     * @return the class file, which need not exist yet
     * @throws OutsideOutputException if the name is not a plain internal name, or if the file would
     *                                not lie below {@code root}
     */
    @NotNull
    static Path classFile(@NotNull final Path root,
                          @NotNull final String internalName,
                          @NotNull final String source) {
        if (!isPlain(internalName)) {
            throw new OutsideOutputException(root, internalName, source);
        }
        final Path base = root.toAbsolutePath().normalize();
        final Path file;
        try {
            file = base.resolve(internalName + ".class").normalize();
        } catch (final InvalidPathException unusable) {
            throw new OutsideOutputException(root, internalName, source);
        }
        if (!file.startsWith(base) || file.equals(base)) {
            throw new OutsideOutputException(root, internalName, source);
        }
        Path step = base;
        for (final Path segment : base.relativize(file)) {
            step = step.resolve(segment);
            if (Files.isSymbolicLink(step)) {
                throw new OutsideOutputException(root, internalName, source);
            }
        }
        return file;
    }

    /**
     * A class name that would put a class file outside the output directory it is meant for.
     *
     * <p>Unchecked, so that it passes through the callbacks it is thrown from; each goal turns it
     * into a {@code MojoExecutionException}, and the build fails with its message.
     *
     * @author Erik Pförtner
     * @since 0.1.4
     */
    static final class OutsideOutputException extends IllegalStateException {

        /** Serialisable, as every throwable is. */
        private static final long serialVersionUID = 1L;

        /**
         * Builds the refusal, naming the name, where it came from and the directory.
         *
         * @param root         the output directory; must not be {@code null}
         * @param internalName the refused name; must not be {@code null}
         * @param source       where the name came from; must not be {@code null}
         */
        OutsideOutputException(@NotNull final Path root,
                               @NotNull final String internalName,
                               @NotNull final String source) {
            super("Aether Weaver writes only below its output directories: the class name '"
                    + printable(internalName) + "' from " + printable(source)
                    + " does not name a class file below " + root);
        }

        /**
         * Writes control characters as escapes: a backslash, {@code u} and four hexadecimal digits.
         *
         * <p>The name and its source come from a jar or a manifest and end up in the build log, so a
         * C0 or C1 control character, DEL or a bidirectional control is escaped rather than written:
         * the message stays one line and reads as what it is.
         *
         * @param text the text to make printable; must not be {@code null}
         * @return the text, with every such character escaped
         */
        @Contract(pure = true)
        @NotNull
        private static String printable(@NotNull final String text) {
            final StringBuilder out = new StringBuilder(text.length());
            for (int i = 0; i < text.length(); i++) {
                final char c = text.charAt(i);
                if (isControl(c)) {
                    out.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int) c));
                } else {
                    out.append(c);
                }
            }
            return out.toString();
        }

        /**
         * Reports whether a character is a C0 or C1 control, DEL, or a bidirectional control.
         *
         * @param c the character
         * @return {@code true} when it must not reach the log as it is
         */
        @Contract(pure = true)
        private static boolean isControl(final char c) {
            return c < 0x20
                    || (c >= 0x7f && c <= 0x9f)
                    || c == 0x061c
                    || c == 0x200e || c == 0x200f
                    || (c >= 0x202a && c <= 0x202e)
                    || (c >= 0x2066 && c <= 0x2069);
        }
    }
}
