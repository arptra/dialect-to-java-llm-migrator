package com.example.migrator;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import java.util.regex.Pattern;

public final class IrNormalizer {
    private static final ObjectMapper M = new ObjectMapper();
    private static final Pattern SQL_LEADING = Pattern.compile("^\\s*(SELECT|INSERT|UPDATE|DELETE)\\b", Pattern.CASE_INSENSITIVE);

    private IrNormalizer() {}

    public static String normalize(String rawJson) {
        try {
            JsonNode root = M.readTree(rawJson);

            if (root.isObject()) {
                ObjectNode o = (ObjectNode) root;

                // parameters -> params
                if (o.has("parameters") && !o.has("params")) {
                    o.set("params", o.get("parameters"));
                    o.remove("parameters");
                }

                // unitType to canonical
                if (o.has("unitType") && o.get("unitType").isTextual()) {
                    String ut = o.get("unitType").asText();
                    String canon = canonicalUnitType(ut);
                    if (canon != null) o.put("unitType", canon);
                }

                // normalize statements
                if (o.has("statements") && o.get("statements").isArray()){
                    ArrayNode arr = (ArrayNode) o.get("statements");
                    for (int i = 0; i < arr.size(); i++) {
                        JsonNode n = arr.get(i);

                        // 1) Если элемент — строка: оборачиваем в объект { sql: "...", kind: ... }
                        if (n.isTextual()) {
                            String text = n.asText();
                            ObjectNode s = M.createObjectNode();
                            s.put("sql", text);

                            String k = guessKindFromFreeText(text); // см. функцию ниже
                            if (k != null) s.put("kind", k);

                            // если не угадали — fallback
                            if (!s.has("kind")) {
                                s.put("kind", "Call");
                                s.put("semantics", "unknown");
                                s.set("assumptions", M.createArrayNode().add("Statement came as free text; treated as Call"));
                            }
                            arr.set(i, s);
                            n = s; // дальше применим общую логику
                        }

                        if (!n.isObject()) continue;
                        ObjectNode s = (ObjectNode) n;

                        // 2) type -> kind
                        if (s.has("type") && !s.has("kind") && s.get("type").isTextual()) {
                            s.set("kind", s.get("type"));
                            s.remove("type");
                        }

                        // 3) транзакции в виде флагов
                        if (!s.has("kind")) {
                            if (s.has("commit") && s.get("commit").asBoolean(false)) s.put("kind", "Commit");
                            else if (s.has("rollback") && s.get("rollback").asBoolean(false)) s.put("kind", "Rollback");
                        }

                        // 4) явный вызов/присваивание/курсор
                        if (!s.has("kind") && s.has("call") && s.get("call").isTextual()) s.put("kind", "Call");
                        if (!s.has("kind") && s.has("target") && s.has("value")) s.put("kind", "Assign");
                        if (!s.has("kind") && s.has("cursorName") && s.has("action") && s.get("action").isTextual()) {
                            String act = s.get("action").asText().toLowerCase();
                            if (act.contains("open"))   s.put("kind", "CursorOpen");
                            else if (act.contains("fetch"))  s.put("kind", "CursorFetch");
                            else if (act.contains("close"))  s.put("kind", "CursorClose");
                        }

                        // 5) SQL → kind
                        if (!s.has("kind") && s.has("sql") && s.get("sql").isTextual()) {
                            String sql = s.get("sql").asText();
                            String k = guessKindFromSql(sql); // SELECT/INSERT/UPDATE/DELETE
                            if (k != null) s.put("kind", k);
                        }

                        // 6) SelectInto → Select + into[]
                        if (s.has("kind") && s.get("kind").isTextual()) {
                            String k = s.get("kind").asText();
                            if ("SelectInto".equalsIgnoreCase(k)) {
                                s.put("kind", "Select");
                                if (!s.has("into")) s.set("into", M.createArrayNode());
                            } else {
                                s.put("kind", canonicalKind(k));
                            }
                        }

                        // 7) окончательный fallback
                        if (!s.has("kind")) {
                            s.put("kind", "Call");
                            s.put("semantics", "unknown");
                            ArrayNode a = s.has("assumptions") && s.get("assumptions").isArray()
                                    ? (ArrayNode) s.get("assumptions")
                                    : M.createArrayNode();
                            a.add("Could not infer statement kind; defaulted to Call");
                            s.set("assumptions", a);
                        }
                    }
                }
            }
            return M.writerWithDefaultPrettyPrinter().writeValueAsString(root);
        } catch (Exception e) {
            // В крайнем случае вернём как есть
            return rawJson;
        }
    }

    private static String guessKindFromFreeText(String text) {
        String s = text.trim().toUpperCase(java.util.Locale.ROOT);
        if (s.startsWith("SELECT")) return "Select";
        if (s.startsWith("INSERT")) return "Insert";
        if (s.startsWith("UPDATE")) return "Update";
        if (s.startsWith("DELETE")) return "Delete";
        if (s.startsWith("COMMIT")) return "Commit";
        if (s.startsWith("ROLLBACK")) return "Rollback";
        if (s.startsWith("CALL") || s.startsWith("EXEC")) return "Call";
        return null;
    }

    private static String canonicalKind(String s) {
        String x = s.trim().toLowerCase();
        switch (x) {
            case "assign": return "Assign";
            case "if": return "If";
            case "case": return "Case";
            case "while": return "While";
            case "for": return "For";
            case "call": return "Call";
            case "raise": return "Raise";
            case "select": return "Select";
            case "insert": return "Insert";
            case "update": return "Update";
            case "delete": return "Delete";
            case "cursoropen": return "CursorOpen";
            case "cursorfetch": return "CursorFetch";
            case "cursorclose": return "CursorClose";
            case "commit": return "Commit";
            case "rollback": return "Rollback";
            default: return s; // оставим, чтобы валидатор подсветил
        }
    }

    private static String guessKindFromSql(String sql) {
        String s = sql.trim().toUpperCase(Locale.ROOT);
        if (s.startsWith("SELECT")) return "Select";
        if (s.startsWith("INSERT")) return "Insert";
        if (s.startsWith("UPDATE")) return "Update";
        if (s.startsWith("DELETE")) return "Delete";
        return null;
    }

    private static String canonicalUnitType(String s) {
        String x = s.trim().toLowerCase();
        switch (x) {
            case "procedure": return "Procedure";
            case "function":  return "Function";
            case "package":   return "Package";
            default: return null;
        }
    }
}
