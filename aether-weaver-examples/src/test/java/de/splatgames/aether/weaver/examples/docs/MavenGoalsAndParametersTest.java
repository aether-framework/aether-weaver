package de.splatgames.aether.weaver.examples.docs;

import de.splatgames.aether.weaver.examples.support.SecuritySamples;
import de.splatgames.aether.weaver.maven.WeaveMojo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The page "Maven goals and parameters": its tables say what the descriptor of the Maven plugin says.
 *
 * <p>The descriptor {@code META-INF/maven/plugin.xml} is what Maven reads to run a goal. The test renders every goal
 * and parameter of it as text and compares that with a data file, so a goal, phase, property, or default that
 * changes fails here before the page goes wrong.
 *
 * @author Erik Pförtner
 * @since 0.1.0
 */
class MavenGoalsAndParametersTest {

    @Test
    @DisplayName("the goals, their phases, and every parameter with property and default")
    void theDescriptor() throws Exception {
        final URL descriptor = WeaveMojo.class.getClassLoader().getResource("META-INF/maven/plugin.xml");
        assertThat(descriptor).isNotNull();
        final Document document;
        try (InputStream in = descriptor.openStream()) {
            document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in);
        }
        final Element plugin = document.getDocumentElement();
        final StringBuilder text = new StringBuilder();
        text.append("prefix ").append(child(plugin, "goalPrefix")).append('\n');
        text.append("java ").append(child(plugin, "requiredJavaVersion")).append('\n');
        text.append("maven ").append(child(plugin, "requiredMavenVersion")).append('\n');
        final List<Element> mojos = elements(plugin, "mojo");
        mojos.sort((a, b) -> child(a, "goal").compareTo(child(b, "goal")));
        for (final Element mojo : mojos) {
            text.append('\n').append("goal ").append(child(mojo, "goal")).append('\n');
            text.append("  phase ").append(child(mojo, "phase")).append('\n');
            text.append("  threadSafe ").append(child(mojo, "threadSafe")).append('\n');
            text.append("  requiresProject ").append(child(mojo, "requiresProject")).append('\n');
            text.append("  dependencies ").append(child(mojo, "requiresDependencyResolution")).append('\n');
            final Element configuration = first(mojo, "configuration");
            final List<String> parameters = new ArrayList<>();
            for (final Element parameter : elements(first(mojo, "parameters"), "parameter")) {
                final String name = child(parameter, "name");
                final Element value = first(configuration, name);
                parameters.add("  " + name + " editable=" + child(parameter, "editable")
                        + " property=" + (value == null ? "-" : orDash(value.getTextContent()))
                        + " default=" + (value == null ? "-" : orDash(value.getAttribute("default-value"))));
            }
            Collections.sort(parameters);
            parameters.forEach(line -> text.append(line).append('\n'));
        }
        SecuritySamples.assertPrints(text.toString(), "maven/plugin-descriptor.txt");
    }

    private static String orDash(final String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
    }

    private static String child(final Element parent, final String name) {
        final Element found = first(parent, name);
        return found == null ? "-" : orDash(found.getTextContent());
    }

    private static Element first(final Element parent, final String name) {
        if (parent == null) {
            return null;
        }
        final List<Element> found = elements(parent, name);
        return found.isEmpty() ? null : found.getFirst();
    }

    private static List<Element> elements(final Element parent, final String name) {
        final List<Element> found = new ArrayList<>();
        if (parent == null) {
            return found;
        }
        final NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            final Node node = children.item(i);
            if (node instanceof Element element && element.getTagName().equals(name)) {
                found.add(element);
            }
        }
        if (found.isEmpty() && "mojo".equals(name)) {
            final Element mojos = first(parent, "mojos");
            return mojos == null ? found : elements(mojos, name);
        }
        return found;
    }
}
