package de.splatgames.aether.weaver.examples.support;

import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the JUnit test classes that samples show to readers, the way a build runs them.
 *
 * <p>A sample of the test section is itself a JUnit test class below {@code com.example}. The helpers here hand such a
 * class to the JUnit Platform, in this JVM or in a child JVM with a working directory of its own, and return one line
 * per test: {@code PASSED name} or {@code FAILED name}, followed by the failure message as JUnit received it.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
public final class JUnitRuns {

    /** How long a child JVM may run before the sample counts as hanging. */
    private static final int TIMEOUT_SECONDS = 120;

    private JUnitRuns() {
        throw new AssertionError("no instances");
    }

    /**
     * Runs every test of one class in a child JVM whose working directory is {@code directory}.
     *
     * <p>A test that resolves a relative path, such as a golden-file directory, resolves it against that directory.
     * Where the printed text names a path below that directory, the directory is removed, so that the path reads as a
     * path relative to the project.
     *
     * @param directory  the working directory of the child
     * @param jvmOptions options before the main class, such as {@code -Dgolden.update=true}
     * @param testClass  the binary name of the test class
     * @return what {@link #run(String)} returned in the child
     */
    public static String runIn(final Path directory, final List<String> jvmOptions, final String testClass) {
        final List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        command.addAll(jvmOptions);
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));
        command.add(JUnitRuns.class.getName());
        command.add(testClass);
        try {
            final Process process = new ProcessBuilder(command).directory(directory.toFile())
                    .redirectErrorStream(true).start();
            final String printed = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)).as("the run did not finish").isTrue();
            assertThat(process.exitValue()).as("the runner failed:%n%s", printed).isZero();
            // The child prints paths below its working directory as the system resolved it. On macOS the temporary
            // directory lies behind a link, /var to /private/var, so the real path is removed as well as the given one.
            return printed.replace("\r\n", "\n")
                    .replace(directory.toRealPath() + File.separator, "")
                    .replace(directory.toAbsolutePath() + File.separator, "");
        } catch (final IOException failed) {
            throw new UncheckedIOException(failed);
        } catch (final InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted", interrupted);
        }
    }

    /**
     * Runs the test class named by the first argument and prints what {@link #run(String)} returns.
     *
     * @param arguments the binary name of the test class
     */
    public static void main(final String[] arguments) {
        System.out.print(run(arguments[0]));
    }

    /**
     * Runs every test of one class in this JVM.
     *
     * <p>Takes the name rather than the class, because a reader's test class is package-private.
     *
     * @param testClass the binary name of the test class
     * @return one line per test, then the failure message of each failed test
     */
    public static String run(final String testClass) {
        final StringBuilder lines = new StringBuilder();
        final StringBuilder failures = new StringBuilder();
        final LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(DiscoverySelectors.selectClass(testClass))
                .build();
        final Launcher launcher = LauncherFactory.create();
        launcher.execute(request, new TestExecutionListener() {
            @Override
            public void executionFinished(final TestIdentifier test, final TestExecutionResult result) {
                if (!test.isTest()) {
                    return;
                }
                final boolean passed = result.getStatus() == TestExecutionResult.Status.SUCCESSFUL;
                lines.append(passed ? "PASSED " : "FAILED ").append(test.getDisplayName()).append('\n');
                result.getThrowable().ifPresent(thrown -> failures.append('\n').append(test.getDisplayName())
                        .append(":\n").append(thrown.getMessage()).append('\n'));
            }
        });
        return (lines.toString() + failures).replace("\r\n", "\n");
    }
}
