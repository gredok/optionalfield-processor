package com.gredok.optionalfield.processor.codegen;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;

/** Formats {@link TypeMirror}s as the Java source text to emit in the generated class. */
final class TypeNames {

    private TypeNames() {
    }

    static String getSimpleTypeName(TypeMirror type) {
        if (type.getKind().isPrimitive()) {
            return switch (type.getKind()) {
                case BOOLEAN -> "Boolean";
                case INT -> "Integer";
                case LONG -> "Long";
                case DOUBLE -> "Double";
                case FLOAT -> "Float";
                case SHORT -> "Short";
                case BYTE -> "Byte";
                case CHAR -> "Character";
                default -> type.toString(); // fallback
            };
        }

        // Handle generic types
        if (type instanceof DeclaredType) {
            DeclaredType declaredType = (DeclaredType) type;
            TypeElement typeElement = (TypeElement) declaredType.asElement();

            // For generic types like TreeSet<String>
            if (!declaredType.getTypeArguments().isEmpty()) {
                String mainType = typeElement.getSimpleName().toString();
                List<String> typeArgs = declaredType.getTypeArguments().stream()
                        .map(TypeNames::getSimpleTypeName)
                        .toList();
                return mainType + "<" + String.join(", ", typeArgs) + ">";
            }

            // For simple types
            return typeElement.getSimpleName().toString();
        }

        return type.toString();
    }

    static String getSimpleType(TypeMirror type, Elements elementUtils) {
        if (type.getKind().isPrimitive()) {
            return switch (type.getKind()) {
                case BOOLEAN -> "Boolean";
                case INT -> "Integer";
                case LONG -> "Long";
                case DOUBLE -> "Double";
                case FLOAT -> "Float";
                case SHORT -> "Short";
                case BYTE -> "Byte";
                case CHAR -> "Character";
                default -> type.toString(); // fallback
            };
        }

        if (type.getKind() == TypeKind.DECLARED) {
            DeclaredType declaredType = (DeclaredType) type;
            TypeElement typeElement = (TypeElement) declaredType.asElement();

            if (!declaredType.getTypeArguments().isEmpty()) {
                StringBuilder genericType = new StringBuilder();
                genericType.append(typeElement.getSimpleName());
                genericType.append("<");

                List<? extends TypeMirror> typeArgs = declaredType.getTypeArguments();
                for (int i = 0; i < typeArgs.size(); i++) {
                    if (i > 0) {
                        genericType.append(", ");
                    }

                    // Get annotations on the type argument
                    TypeMirror typeArg = typeArgs.get(i);
                    List<? extends AnnotationMirror> annotations = typeArg.getAnnotationMirrors();
                    Set<String> generatedAnnotations = new LinkedHashSet<>();
                    for (AnnotationMirror annotation : annotations) {
                        String annotationText =
                                NullabilityAnnotationSupport.generatedTypeAnnotationText(annotation, elementUtils);
                        if (annotationText != null) {
                            generatedAnnotations.add(annotationText);
                        }
                    }
                    generatedAnnotations.forEach(annotationText ->
                            genericType.append("@").append(annotationText).append(" "));

                    genericType.append(getSimpleType(typeArg, elementUtils));
                }

                genericType.append(">");
                return genericType.toString();
            }

            return typeElement.getSimpleName().toString();
        }

        return type.toString();
    }
}
