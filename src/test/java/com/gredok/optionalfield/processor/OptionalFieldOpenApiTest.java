package com.gredok.optionalfield.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OptionalFieldOpenApiTest {

    @OptionalClassReq
    static class OpenApiModel {
        @Schema(description = "The user's display name", example = "Alice")
        private String name;

        private String nickname;

        @Schema(description = "A value with an explicitly selected schema", implementation = UUID.class)
        private Object externalId;
    }

    @Test
    void shouldExposeWrappedValueTypeAndSchemaMetadata() {
        ResolvedSchema resolved = ModelConverters.getInstance()
                .resolveAsResolvedSchema(new AnnotatedType(OpenApiModelReq.class));

        io.swagger.v3.oas.models.media.Schema<?> requestSchema =
                resolved.referencedSchemas.get(OpenApiModelReq.class.getSimpleName());
        assertNotNull(requestSchema);

        io.swagger.v3.oas.models.media.Schema<?> name = property(requestSchema, "name");
        assertEquals("string", name.getType());
        assertEquals("The user's display name", name.getDescription());
        assertEquals("Alice", name.getExample());
        assertTrue(name.getNullable(), "PATCH properties must allow an explicit null");
        assertFalse(requestSchema.getRequired() != null && requestSchema.getRequired().contains("name"));

        io.swagger.v3.oas.models.media.Schema<?> nickname = property(requestSchema, "nickname");
        assertEquals("string", nickname.getType());
        assertTrue(nickname.getNullable());
        assertFalse(requestSchema.getRequired() != null
                && requestSchema.getRequired().contains("nickname"));

        assertFalse(resolved.referencedSchemas.containsKey(OptionalField.class.getSimpleName()),
                "OpenAPI must not expose the OptionalField wrapper");
        assertNull(name.getProperties(), "Wrapper internals must not appear on the property schema");
    }

    @Test
    void shouldPreserveExplicitSchemaImplementation() {
        Schema schema = field("externalId").getAnnotation(Schema.class);

        assertNotNull(schema);
        assertEquals(UUID.class, schema.implementation());
        assertTrue(schema.nullable());
        assertEquals("A value with an explicitly selected schema", schema.description());
    }

    private static java.lang.reflect.Field field(String name) {
        try {
            return OpenApiModelReq.class.getDeclaredField(name);
        } catch (NoSuchFieldException exception) {
            throw new AssertionError(exception);
        }
    }

    private static io.swagger.v3.oas.models.media.Schema<?> property(
            io.swagger.v3.oas.models.media.Schema<?> schema, String name) {
        assertNotNull(schema.getProperties());
        io.swagger.v3.oas.models.media.Schema<?> property = schema.getProperties().get(name);
        assertNotNull(property);
        return property;
    }
}
