package com.example.migrator.rag;

import java.nio.file.*; import java.util.*; import java.util.stream.Collectors;

public final class RagRetriever {
    private final EmbeddingsClient embedder; private final VectorStore store;
    private RagRetriever(EmbeddingsClient e, VectorStore s){ this.embedder=e; this.store=s; }
    public static RagRetriever loadOrBuild(Path docsDir, Path outIndex, EmbeddingsClient embedder) throws Exception {
        VectorStore store; if (Files.exists(outIndex)) store = VectorStore.load(outIndex);
        else { RagIndexBuilder.build(docsDir, outIndex, embedder); store = VectorStore.load(outIndex); }
        return new RagRetriever(embedder, store);
    }
    public List<String> topKContexts(String query, int k) throws Exception {
        return store.topK(query, embedder, k).stream().map(r -> "Source: "+r.source+"\n"+r.text).collect(Collectors.toList());
    }
}
