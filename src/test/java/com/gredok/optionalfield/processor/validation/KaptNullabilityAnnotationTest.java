package com.gredok.optionalfield.processor.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gredok.optionalfield.processor.OptionalClassReq;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import java.lang.reflect.AnnotatedParameterizedType;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KaptNullabilityAnnotationTest {

    @OptionalClassReq
    static class KotlinStyleModel {
        @org.jetbrains.annotations.NotNull
        private String requiredName;

        @org.jetbrains.annotations.Nullable
        private String optionalName;

        @org.jetbrains.annotations.NotNull
        @jakarta.validation.constraints.NotNull
        private String alreadyConstrained;
    }

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldConvertJetBrainsNotNullToJakartaConstraint() throws NoSuchFieldException {
        AnnotatedParameterizedType fieldType = (AnnotatedParameterizedType) KotlinStyleModelReq.class
                .getDeclaredField("requiredName")
                .getAnnotatedType();
        NotNull annotation = fieldType.getAnnotatedActualTypeArguments()[0]
                .getAnnotation(NotNull.class);

        assertNotNull(annotation);
        assertEquals(NotNull.class, annotation.annotationType());

        KotlinStyleModelReq request = KotlinStyleModelReq.builder().requiredName(null).build();
        Set<ConstraintViolation<KotlinStyleModelReq>> violations = validator.validate(request);
        assertEquals(1, violations.size());
    }

    @Test
    void shouldDropJetBrainsNullableAnnotation() throws NoSuchFieldException {
        assertTrue(Set.of(KotlinStyleModelReq.class
                .getDeclaredField("optionalName")
                .getAnnotatedType()
                .getAnnotations()).isEmpty());
    }

    @Test
    void shouldNotDuplicateAnExistingJakartaConstraint() throws NoSuchFieldException {
        AnnotatedParameterizedType fieldType = (AnnotatedParameterizedType) KotlinStyleModelReq.class
                .getDeclaredField("alreadyConstrained")
                .getAnnotatedType();

        assertEquals(1, fieldType.getAnnotatedActualTypeArguments()[0]
                .getAnnotationsByType(NotNull.class).length);
    }
}
