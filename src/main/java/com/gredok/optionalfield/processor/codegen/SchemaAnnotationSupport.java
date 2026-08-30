package com.gredok.optionalfield.processor.codegen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;

/**
 * All OpenAPI {@code @Schema} specific knowledge lives here: detecting it, merging
 * {@code implementation}/{@code nullable} into an existing usage, and synthesizing one from
 * scratch for a field that has none — so generated {@code *Req} classes stay accurately
 * documented for OpenAPI even though every field is wrapped in {@code OptionalField<T>}.
 */
final class SchemaAnnotationSupport {

    static final String OPENAPI_SCHEMA_ANNOTATION = "io.swagger.v3.oas.annotations.media.Schema";

    private SchemaAnnotationSupport() {
    }

    /** Whether {@code io.swagger.v3.oas.annotations.media.Schema} is on the processor's classpath. */
    static boolean isOpenApiAvailable(Elements elementUtils) {
        return elementUtils.getTypeElement(OPENAPI_SCHEMA_ANNOTATION) != null;
    }

    static boolean isSchemaAnnotation(AnnotationMirror annotation) {
        return annotation.getAnnotationType().toString().equals(OPENAPI_SCHEMA_ANNOTATION);
    }

    /**
     * Renders an existing {@code @Schema} usage, merging in {@code implementation=<FieldType>.class}
     * and {@code nullable=true} whenever the source annotation doesn't already declare them.
     */
    static String renderSchemaAnnotationText(AnnotationMirror annotation, TypeMirror fieldType) {
        Map<? extends ExecutableElement, ? extends AnnotationValue> values = annotation.getElementValues();

        boolean hasImplementation = values.keySet().stream()
                .anyMatch(key -> key.getSimpleName().contentEquals("implementation"));
        boolean hasNullable = values.keySet().stream()
                .anyMatch(key -> key.getSimpleName().contentEquals("nullable"));

        List<String> entries = new ArrayList<>();
        for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry : values.entrySet()) {
            entries.add(entry.getKey().getSimpleName() + "=" + entry.getValue());
        }

        if (!hasImplementation) {
            entries.add("implementation=" + rawTypeClassLiteral(fieldType));
        }
        if (!hasNullable) {
            entries.add("nullable=true");
        }

        return "Schema(" + String.join(", ", entries) + ")";
    }

    /** Synthesizes a whole {@code @Schema(implementation=..., nullable=true)} for a field with none. */
    static String syntheticSchemaAnnotationText(TypeMirror fieldType) {
        return "@Schema(implementation=" + rawTypeClassLiteral(fieldType) + ", nullable=true) ";
    }

    /**
     * Returns a {@code .class} literal for the raw (non-generic) form of the given type, e.g.
     * {@code String.class} for {@code String}, {@code List.class} for {@code List<String>}.
     */
    static String rawTypeClassLiteral(TypeMirror type) {
        String simpleType = TypeNames.getSimpleTypeName(type);
        int idx = simpleType.indexOf('<');
        String rawType = idx >= 0 ? simpleType.substring(0, idx) : simpleType;
        return rawType + ".class";
    }
}
