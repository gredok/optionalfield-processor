package com.gredok.optionalfield.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/** Specifies {@code @OptionalClassReq(emptyStringAsNull = ...)}. */
class EmptyStringAsNullTest {

    @OptionalClassReq(emptyStringAsNull = true)
    static class EmptyAsNullModel {
        private String a;
        private String b;
        private String c;
        private String d;
        private List<String> tags;
        private Object meta;
        private CharSequence label;
    }

    @OptionalClassReq
    static class DefaultModel {
        private String a;
        private String b;
        private String c;
    }

    private final ObjectMapper mapper = JsonMapper.builder().build();

    @Test
    void emptyStringBecomesNullWhenEnabled() {
        EmptyAsNullModelReq result = mapper.readValue("""
                {"a": "", "b": null, "d": "x", "tags": [""], "meta": "", "label": ""}
                """, EmptyAsNullModelReq.class);

        // "" -> present with null value
        assertTrue(result.getA().isPresent());
        assertNull(result.getA().getValue());
        // explicit null stays present + null
        assertTrue(result.getB().isPresent());
        assertNull(result.getB().getValue());
        // absent stays absent
        assertFalse(result.getC().isPresent());
        assertNull(result.getC().getValue());
        // non-empty strings are untouched
        assertEquals("x", result.getD().getValue());
        // only top-level String fields are converted
        assertEquals(List.of(""), result.getTags().getValue());
        // only fields declared as String are converted
        assertEquals("", result.getMeta().getValue());
        assertEquals("", result.getLabel().getValue());
    }

    @Test
    void emptyStringIsKeptByDefault() {
        DefaultModelReq result = mapper.readValue("""
                {"a": "", "b": null}
                """, DefaultModelReq.class);

        assertTrue(result.getA().isPresent());
        assertEquals("", result.getA().getValue());
        assertTrue(result.getB().isPresent());
        assertNull(result.getB().getValue());
        assertFalse(result.getC().isPresent());
    }
}
