package com.example.migrator.gen;

import com.fasterxml.jackson.databind.*;
import java.io.IOException; import java.nio.file.*; import java.util.*; import java.util.regex.*;

public final class TestGenerator {
    private static final ObjectMapper M = new ObjectMapper();
    private TestGenerator(){}

    public static void generateSqlArgChecks(Path irPath, Path outTestDir) throws IOException {
        String ir = Files.readString(irPath);
        JsonNode root = M.readTree(ir);
        String name = root.path("name").asText("Unit");
        String cls = toJavaId(name) + "SqlArgsTest";
        String pkg = "com.example.generated.tests";
        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(pkg).append(";\n");
        sb.append("import org.junit.jupiter.api.*;\nimport static org.junit.jupiter.api.Assertions.*;\n\n");
        sb.append("public class ").append(cls).append(" {\n");
        int idx = 0;
        for (JsonNode s : root.withArray("statements")) {
            String kind = s.path("kind").asText("");
            if (!List.of("Select","Insert","Update","Delete").contains(kind)) continue;
            String sql = s.path("sql").asText("");
            List<String> args = new ArrayList<>(); for (JsonNode a : s.withArray("args")) args.add(a.asText());
            List<String> params = parseParams(sql);
            sb.append("  @Test void stmt_").append(idx++).append("() {\n");
            sb.append("    assertEquals(").append(params.size()).append(", ").append(args.size()).append(", \"args size\");\n");
            for (String a : args) {
                sb.append("    assertTrue(").append(params.toString()).append(".toString().contains(\"").append(a).append("\"), \"missing param: ").append(a).append("\");\n");
            }
            sb.append("  }\n");
        }
        sb.append("}\n");
        Path out = outTestDir.resolve(pkg.replace('.', '/')).resolve(cls + ".java");
        Files.createDirectories(out.getParent()); Files.writeString(out, sb.toString());
    }

    private static List<String> parseParams(String sql) {
        if (sql == null) return List.of();
        Matcher m = Pattern.compile(":[a-zA-Z_][a-zA-Z0-9_]*").matcher(sql);
        List<String> out = new ArrayList<>();
        while (m.find()) out.add(m.group().substring(1));
        return out;
    }
    private static String toJavaId(String s) { if (s==null||s.isBlank()) return "Unit"; String t=s.replaceAll("[^a-zA-Z0-9_]","_"); if(!Character.isJavaIdentifierStart(t.charAt(0))) t="_"+t; return t; }
}
