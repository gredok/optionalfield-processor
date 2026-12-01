# OptionalField Processor

[![Maven Central](https://img.shields.io/maven-central/v/com.gredok/optionalfield-processor.svg)](https://central.sonatype.com/artifact/com.gredok/optionalfield-processor)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-21%2B-orange.svg)](https://openjdk.org/)
[![CI](https://github.com/gredok/optionalfield-processor/actions/workflows/ci.yml/badge.svg)](https://github.com/gredok/optionalfield-processor/actions/workflows/ci.yml)

A Java annotation processor that solves the **PATCH request problem**: distinguishing between a field that was **not sent** in a JSON payload and a field that was **explicitly set to null**.

## The problem

With standard Jackson deserialization, you can't tell the difference between:
```json
{ "name": "Alice" }          // note was not sent
{ "name": "Alice", "note": null }  // note was explicitly nulled
```

Both result in `note == null`. For PATCH endpoints, this matters — you should only update fields that were actually sent.

## How it works

Annotate a plain POJO with `@OptionalClassReq`:

```java
@OptionalClassReq
public class UpdateUserRequest {
    private String name;
    private String note;
}
```

The annotation processor generates `UpdateUserRequestReq` at compile time, where every field is wrapped in `OptionalField<T>`:

```java
// Generated class (simplified)
@JsonDeserialize(using = UpdateUserRequestReq.Deserializer.class)
@JsonSerialize(using = UpdateUserRequestReq.Serializer.class)
public class UpdateUserRequestReq {
    private OptionalField<String> name = new OptionalField<>("name", false, null);
    private OptionalField<String> note = new OptionalField<>("note", false, null);
    // getters, setters, builder, Deserializer, Serializer ...
}
```

Use it in your controller:

```java
@PatchMapping("/users/{id}")
public void updateUser(@PathVariable Long id, @RequestBody UpdateUserRequestReq req) {
    if (req.getName().isPresent()) {
        user.setName(req.getName().getValue()); // may be null
    }
    if (req.getNote().isPresent()) {
        user.setNote(req.getNote().getValue()); // may be null
    }
}
```

`OptionalField<T>` carries three pieces of information:
- `isPresent()` — whether the field appeared in the JSON at all
- `getValue()` — the deserialized value (may be `null` even when present)
- `getFieldName()` — the field name

The serializer only writes fields where `isPresent()` is `true`, so serializing a partially-filled `*Req` object produces a minimal JSON patch document.

## Installation

Available on Maven Central — no extra repositories or credentials needed.

### Gradle

```kotlin
dependencies {
    implementation("com.gredok:optionalfield-processor:0.3.0")
    annotationProcessor("com.gredok:optionalfield-processor:0.3.0")
}

repositories {
    mavenCentral()
}
```

### Maven

```xml
<dependency>
    <groupId>com.gredok</groupId>
    <artifactId>optionalfield-processor</artifactId>
    <version>0.3.0</version>
</dependency>
```

## Requirements

- Java 21+
- Jackson 3.x (`tools.jackson.*`)

## Annotations forwarded to generated class

Field-level annotations (`@JsonProperty`, `@JsonSerialize`, `@JsonDeserialize`, `@Schema` from OpenAPI) are forwarded to the generated class. When Swagger annotations are on the compilation classpath, every generated field receives an OpenAPI `implementation = <FieldType>.class`, so tooling documents its real type instead of the generated `OptionalField<T>` wrapper. Existing `@Schema` metadata is preserved. Generated OpenAPI properties are optional and nullable by default, matching PATCH semantics: a client may omit a property or explicitly send `null`. Jakarta Validation annotations (e.g. `@NotNull`) are placed inside the type argument `OptionalField<@NotNull String>`.

For example:

```java
@OptionalClassReq
public class UpdateUserRequest {
    @Schema(description = "The user's display name", example = "Alice")
    private String name;
}
```

OpenAPI tooling sees `UpdateUserRequestReq.name` as a nullable string and keeps the description
and example. It does not expose the `OptionalField` implementation properties (`fieldName`,
`present`, and `value`). No additional OpenAPI configuration is required beyond the annotation
dependency already used by your application.

## Empty strings

By default an empty string is kept as `""`: for PATCH APIs, "set to empty" and "set to null" are
often different updates. To store a cleared text input as `null` instead, opt in per class:

```java
@OptionalClassReq(emptyStringAsNull = true)
public class UpdateUserRequest {
    private String name;
    private String note;
}
```

With the option on, `{"note": ""}` gives `note.isPresent() == true` and `note.getValue() == null`.
Absent fields and explicit `null`s are unaffected. Only top-level fields declared as `String` are
converted; strings inside lists or nested objects keep `""`. A field that must not be null (a
non-null Kotlin `String`, or one annotated `@NotNull`) is converted too, so Bean Validation
rejects `""` for it.

## Builder

The generated class includes a builder:

```java
UpdateUserRequestReq req = UpdateUserRequestReq.builder()
    .name("Alice")   // marks name as present
    .build();
// req.getNote().isPresent() == false
```

## Demo

Ready-to-copy usage examples (a partial-update helper that applies only the `OptionalField`s that are present onto an existing entity, via reflection) live in:
- [`demo/ObjectUpdater.kt`](demo/ObjectUpdater.kt) (Kotlin)
- [`demo/ObjectUpdater.java`](demo/ObjectUpdater.java) (Java)

## License

Apache 2.0
