package com.example.migrator.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.example.migrator.util.Hashing;

import java.io.IOException;
import java.nio.file.*;

import java.time.Instant;

public final class IrCache {
    private static final ObjectMapper M = new ObjectMapper();
    private IrCache(){}

    public enum RebuildPolicy { NEVER, IF_STALE, ALWAYS }
    public static RebuildPolicy parsePolicy(String s) {
        if (s == null) return RebuildPolicy.IF_STALE;
        return switch (s.toLowerCase()) {
            case "never" -> RebuildPolicy.NEVER;
            case "always" -> RebuildPolicy.ALWAYS;
            default -> RebuildPolicy.IF_STALE;
        };
    }

    public record Check(String irJson, boolean reuse) {}

    public static Check checkOrLoad(Path irPath, String sourceText, String parserVersion,
                                    String promptVersion, String ragIndexHash,
                                    RebuildPolicy policy) {
        try {
            if (!Files.exists(irPath)) return new Check(null, false);
            String ir = Files.readString(irPath);
            if (policy == RebuildPolicy.ALWAYS) return new Check(ir, false);
            JsonNode root = M.readTree(ir);
            JsonNode meta = root.get("meta");
            if (meta == null || meta.isNull()) return new Check(ir, policy == RebuildPolicy.NEVER);
            String srcHash = meta.path("sourceHash").asText("");
            String curSrc = Hashing.sha256(sourceText);
            String pv = meta.path("parserVersion").asText("");
            String pr = meta.path("promptVersion").asText("");
            String rag = meta.path("ragIndexHash").asText("");
            boolean same = srcHash.equals(curSrc) && pv.equals(parserVersion) && pr.equals(promptVersion) && rag.equals(ragIndexHash);
            if (policy == RebuildPolicy.NEVER) return new Check(ir, true);
            return new Check(ir, same);
        } catch (Exception e) { return new Check(null, false); }
    }

    public static String withMeta(String irJson, Path sourcePath, String sourceText,
                                  String parserVersion, String promptVersion, String ragIndexHash) throws IOException {
        try {
            var root = (ObjectNode) M.readTree(irJson);
            ObjectNode meta = root.has("meta") && root.get("meta").isObject() ? (ObjectNode) root.get("meta") : M.createObjectNode();
            meta.put("sourcePath", sourcePath.toString());
            meta.put("sourceHash", Hashing.sha256(sourceText));
            meta.put("parserVersion", parserVersion);
            meta.put("promptVersion", promptVersion);
            meta.put("ragIndexHash", ragIndexHash);
            meta.put("generatedAt", Instant.now().toString());
            root.set("meta", meta);
            if (!root.has("irVersion")) root.put("irVersion", "1.0");
            return M.writerWithDefaultPrettyPrinter().writeValueAsString(root);
        } catch (Exception ex) { throw new IOException("Failed to write meta", ex); }
    }
}
