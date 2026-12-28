package com.example.extend;

import de.splatgames.aether.weaver.api.model.Origin;
import de.splatgames.aether.weaver.api.spi.ClassSource;
import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.engine.model.WeaveClass;
import de.splatgames.aether.weaver.engine.parse.WeaveClassParser;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ShopWeaving {

    private ShopWeaving() {
    }

    // @start region="extend-load-weaver"
    public static Weaver weaver(Class<?> weave) throws IOException {
        byte[] bytes = classFile(weave);
        return Weaver.builder()
                .weaves(List.of(parse(weave, bytes)))
                .classSource(ClassSource.ofMap(
                        Map.of(internalName(weave), bytes)))
                .plugin(new ShopPlugin())
                .diagnostics(d -> System.out.println(d.format()))
                .build();
    }
    // @end

    // @start region="extend-load-discover"
    public static Weaver discoveringWeaver(Class<?> weave, ClassLoader plugins)
            throws IOException {
        byte[] bytes = classFile(weave);
        return Weaver.builder()
                .weaves(List.of(parse(weave, bytes)))
                .classSource(ClassSource.ofMap(
                        Map.of(internalName(weave), bytes)))
                .discoverPlugins(plugins)
                .diagnostics(d -> System.out.println(d.format()))
                .build();
    }
    // @end

    // @start region="extend-load-permit"
    public static Weaver reviewedPluginsOnly(Class<?> weave, ClassLoader plugins)
            throws IOException {
        Set<String> reviewed = Set.of("shop");
        byte[] bytes = classFile(weave);
        return Weaver.builder()
                .weaves(List.of(parse(weave, bytes)))
                .classSource(ClassSource.ofMap(
                        Map.of(internalName(weave), bytes)))
                .discoverPlugins(plugins)
                .permitPlugins(id -> reviewed.contains(id.namespace()))
                .diagnostics(d -> System.out.println(d.format()))
                .build();
    }
    // @end

    // @start region="extend-injector-weaver"
    public static Weaver traceWeaver() throws IOException {
        WeaveClass parsed =
                parse(CheckoutTrace.class, classFile(CheckoutTrace.class));
        WeaveClass traced =
                TraceDeclarations.withKind(parsed, TraceInjector.TRACE);
        return Weaver.builder()
                .weaves(List.of(traced))
                .plugin(new ShopPlugin())
                .diagnostics(d -> System.out.println(d.format()))
                .build();
    }
    // @end

    // @start region="extend-load-parse"
    public static WeaveClass parse(Class<?> weave, byte[] bytes) {
        WeaveClassParser parser =
                new WeaveClassParser(d -> System.out.println(d.format()));
        Origin origin = Origin.of("shop", weave.getName());
        return parser.parse(ClassFile.of().parse(bytes), origin)
                .orElseThrow();
    }
    // @end

    public static byte[] classFile(Class<?> type) throws IOException {
        String resource = internalName(type) + ".class";
        ClassLoader loader = type.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(resource)) {
            return in.readAllBytes();
        }
    }

    public static String internalName(Class<?> type) {
        return type.getName().replace('.', '/');
    }
}
