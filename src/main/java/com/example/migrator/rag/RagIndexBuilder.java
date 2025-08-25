package com.example.migrator.rag;

import java.io.IOException; import java.nio.file.*; import java.util.*; import java.util.stream.Collectors;

public final class RagIndexBuilder {
    private RagIndexBuilder(){}
    public static void build(Path docsDir, Path outIndex, EmbeddingsClient emb) throws Exception {
        VectorStore store = new VectorStore(emb.dim());
        List<Path> files = listDocs(docsDir);
        int id=0;
        for (Path p : files) {
            String text;
            try { text = DocIngestor.loadText(p); } catch (Exception e) { continue; }
            for (String ch : TextChunker.split(text, 1200, 200)) {
                double[] v = emb.embed(ch);
                store.add("doc-"+(id++), v, ch, p.toString());
            }
        }
        store.save(outIndex);
    }
    private static List<Path> listDocs(Path dir) throws IOException {
        if (!Files.exists(dir)) return List.of();
        try (var s = Files.walk(dir)) {
            return s.filter(p -> {
                String n = p.getFileName().toString().toLowerCase();
                return Files.isRegularFile(p) && (n.endsWith(".docx") || n.endsWith(".doc") || n.endsWith(".pdf") || n.endsWith(".md") || n.endsWith(".txt"));
            }).collect(Collectors.toList());
        }
    }
}
