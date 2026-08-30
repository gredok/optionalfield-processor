package com.gredok.optionalfield.processor.codegen;

import javax.lang.model.element.AnnotationMirror;

/** Handles nullability annotations emitted by Kotlin KAPT stubs. */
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
    static String generatedImport(AnnotationMirror annotation) {
        String qualifiedName = annotation.getAnnotationType().toString();
        return switch (qualifiedName) {
            case JETBRAINS_NOT_NULL -> JAKARTA_NOT_NULL;
            case JETBRAINS_NULLABLE -> null;
            default -> qualifiedName;
        };
    }

    /**
     * Returns the annotation text to place on the wrapped value type, or {@code null} when no
     * annotation is required. Kotlin nullable types need no annotation because an
     * {@code OptionalField} value may already be {@code null}.
     */
    static String generatedTypeAnnotationText(AnnotationMirror annotation) {
        String qualifiedName = annotation.getAnnotationType().toString();
        return switch (qualifiedName) {
            case JETBRAINS_NOT_NULL -> "NotNull";
            case JETBRAINS_NULLABLE -> null;
            default -> AnnotationTextRenderer.getSimpleAnnotationName(annotation);
        };
    }
}
