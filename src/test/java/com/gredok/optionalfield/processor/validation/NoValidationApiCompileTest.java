package com.gredok.optionalfield.processor.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A consumer without {@code jakarta.validation-api} on its compile classpath must still be able to
 * compile a generated {@code *Req} class for a Kotlin/KAPT-style source carrying JetBrains
 * {@code @NotNull}: the processor must not emit Jakarta's {@code @NotNull} in that case.
 */
class NoValidationApiCompileTest {

    private static final String SOURCE = """
            package demo;

            import com.gredok.optionalfield.processor.OptionalClassReq;

            @OptionalClassReq
            public class KotlinModel {
                @org.jetbrains.annotations.NotNull
                private String name;

                @org.jetbrains.annotations.Nullable
                private String note;
            }
            """;

    @Test
    void generatedClassCompilesWithoutValidationApi(@TempDir Path tmp) throws Exception {
        Path srcDir = Files.createDirectories(tmp.resolve("src/demo"));
        Path source = Files.writeString(srcDir.resolve("KotlinModel.java"), SOURCE);
        Path out = Files.createDirectories(tmp.resolve("out"));
        Path generated = Files.createDirectories(tmp.resolve("generated"));

        // The test runtime classpath minus every Bean Validation jar (API and provider).
        String classpath = Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .filter(entry -> !entry.contains("validation"))
                .collect(Collectors.joining(File.pathSeparator));
        assertFalse(classpath.contains("jakarta.validation"), "validation API must be off the classpath");

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        StringWriter diagnostics = new StringWriter();
        boolean compiled;
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(null, null, null)) {
            compiled = compiler.getTask(
                    diagnostics,
                    fileManager,
                    null,
                    List.of(
                            "-classpath", classpath,
                            "-processorpath", classpath,
                            "-processor", "com.gredok.optionalfield.processor.OptionalFieldProcessor",
                            "-d", out.toString(),
                            "-s", generated.toString()),
                    null,
                    fileManager.getJavaFileObjects(source.toFile())).call();
        }

        assertTrue(compiled, "compilation failed:\n" + diagnostics);
        String generatedSource = Files.readString(generated.resolve("demo/KotlinModelReq.java"));
        assertFalse(generatedSource.contains("jakarta.validation"), generatedSource);
        assertFalse(generatedSource.contains("@NotNull"), generatedSource);
    }
}
