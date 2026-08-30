package com.gredok.optionalfield.processor;

import com.gredok.optionalfield.processor.codegen.ReqClassGenerator;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Messager;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.annotation.processing.SupportedOptions;
import javax.annotation.processing.SupportedSourceVersion;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;

/**
 * Annotation processor that generates {@code *Req} classes for types annotated with
 * {@link OptionalClassReq}. Runs at compile time via the standard
 * {@code javax.annotation.processing} SPI — no manual configuration required.
 *
 * <p>The actual code generation is delegated to {@link ReqClassGenerator}; this class only wires
 * up the {@code AbstractProcessor} SPI lifecycle (discovering annotated classes and invoking the
 * generator for each).
 *
 * @see OptionalClassReq
 */
@SupportedAnnotationTypes(OptionalFieldProcessor.PACKAGE + ".OptionalClassReq")
@SupportedSourceVersion(SourceVersion.RELEASE_21)
@SupportedOptions("verbose")
public class OptionalFieldProcessor extends AbstractProcessor {

    /** Base package used in generated imports. */
    public static final String PACKAGE = "com.gredok.optionalfield.processor";

    private Messager messager;
    private ReqClassGenerator generator;

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.messager = processingEnv.getMessager();
        this.generator = new ReqClassGenerator(processingEnv);
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        if (annotations.isEmpty()) {
            return false;
        }

        for (TypeElement annotation : annotations) {
            messager.printMessage(Diagnostic.Kind.NOTE, "Found annotation: " + annotation.getQualifiedName());
        }

        // Collect all classes that contain OptionalField annotations
        Set<TypeElement> mainClasses = new HashSet<>();
        for (Element element : roundEnv.getElementsAnnotatedWith(OptionalClassReq.class)) {
            if (element.getKind() == ElementKind.CLASS) {
                TypeElement typeElement = (TypeElement) element;
                mainClasses.add(typeElement);
            }
        }

        // Generate main class for each class containing OptionalField annotations
        for (TypeElement mainClass : mainClasses) {
            generator.generate(mainClass);
        }

        return true;
    }
}
