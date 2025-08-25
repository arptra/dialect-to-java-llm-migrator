package com.example.migrator.core;

import org.everit.json.schema.loader.SchemaLoader;
import org.everit.json.schema.Schema;
import org.everit.json.schema.ValidationException;
import org.json.JSONObject;
import java.nio.file.Files; import java.nio.file.Path;
import java.util.stream.Collectors;

public final class Validator {
    private static final Schema SCHEMA;
    static {
        try {
            String schemaStr = Files.readString(Path.of("ir/schema.json"));
            SCHEMA = SchemaLoader.load(new JSONObject(schemaStr));
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    public static void validateOrThrow(String irJson) {
        SCHEMA.validate(new JSONObject(irJson));
    }

    public static String explain(ValidationException vex) {
        return vex.getAllMessages().stream().collect(java.util.stream.Collectors.joining("\n - "));
    }
}
