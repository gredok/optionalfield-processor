package com.gredok.optionalfield.processor.codegen;

import java.util.HashSet;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;

/** Collects the fully-qualified names that need an {@code import} in a generated {@code *Req} class. */
final class ImportCollector {

    private ImportCollector() {
    }

    static Set<String> getAnnotationImports(Element field, Elements elementUtils) {
        Set<String> imports = new HashSet<>();
        for (AnnotationMirror annotation : field.getAnnotationMirrors()) {
            if (!annotation.getAnnotationType().toString().contains("OptionalField")) {
                addGeneratedAnnotationImport(imports, annotation, elementUtils);
            }
        }
        return imports;
    }

    static String getPackageName(Element element, Elements elementUtils) {
        return elementUtils.getPackageOf(element).getQualifiedName().toString();
    }

    static Set<String> getRequiredImports(TypeMirror type, String skippedPackage, Elements elementUtils) {
        Set<String> imports = new HashSet<>();

        if (type.getKind() == TypeKind.DECLARED) {
            DeclaredType declaredType = (DeclaredType) type;
            TypeElement typeElement = (TypeElement) declaredType.asElement();
            // Add import for the main type
            String fullName = typeElement.getQualifiedName().toString();
            if (!fullName.startsWith("java.lang.") && !fullName.contains(skippedPackage)) { // Skip java.lang packages
                imports.add(fullName);
            }

            // Add imports for annotations on the type
            for (AnnotationMirror annotation : type.getAnnotationMirrors()) {
                addGeneratedAnnotationImport(imports, annotation, elementUtils);
            }

            // Add imports for generic parameters
            for (TypeMirror typeArg : declaredType.getTypeArguments()) {
                imports.addAll(getRequiredImports(typeArg, skippedPackage, elementUtils));
                for (AnnotationMirror annotation : typeArg.getAnnotationMirrors()) {
                    addGeneratedAnnotationImport(imports, annotation, elementUtils);
                }
            }
        }

        return imports;
    }

    private static void addGeneratedAnnotationImport(
            Set<String> imports, AnnotationMirror annotation, Elements elementUtils) {
        String generatedImport = NullabilityAnnotationSupport.generatedImport(annotation, elementUtils);
        if (generatedImport != null) {
            imports.add(generatedImport);
        }
    }
}
