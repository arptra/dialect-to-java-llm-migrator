package com.example.migrator.core;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;

public final class IrNormalizer {
    private static final ObjectMapper M = new ObjectMapper();
    private IrNormalizer(){}

    public static String normalize(String rawJson) {
        try {
            JsonNode root = M.readTree(rawJson);
            if (!root.isObject()) return rawJson;
            ObjectNode o = (ObjectNode) root;

            if (o.has("parameters") && !o.has("params")) { o.set("params", o.get("parameters")); o.remove("parameters"); }
            if (o.has("params") && o.get("params").isArray()) {
                for (JsonNode p : o.withArray("params")) if (p.isObject()) {
                    ObjectNode pn = (ObjectNode) p;
                    if (pn.has("mode") && !pn.has("direction")) { pn.set("direction", pn.get("mode")); pn.remove("mode"); }
                }
            }
            if (o.has("unitType") && o.get("unitType").isTextual()) {
                String ut = o.get("unitType").asText().trim().toLowerCase(Locale.ROOT);
                if ("procedure".equals(ut)) o.put("unitType", "Procedure");
                else if ("function".equals(ut)) o.put("unitType", "Function");
                else if ("package".equals(ut)) o.put("unitType", "Package");
            }
            if (o.has("statements") && o.get("statements").isArray()) {
                ArrayNode arr = (ArrayNode) o.get("statements");
                for (int i=0;i<arr.size();i++) {
                    JsonNode n = arr.get(i);
                    if (n.isTextual()) {
                        String text = n.asText();
                        ObjectNode s = M.createObjectNode();
                        s.put("sql", text);
                        String k = guessKind(text);
                        s.put("kind", k != null ? k : "Call");
                        arr.set(i, s);
                        n = s;
                    }
                    if (!n.isObject()) continue;
                    ObjectNode s = (ObjectNode) n;
                    if (!s.has("kind")) {
                        if (s.has("sql") && s.get("sql").isTextual()) {
                            String k = guessKind(s.get("sql").asText());
                            if (k != null) s.put("kind", k);
                        }
                    }
                    if (!s.has("kind")) {
                        s.put("kind", "Call");
                        ArrayNode a = s.has("assumptions") && s.get("assumptions").isArray()
                                ? (ArrayNode) s.get("assumptions")
                                : M.createArrayNode();
                        a.add("Could not infer statement kind; defaulted to Call");
                        s.set("assumptions", a);
                    }
                    if (s.has("kind") && s.get("kind").isTextual()) {
                        String k = s.get("kind").asText();
                        if ("SelectInto".equalsIgnoreCase(k)) {
                            s.put("kind", "Select");
                            if (!s.has("into")) s.set("into", M.createArrayNode());
                        }
                    }
                }
            }
            return M.writerWithDefaultPrettyPrinter().writeValueAsString(root);
        } catch (Exception e) { return rawJson; }
    }

    private static String guessKind(String text) {
        String s = text == null ? "" : text.trim().toUpperCase(Locale.ROOT);
        if (s.startsWith("SELECT")) return "Select";
        if (s.startsWith("INSERT")) return "Insert";
        if (s.startsWith("UPDATE")) return "Update";
        if (s.startsWith("DELETE")) return "Delete";
        if (s.startsWith("COMMIT")) return "Commit";
        if (s.startsWith("ROLLBACK")) return "Rollback";
        if (s.startsWith("CALL") || s.startsWith("EXEC")) return "Call";
        return null;
    }
}
