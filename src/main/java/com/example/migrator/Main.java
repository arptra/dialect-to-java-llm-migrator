package com.example.migrator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.cdimascio.dotenv.Dotenv;
import org.everit.json.schema.Schema;
import org.everit.json.schema.ValidationException;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;

public class Main {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("Usage: run <path-to-dialect-file>");
            return;
        }
        Path src = Path.of(args[0]);
        String code = Files.readString(src);
        Dotenv dotenv = Dotenv
                .configure()
                .directory("./")
                .filename(".env")
                .ignoreIfMissing().load();

        // 1) Build parse prompt
        String doc = System.getenv().getOrDefault("DIALECT_DOC", ""); // опционально
        String parsePrompt = Files.readString(Path.of("prompts/parse_to_ir.txt"))
                .replace("{{DOC}}", doc)
                .replace("{{CODE}}", code);

        // 2) Call LLM -> IR JSON
        String irJson = LlmClient.defaultClient().complete(parsePrompt, "compiler");
        irJson = IrNormalizer.normalize(irJson);
        // 3) Validate IR against schema
        Files.createDirectories(Path.of("build/debug"));
        Files.writeString(Path.of("build/debug/ir.normalized.json"), irJson); // <<< посмотреть что реально приходит
        validateIr(irJson);

        // 4) Generate Java from IR
        String mappings = System.getenv().getOrDefault("MAPPINGS", "");
        String genPrompt = Files.readString(Path.of("prompts/generate_java.txt"))
                .replace("{{IR_JSON}}", irJson)
                .replace("{{MAPPINGS}}", mappings);
        String fileBundle = LlmClient.defaultClient().complete(genPrompt, "generator");

        // 5) Materialize files
        Files.writeString(Path.of("build/generated/java_bundle.txt"), fileBundle);
        CodeBundle.writeFilesFromBundle(fileBundle, Path.of("."));

        System.out.println("Generation complete. See build/generated/java_bundle.txt");
    }

    private static String sanitizeJson(String raw) {
        if (raw == null) return "";
        String s = raw.trim();

        // Срезаем markdown-ограды ```...```
        if (s.startsWith("```")) {
            int first = s.indexOf('{');
            int last = s.lastIndexOf('}');
            if (first >= 0 && last > first) {
                s = s.substring(first, last + 1);
            }
        }

        // Иногда LLM дописывает пояснения до/после JSON
        // Вырезаем первый валидный блок {...}
        int first = s.indexOf('{');
        int last = s.lastIndexOf('}');
        if (first >= 0 && last > first) {
            s = s.substring(first, last + 1);
        }
        return s;
    }

    private static void validateIr(String irJsonRaw) throws IOException {
        String irJson = sanitizeJson(irJsonRaw);
        try {
            String schemaStr = Files.readString(Path.of("ir/schema.json"));
            JSONObject rawSchema = new JSONObject(schemaStr);
            Schema schema = SchemaLoader.load(rawSchema);
            schema.validate(new JSONObject(irJson));
        } catch (ValidationException vex) {
            // Соберём все нарушения, включая вложенные
            String details = vex.getAllMessages().stream().collect(Collectors.joining("\n - "));
            // Более структурированный вывод
            StringBuilder sb = new StringBuilder("IR validation failed:\n");
            for (ValidationException e : vex.getCausingExceptions().isEmpty() ? java.util.List.of(vex) : vex.getCausingExceptions()) {
                sb.append(" - at ").append(e.getPointerToViolation())
                        .append(" | rule=").append(e.getErrorMessage());
                if (e.getViolatedSchema() != null && e.getViolatedSchema().getDescription() != null) {
                    sb.append(" | schemaDesc=").append(e.getViolatedSchema().getDescription());
                }
                sb.append("\n");
            }
            throw new IOException(sb.toString(), vex);
        } catch (Exception ex) {
            throw new IOException("IR validation failed: " + ex.getMessage(), ex);
        }
    }
}
