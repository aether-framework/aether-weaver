package com.example.extend;

import de.splatgames.aether.weaver.api.model.InjectorKind;
import de.splatgames.aether.weaver.api.spi.InjectionContext;
import de.splatgames.aether.weaver.api.spi.Injector;

import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;

// @start region="extend-injector"
public final class TraceInjector implements Injector {

    public static final InjectorKind TRACE = InjectorKind.of("shop:trace");

    private static final ClassDesc SYSTEM = ClassDesc.of("java.lang.System");
    private static final ClassDesc PRINT_STREAM =
            ClassDesc.of("java.io.PrintStream");
    private static final MethodTypeDesc PRINTLN =
            MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_String);

    @Override
    public InjectorKind kind() {
        return TRACE;
    }

    @Override
    public Emitter emitter(InjectionContext context) {
        Set<Integer> sites = Set.copyOf(context.sites());
        String line = "entering " + context.method().name();
        return (builder, element, index) -> {
            if (sites.contains(index)) {
                builder.getstatic(SYSTEM, "out", PRINT_STREAM)
                        .ldc(line)
                        .invokevirtual(PRINT_STREAM, "println", PRINTLN);
            }
            return Disposition.KEEP;
        };
    }
}
// @end
