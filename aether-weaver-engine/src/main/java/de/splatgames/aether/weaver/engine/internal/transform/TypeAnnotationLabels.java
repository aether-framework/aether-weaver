package de.splatgames.aether.weaver.engine.internal.transform;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.Label;
import java.lang.classfile.TypeAnnotation;
import java.lang.classfile.attribute.RuntimeInvisibleTypeAnnotationsAttribute;
import java.lang.classfile.attribute.RuntimeVisibleTypeAnnotationsAttribute;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntUnaryOperator;
import java.util.function.UnaryOperator;

/**
 * Rewrites the type annotations of a method body so that they follow the code they describe.
 *
 * <p>A type annotation inside a {@code Code} attribute — on a local variable, a cast, an
 * {@code instanceof}, a {@code new}, a method reference — locates its target by bytecode offset,
 * and a {@code catch} parameter's by exception-table index. The Class-File API classes both
 * attributes as {@link java.lang.classfile.AttributeMapper.AttributeStability#UNSTABLE}, and under
 * the default {@link java.lang.classfile.ClassFile.AttributesProcessingOption#PASS_ALL_ATTRIBUTES}
 * a transformed body receives them as the original bytes. Once code is inserted, replaced or
 * resized, those offsets point at other instructions, and an offset that lands inside an
 * instruction makes the class file unreadable to the Class-File API itself: reading the attribute
 * back fails with {@code Bytecode offset out of range}.
 *
 * <p>Read through the API, the same annotations carry {@link Label}s instead of offsets. Writing
 * them back as a new attribute built from those labels lets the builder resolve each label to
 * wherever its instruction ended up, exactly as it does for the local variable table.
 *
 * <h2>Thread safety</h2>
 *
 * <p>Stateless. The methods may be called from any thread; the builder each one writes to is not
 * thread-safe and belongs to the caller.
 *
 * @author Erik Pförtner
 * @since 0.1.3
 */
public final class TypeAnnotationLabels {

    /** Prevents instantiation. */
    private TypeAnnotationLabels() {
    }

    /**
     * Reports whether an element of a body is one of the two type-annotation attributes.
     *
     * @param element the element; must not be {@code null}
     * @return {@code true} for a {@link RuntimeVisibleTypeAnnotationsAttribute} or a
     *         {@link RuntimeInvisibleTypeAnnotationsAttribute}
     * @throws NullPointerException if {@code element} is {@code null}
     */
    public static boolean isTypeAnnotations(@NotNull final CodeElement element) {
        Objects.requireNonNull(element, "element");
        return element instanceof RuntimeVisibleTypeAnnotationsAttribute
                || element instanceof RuntimeInvisibleTypeAnnotationsAttribute;
    }

    /**
     * Writes a type-annotation attribute rebuilt from its labels, keeping exception-table indices.
     *
     * <p>For a body whose exception table is written back in the order it was read.
     *
     * @param builder   the body being built; must not be {@code null}
     * @param attribute the attribute as the original body holds it; must satisfy
     *                  {@link #isTypeAnnotations(CodeElement)}
     * @param labels    maps a label of the original body to the one in {@code builder}; the
     *                  identity for a transform that keeps the original labels
     * @throws NullPointerException     if an argument is {@code null}
     * @throws IllegalArgumentException if {@code attribute} is not a type-annotation attribute
     */
    public static void write(@NotNull final CodeBuilder builder,
                             @NotNull final CodeElement attribute,
                             @NotNull final UnaryOperator<Label> labels) {
        write(builder, attribute, labels, IntUnaryOperator.identity());
    }

    /**
     * Writes a type-annotation attribute rebuilt from its labels and remapped exception-table
     * indices.
     *
     * <p>An annotation whose {@code catch} index maps to a negative value is left out: its handler
     * no longer has an entry. Nothing is written when no annotation is left.
     *
     * @param builder   the body being built; must not be {@code null}
     * @param attribute the attribute as the original body holds it; must satisfy
     *                  {@link #isTypeAnnotations(CodeElement)}
     * @param labels    maps a label of the original body to the one in {@code builder}
     * @param handlers  maps an exception-table index of the original body to the index of the same
     *                  handler in {@code builder}, or to a negative value when it has none
     * @throws NullPointerException     if an argument is {@code null}
     * @throws IllegalArgumentException if {@code attribute} is not a type-annotation attribute
     */
    public static void write(@NotNull final CodeBuilder builder,
                             @NotNull final CodeElement attribute,
                             @NotNull final UnaryOperator<Label> labels,
                             @NotNull final IntUnaryOperator handlers) {
        Objects.requireNonNull(builder, "builder");
        Objects.requireNonNull(attribute, "attribute");
        Objects.requireNonNull(labels, "labels");
        Objects.requireNonNull(handlers, "handlers");

        final List<TypeAnnotation> source = switch (attribute) {
            case RuntimeVisibleTypeAnnotationsAttribute visible -> visible.annotations();
            case RuntimeInvisibleTypeAnnotationsAttribute invisible -> invisible.annotations();
            default -> throw new IllegalArgumentException("not a type-annotation attribute: "
                    + attribute);
        };
        final List<TypeAnnotation> rebuilt = new ArrayList<>(source.size());
        for (final TypeAnnotation annotation : source) {
            final TypeAnnotation.TargetInfo target =
                    retarget(annotation.targetInfo(), labels, handlers);
            if (target != null) {
                rebuilt.add(TypeAnnotation.of(target, annotation.targetPath(),
                        annotation.annotation()));
            }
        }
        if (rebuilt.isEmpty()) {
            return;
        }
        if (attribute instanceof RuntimeVisibleTypeAnnotationsAttribute) {
            builder.with(RuntimeVisibleTypeAnnotationsAttribute.of(rebuilt));
        } else {
            builder.with(RuntimeInvisibleTypeAnnotationsAttribute.of(rebuilt));
        }
    }

    /**
     * Returns a target with its labels and its exception-table index mapped.
     *
     * <p>A target kind that names neither — a type parameter, a supertype, a throws clause, none of
     * which can occur inside a body — is returned as it is.
     *
     * @param target   the target as read
     * @param labels   the label mapping
     * @param handlers the exception-table index mapping
     * @return the mapped target, or {@code null} when its handler has no entry any more
     */
    @Nullable
    private static TypeAnnotation.TargetInfo retarget(
            @NotNull final TypeAnnotation.TargetInfo target,
            @NotNull final UnaryOperator<Label> labels,
            @NotNull final IntUnaryOperator handlers) {
        return switch (target) {
            case TypeAnnotation.LocalVarTarget variable -> TypeAnnotation.TargetInfo.ofVariable(
                    variable.targetType(),
                    variable.table().stream()
                            .map(entry -> TypeAnnotation.LocalVarTargetInfo.of(
                                    labels.apply(entry.startLabel()),
                                    labels.apply(entry.endLabel()),
                                    entry.index()))
                            .toList());
            case TypeAnnotation.OffsetTarget offset -> TypeAnnotation.TargetInfo.ofOffset(
                    offset.targetType(), labels.apply(offset.target()));
            case TypeAnnotation.TypeArgumentTarget argument ->
                    TypeAnnotation.TargetInfo.ofTypeArgument(argument.targetType(),
                            labels.apply(argument.target()), argument.typeArgumentIndex());
            case TypeAnnotation.CatchTarget handler -> {
                final int index = handlers.applyAsInt(handler.exceptionTableIndex());
                yield index < 0 ? null : TypeAnnotation.TargetInfo.ofExceptionParameter(index);
            }
            default -> target;
        };
    }
}
