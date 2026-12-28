package com.example.api;

import de.splatgames.aether.weaver.api.diagnostic.Diagnostic;
import de.splatgames.aether.weaver.api.model.Origin;
import de.splatgames.aether.weaver.api.spi.ClassSource;
import de.splatgames.aether.weaver.engine.Weaver;
import de.splatgames.aether.weaver.engine.model.WeaveClass;
import de.splatgames.aether.weaver.engine.parse.WeaveClassParser;

import java.lang.classfile.ClassFile;
import java.util.List;
import java.util.Map;

public final class CheckoutPatcher {

    // @start region="weave-bytes-from-your-own-code-weaver"
    public static Weaver weaverFor(byte[] weaveClass, List<Diagnostic> diagnostics) {
        WeaveClass weave = new WeaveClassParser(diagnostics::add)
                .parse(ClassFile.of().parse(weaveClass), Origin.of("checkout patcher", null))
                .orElseThrow(() -> new IllegalArgumentException("not a weave: " + diagnostics));

        return Weaver.builder()
                .weaves(List.of(weave))
                .classSource(ClassSource.ofMap(Map.of("com/example/api/CheckoutLog", weaveClass)))
                .diagnostics(diagnostics::add)
                .build();
    }
    // @end

    // @start region="weave-bytes-from-your-own-code-weave"
    public static byte[] patch(Weaver weaver, String internalName, byte[] original) {
        byte[] woven = weaver.weave(internalName, original);
        return woven == null ? original : woven;
    }
    // @end
}
