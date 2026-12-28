package de.splatgames.aether.weaver.examples.docs;

import com.example.selectors.Checkout;
import com.example.selectors.LogCalls;
import de.splatgames.aether.weaver.examples.support.Samples;
import de.splatgames.aether.weaver.examples.support.WeaveSamples;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * The page "Select the method to change": which selectors the processor accepts against a class with two
 * overloads, and what it reports for the selectors that name none, several, or cannot be read.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class SelectTheMethodToChangeTest {

    @Test
    @DisplayName("the method is named with its parameter types, and the call with its owner")
    void woven() {
        WeaveSamples.assertData("selectors/woven.txt", WeaveSamples.runWoven(List.of(LogCalls.class),
                List.of(Checkout.class), "com.example.selectors.Main").printed());
    }

    @Test
    @DisplayName("javac accepts each selector of the list, or reports the code that the data file records")
    void outcomes(@TempDir final Path work) throws IOException {
        final String template = Samples.data("selectors/Selector.java.template");
        final StringBuilder text = new StringBuilder();
        int number = 0;
        for (final String selector : Samples.data("selectors/selectors.txt").split("\n")) {
            number++;
            final String name = "Selector" + number;
            final Path sources = Files.createDirectories(work.resolve(name + "-src"));
            final Path file = sources.resolve(name + ".java");
            Files.writeString(file, template.replace("SELECTOR_CLASS", name).replace("SELECTOR_TEXT", selector),
                    StandardCharsets.UTF_8);
            final Path classes = work.resolve(name);
            final WeaveSamples.Compiled compiled = WeaveSamples.compile(classes, true, List.of(file));
            text.append(String.format("%-38s %s%n", selector, outcome(compiled)));
        }
        WeaveSamples.assertData("selectors/outcomes.txt", text.toString().replace("\r\n", "\n"));
    }

    private static String outcome(final WeaveSamples.Compiled compiled) {
        if (!compiled.succeeded()) {
            return firstLine(WeaveSamples.errorsOf(compiled.printed()));
        }
        return "accepted";
    }

    private static String firstLine(final String text) {
        final int end = text.indexOf('\n');
        return end < 0 ? text : text.substring(0, end);
    }

    @Test
    @DisplayName("the processor accepts the weaves of the page against the class files of their targets")
    void processorAcceptsTheWeaves(@TempDir final Path work) {
        WeaveSamples.assertCompilesAgainstClassFiles(work.resolve("again"),
                "com.example.selectors", "LogCalls");
    }
}
