package com.gredok.optionalfield.processor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a POJO for compile-time generation of a corresponding {@code *Req} class.
 *
 * <p>The annotation processor generates a class named {@code <OriginalClass>Req} in the same
 * package, where every field is wrapped in {@link OptionalField OptionalField&lt;T&gt;}. The
 * generated class includes getters, setters, a builder, and inner {@code Deserializer} /
 * {@code Serializer} classes wired to Jackson automatically via {@code @JsonDeserialize} /
 * {@code @JsonSerialize}.
 *
 * <pre>{@code
 * @OptionalClassReq
 * public class UpdateUserRequest {
 *     private String name;
 *     private String note;
 * }
 * // Generates: UpdateUserRequestReq with OptionalField<String> name, note
 * }</pre>
 *
 * <p>Field annotations are forwarded to the generated class:
 * <ul>
 *   <li>{@code @JsonProperty}, {@code @JsonSerialize}, {@code @JsonDeserialize} — placed at
 *       field level</li>
 *   <li>Jakarta Validation annotations (e.g. {@code @NotNull}) — placed inside the type
 *       argument: {@code OptionalField<@NotNull String>}</li>
 *   <li>{@code @Schema} (OpenAPI) — when Swagger annotations are available, generated for every
 *       field and merged with any source annotation metadata. Unless the source annotation
 *       already declares {@code implementation}, it points at the field's real type rather than
 *       {@code OptionalField<T>}. The generated schema is nullable by default so it represents
 *       an explicitly supplied {@code null} value</li>
 * </ul>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface OptionalClassReq {

    /**
     * When {@code true}, an empty JSON string ({@code ""}) sent for a {@code String}-typed field
     * is deserialized as a present field with a {@code null} value, so a cleared text input is
     * stored as {@code NULL} rather than {@code ''}.
     *
     * <p>Defaults to {@code false}: empty strings are kept as {@code ""}, since for PATCH APIs the
     * two commonly represent distinct updates. Absent fields and explicit {@code null}s are
     * unaffected either way, and only top-level fields of the annotated class are converted
     * (strings nested inside collections or other objects are left as they are), and only fields
     * declared as {@code String} — an {@code Object} or {@code CharSequence} field keeps {@code ""}.
     *
     * <p>The conversion also applies to fields that must not be {@code null} (a non-null Kotlin
     * {@code String}, or one annotated {@code @NotNull}): {@code ""} becomes {@code null} there too,
     * so Bean Validation rejects it rather than accepting an empty value.
     *
     * @return whether empty strings become {@code null} on deserialization
     */
    boolean emptyStringAsNull() default false;
}
