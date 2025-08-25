package com.example.migrator.agent;

import com.example.migrator.rag.*;
import com.example.migrator.util.Hashing;
import java.nio.file.*; import java.util.*;

public final class ContextBuilder {
    private ContextBuilder(){}

    public static ParseContext build(Path dialectDoc, Path outDir) throws Exception {
        String doc = Files.exists(dialectDoc) ? Files.readString(dialectDoc) : "";
        Path projectRoot = Path.of(System.getProperty("user.dir"));
        Path docsDir = projectRoot.resolve("docs");
        Path indexPath = outDir.resolve("rag/index.json");
        Files.createDirectories(indexPath.getParent());

        EmbeddingsClient embedder = chooseEmbedder();
        RagRetriever retriever = RagRetriever.loadOrBuild(docsDir, indexPath, embedder);

        List<String> examples = IrExamplesLoader.loadRecentValid(outDir, 10);
        String ragHash = ragIndexHash(indexPath);
        return new ParseContext(doc + "\n[RAG_INDEX_HASH]=" + ragHash, examples, retriever);
    }

    private static String ragIndexHash(Path idx) throws Exception {
        if (!Files.exists(idx)) return "sha256:0";
        return Hashing.sha256(Files.readString(idx));
    }

    private static EmbeddingsClient chooseEmbedder() {
        String which = Optional.ofNullable(System.getenv("EMBEDDER")).orElse("local").toLowerCase(Locale.ROOT);
        if (which.equals("gigachat")) {
            return new EmbeddingsClient() {
                final com.example.migrator.llm.GigaChatEmbeddingsClient client = new com.example.migrator.llm.GigaChatEmbeddingsClient();
                int dim = 1024;
                @Override public double[] embed(String text) throws Exception { double[] v = client.embed(text); dim = v.length; return v; }
                @Override public int dim() { return dim; }
            };
        }
        return new LocalMiniEmbedder();
    }

    static final class IrExamplesLoader {
        static List<String> loadRecentValid(Path outDir, int limit) throws Exception {
            if (!Files.exists(outDir)) return List.of();
            try (var s = Files.walk(outDir)) {
                return s.filter(p -> p.toString().endsWith(".ir.json"))
                        .limit(limit).map(p -> {
                            try { return Files.readString(p); } catch (Exception e) { return ""; }
                        }).filter(x -> !x.isBlank()).toList();
            }
        }
    }
}
