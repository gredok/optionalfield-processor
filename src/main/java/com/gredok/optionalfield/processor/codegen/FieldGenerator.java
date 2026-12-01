package com.gredok.optionalfield.processor.codegen;

import java.io.PrintWriter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;

/** Renders a single source field as its generated {@code OptionalField<T>}-wrapped declaration. */
final class FieldGenerator {

    /**
     * Annotations to drop entirely from the generated field. Currently empty — kept as an
     * explicit extension point for annotations that should never be forwarded.
     */
    private static final Set<String> SKIP_ANNOTATIONS = Set.of();

    private FieldGenerator() {
    }

    static void generateField(PrintWriter out, Element field, Elements elementUtils) {
        // Get all annotations except OptionalField
        List<? extends AnnotationMirror> annotations = field.getAnnotationMirrors().stream()
                .filter(am -> !am.getAnnotationType().toString().contains("OptionalClassReq"))
                .filter(am -> !SKIP_ANNOTATIONS.contains(am.getAnnotationType().toString().substring(am.getAnnotationType().toString().lastIndexOf('.') + 1)))
                .toList();

        List<? extends AnnotationMirror> fieldAnnotations = annotations.stream()
                .filter(FieldGenerator::isFieldAnnotation)
                .toList();
        List<? extends AnnotationMirror> typeAnnotations = annotations.stream()
                .filter(am -> !isFieldAnnotation(am))
                .toList();

        StringBuilder fieldDeclaration = new StringBuilder("    private ");

        fieldAnnotations.forEach(am ->
                fieldDeclaration.append("@")
                        .append(AnnotationTextRenderer.getFieldAnnotationText(am, field.asType())).append(" ")
        );

        boolean hasOpenApiSchema = fieldAnnotations.stream()
                .anyMatch(SchemaAnnotationSupport::isSchemaAnnotation);
        if (SchemaAnnotationSupport.isOpenApiAvailable(elementUtils) && !hasOpenApiSchema) {
            fieldDeclaration.append(SchemaAnnotationSupport.syntheticSchemaAnnotationText(field.asType()));
        }

        fieldDeclaration.append("OptionalField<");

        // Add type annotations (e.g. @NotNull). KAPT's JetBrains nullability annotations need
        // special handling because older versions cannot legally be emitted at TYPE_USE.
        Set<String> generatedTypeAnnotations = new LinkedHashSet<>();
        typeAnnotations.forEach(annotation -> {
            String annotationText = NullabilityAnnotationSupport.generatedTypeAnnotationText(annotation, elementUtils);
            if (annotationText != null) {
                generatedTypeAnnotations.add(annotationText);
            }
        });
        generatedTypeAnnotations.forEach(annotationText ->
                fieldDeclaration.append("@").append(annotationText).append(" "));

        // Add the type
        TypeMirror fieldType = field.asType();
        fieldDeclaration
                .append(TypeNames.getSimpleType(fieldType, elementUtils))
                .append("> ")
                .append(field.getSimpleName())
                .append(" = new OptionalField<>(\"").append(field.getSimpleName()).append("\", false, null)")
                .append(";");

        out.println(fieldDeclaration);
    }

    static boolean isFieldAnnotation(AnnotationMirror annotation) {
        String fullName = annotation.getAnnotationType().toString();
        String simpleName = fullName.substring(fullName.lastIndexOf('.') + 1);
        return simpleName.equals("JsonProperty")
                || simpleName.equals("JsonSerialize")
                || simpleName.equals("JsonDeserialize")
                || SchemaAnnotationSupport.isSchemaAnnotation(annotation);
    }

    /**
     * A field is processable (wrapped as a generated {@code OptionalField<T>}) only if it's an
     * instance field. Static fields (constants) on the source class are left out of the generated
     * request class entirely — they're not part of the wire payload.
     */
    static boolean isProcessableField(Element field) {
        return field.getKind() == ElementKind.FIELD && !field.getModifiers().contains(Modifier.STATIC);
    }
}
