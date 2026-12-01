package com.gredok.optionalfield.processor.codegen;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.util.Elements;

/**
 * Handles nullability annotations emitted by Kotlin KAPT stubs.
 *
 * <p>JetBrains {@code @NotNull} is converted to Jakarta Validation's {@code @NotNull} only when
 * that annotation is on the consumer's compile classpath. Otherwise it is dropped, so a consumer
 * without {@code jakarta.validation-api} still compiles (and has no validator to honor it anyway).
 */
final class NullabilityAnnotationSupport {

    private static final String JETBRAINS_NOT_NULL = "org.jetbrains.annotations.NotNull";
    private static final String JETBRAINS_NULLABLE = "org.jetbrains.annotations.Nullable";
    private static final String JAKARTA_NOT_NULL = "jakarta.validation.constraints.NotNull";

    private NullabilityAnnotationSupport() {
    }

    /**
     * Returns the annotation import needed by generated source, or {@code null} when the source
     * annotation should not be forwarded.
     */
    static String generatedImport(AnnotationMirror annotation, Elements elementUtils) {
        String qualifiedName = annotation.getAnnotationType().toString();
        return switch (qualifiedName) {
            case JETBRAINS_NOT_NULL -> isJakartaNotNullAvailable(elementUtils) ? JAKARTA_NOT_NULL : null;
            case JETBRAINS_NULLABLE -> null;
            default -> qualifiedName;
        };
    }

    /**
     * Returns the annotation text to place on the wrapped value type, or {@code null} when no
     * annotation is required. Kotlin nullable types need no annotation because an
     * {@code OptionalField} value may already be {@code null}.
     */
    static String generatedTypeAnnotationText(AnnotationMirror annotation, Elements elementUtils) {
        String qualifiedName = annotation.getAnnotationType().toString();
        return switch (qualifiedName) {
            case JETBRAINS_NOT_NULL -> isJakartaNotNullAvailable(elementUtils) ? "NotNull" : null;
            case JETBRAINS_NULLABLE -> null;
            default -> AnnotationTextRenderer.getSimpleAnnotationName(annotation);
        };
    }

    /** Whether {@code jakarta.validation.constraints.NotNull} is on the processor's classpath. */
    static boolean isJakartaNotNullAvailable(Elements elementUtils) {
        return elementUtils.getTypeElement(JAKARTA_NOT_NULL) != null;
    }
}
