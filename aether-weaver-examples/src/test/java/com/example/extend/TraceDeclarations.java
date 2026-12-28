package com.example.extend;

import de.splatgames.aether.weaver.api.model.InjectorKind;
import de.splatgames.aether.weaver.api.model.InjectorSpec;
import de.splatgames.aether.weaver.engine.model.WeaveClass;

import java.util.List;

// @start region="extend-injector-select"
public final class TraceDeclarations {

    private TraceDeclarations() {
    }

    public static WeaveClass withKind(WeaveClass weave, InjectorKind kind) {
        List<InjectorSpec> injectors = weave.injectors().stream()
                .map(spec -> new InjectorSpec(kind, spec.handler(),
                        spec.rawMethod(), spec.method(), spec.points(),
                        spec.slices(), spec.id(), spec.require(),
                        spec.allow(), spec.group(), spec.locals()))
                .toList();
        return new WeaveClass(weave.weaveType(), weave.targets(), weave.kind(),
                weave.priority(), weave.require(), weave.phase(), weave.tags(),
                weave.groups(), weave.members(), injectors, weave.origin());
    }
}
// @end
