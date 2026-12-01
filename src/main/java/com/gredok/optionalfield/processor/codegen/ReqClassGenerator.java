package com.gredok.optionalfield.processor.codegen;

import com.gredok.optionalfield.processor.OptionalClassReq;
import com.gredok.optionalfield.processor.OptionalFieldProcessor;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.processing.Filer;
import javax.annotation.processing.Messager;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.Name;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;

/**
 * Assembles a whole generated {@code *Req} class for one {@code @OptionalClassReq}-annotated
 * source class: imports, fields, getters/setters, constructor, builder, {@code toMap}, and the
 * Deserializer/Serializer stubs. One instance is created per processing environment and reused
 * across every annotated class in the round.
 */
public final class ReqClassGenerator {

    private final Filer filer;
    private final Messager messager;
    private final Elements elementUtils;

    public ReqClassGenerator(ProcessingEnvironment processingEnv) {
        this.filer = processingEnv.getFiler();
        this.messager = processingEnv.getMessager();
        this.elementUtils = processingEnv.getElementUtils();
    }

    public void generate(TypeElement classElement) {
        String className = classElement.getSimpleName() + "Req";
        String packageName = ImportCollector.getPackageName(classElement, elementUtils);

        try {
            JavaFileObject sourceFile = filer.createSourceFile(packageName + "." + className);

            Set<String> imports = new HashSet<>();
            imports.add("tools.jackson.databind.annotation.JsonDeserialize");
            imports.add("tools.jackson.databind.annotation.JsonSerialize");
            imports.add(OptionalFieldProcessor.PACKAGE + ".OptionalField");
            imports.add(OptionalFieldProcessor.PACKAGE + ".jackson.AbstractOptionalFieldClassDeserializer");
            imports.add(OptionalFieldProcessor.PACKAGE + ".jackson.AbstractOptionalFieldClassSerializer");
            imports.add("java.util.HashMap");
            imports.add("java.util.Map");
            if (SchemaAnnotationSupport.isOpenApiAvailable(elementUtils)) {
                imports.add(SchemaAnnotationSupport.OPENAPI_SCHEMA_ANNOTATION);
            }

            // Collect imports
            for (Element field : classElement.getEnclosedElements()) {
                if (FieldGenerator.isProcessableField(field)) {
                    imports.addAll(ImportCollector.getAnnotationImports(field, elementUtils));
                }
                imports.addAll(ImportCollector.getRequiredImports(field.asType(), classElement.getSimpleName() + "Builder", elementUtils));
            }

            try (PrintWriter out = new PrintWriter(sourceFile.openWriter())) {
                out.println("package " + packageName + ";");
                out.println();

                // Write imports
                imports.forEach(imp -> out.println("import " + imp + ";"));

                out.println();

                out.println("@JsonDeserialize(using = " + className + ".Deserializer.class)");
                out.println("@JsonSerialize(using = " + className + ".Serializer.class)");
                out.println("public class " + className + " {");

                // Generate fields
                for (Element field : classElement.getEnclosedElements()) {
                    if (FieldGenerator.isProcessableField(field)) {
                        FieldGenerator.generateField(out, field, elementUtils);
                    }
                }

                // Generate getters
                generateGetters(out, classElement);

                // Generate setters
                generateSetters(out, classElement);

                // Generate constructors
                generateConstructors(out, className);

                // Generate Builder
                generateBuilder(out, classElement);

                generateToMap(out, classElement);

                generateDeserializer(out, classElement);

                generateSerializer(out, classElement);

                out.println("}");
            }
        } catch (IOException e) {
            messager.printMessage(Diagnostic.Kind.ERROR,
                    "Failed to generate main class: " + e.getMessage(), classElement);
        }
    }

    private void generateGetters(PrintWriter out, TypeElement classElement) {
        for (Element field : classElement.getEnclosedElements()) {
            if (FieldGenerator.isProcessableField(field)) {
                String fieldName = field.getSimpleName().toString();
                String simpleType = TypeNames.getSimpleTypeName(field.asType());
                String capitalizedFieldName = fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1);
                out.println();
                out.println("    public OptionalField<" + simpleType + "> get" + capitalizedFieldName + "() {");
                out.println("        return this." + fieldName + ";");
                out.println("    }");
            }
        }
    }

    private void generateSetters(PrintWriter out, TypeElement classElement) {
        for (Element field : classElement.getEnclosedElements()) {
            if (FieldGenerator.isProcessableField(field)) {
                String fieldName = field.getSimpleName().toString();
                String simpleType = TypeNames.getSimpleTypeName(field.asType());
                String capitalizedFieldName = fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1);
                out.println();
                out.println("    public void set" + capitalizedFieldName + "(OptionalField<" + simpleType + "> " + fieldName + ") {");
                out.println("        this." + fieldName + " = " + fieldName + " != null ? " + fieldName + " : OptionalField.empty();");
                out.println("    }");
            }
        }
    }

    private void generateConstructors(PrintWriter out, String className) {
        // Default constructor
        out.println();
        out.println("    public " + className + "() {}");
    }

    private void generateBuilder(PrintWriter out, TypeElement classElement) {
        String className = classElement.getSimpleName() + "Req";

        out.println();
        out.println("    public static Builder builder() {");
        out.println("        return new Builder();");
        out.println("    }");
        out.println();
        out.println("    public static class Builder {");

        for (Element field : classElement.getEnclosedElements()) {
            if (FieldGenerator.isProcessableField(field)) {
                String fieldName = field.getSimpleName().toString();
                String simpleType = TypeNames.getSimpleTypeName(field.asType());
                out.println("        private OptionalField<" + simpleType + "> " + fieldName + " = OptionalField.empty();");
            }
        }

        out.println();

        // Builder methods - also without annotations in parameters
        for (Element field : classElement.getEnclosedElements()) {
            if (FieldGenerator.isProcessableField(field)) {
                String fieldName = field.getSimpleName().toString();
                String simpleType = TypeNames.getSimpleTypeName(field.asType());

                out.println("        public Builder " + fieldName + "(" + simpleType + " " + fieldName + ") {");
                out.println("            this." + fieldName + " = new OptionalField<" + simpleType + ">(\"" + fieldName + "\", true, " + fieldName + ");");
                out.println("            return this;");
                out.println("        }");
                out.println();
            }
        }

        // Build method
        out.println("        public " + className + " build() {");
        out.println("            " + className + " instance = new " + className + "();");
        for (Element field : classElement.getEnclosedElements()) {
            if (FieldGenerator.isProcessableField(field)) {
                String fieldName = field.getSimpleName().toString();
                out.println("            instance." + fieldName + " = this." + fieldName + ";");
            }
        }
        out.println("            return instance;");
        out.println("        }");
        out.println("    }");
    }

    private void generateToMap(PrintWriter out, TypeElement classElement) {
        out.println();
        out.println("    public Map<String, Object> toMap() {");
        out.println("        Map<String, Object> map = new HashMap<>();");
        for (Element field : classElement.getEnclosedElements()) {
            if (FieldGenerator.isProcessableField(field)) {
                String fieldName = field.getSimpleName().toString();
                out.println("        if (this." + fieldName + ".isPresent()) map.put(\"" + fieldName + "\", this." + fieldName + ".getValue());");
            }
        }
        out.println("        return map;");
        out.println("    }");
    }

    private void generateDeserializer(PrintWriter out, TypeElement classElement) {
        Name originalClassName = classElement.getSimpleName();
        String reqClassName = originalClassName + "Req";

        out.println();

        out.println("    public static class Deserializer extends AbstractOptionalFieldClassDeserializer<" + reqClassName + "> {");

        out.println("        @Override protected Class<" + reqClassName + "> rawClass() {");
        out.println("            return " + reqClassName + ".class;");
        out.println("        }");

        OptionalClassReq options = classElement.getAnnotation(OptionalClassReq.class);
        if (options != null && options.emptyStringAsNull()) {
            out.println("        @Override protected boolean emptyStringAsNull() {");
            out.println("            return true;");
            out.println("        }");
        }

        out.println("    }");
    }

    private void generateSerializer(PrintWriter out, TypeElement classElement) {
        Name originalClassName = classElement.getSimpleName();
        String reqClassName = originalClassName + "Req";

        out.println();

        out.println("    public static class Serializer extends AbstractOptionalFieldClassSerializer<" + reqClassName + "> {");
        out.println("    }");
    }
}
