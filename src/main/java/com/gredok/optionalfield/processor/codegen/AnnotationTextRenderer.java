package com.gredok.optionalfield.processor.codegen;

import java.util.Map;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.type.TypeMirror;

/**
 * Renders {@link AnnotationMirror}s as the source text to emit in the generated class (e.g.
 * {@code JsonProperty(value="foo")}).
 */
final class AnnotationTextRenderer {

    private AnnotationTextRenderer() {
    }

    static String getSimpleAnnotationName(AnnotationMirror annotation) {
        String fullName = annotation.getAnnotationType().toString();
        String simpleName = fullName.substring(fullName.lastIndexOf('.') + 1);

        Map<? extends ExecutableElement, ? extends AnnotationValue> values =
                annotation.getElementValues();
        if (!values.isEmpty()) {
            StringBuilder sb = new StringBuilder(simpleName).append("(");
            boolean first = true;
            for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry :
                    values.entrySet()) {
                if (!first) {
                    sb.append(", ");
                }
                sb.append(entry.getKey().getSimpleName()).append("=").append(entry.getValue());
                first = false;
            }
            sb.append(")");
            return sb.toString();
        }
        return simpleName;
    }

    /**
     * Renders a field-level annotation for the generated source. For {@code @Schema} (OpenAPI),
     * this delegates to {@link SchemaAnnotationSupport} to merge in an
     * {@code implementation = <FieldType>.class} attribute (unless the source annotation already
     * declares one) and mark the property nullable, so OpenAPI tooling documents the field as its
     * real type rather than the generated {@code OptionalField<T>} wrapper while retaining
     * PATCH's explicit-null semantics.
     */
    static String getFieldAnnotationText(AnnotationMirror annotation, TypeMirror fieldType) {
        if (SchemaAnnotationSupport.isSchemaAnnotation(annotation)) {
            return SchemaAnnotationSupport.renderSchemaAnnotationText(annotation, fieldType);
        }
        return getSimpleAnnotationName(annotation);
    }
}
