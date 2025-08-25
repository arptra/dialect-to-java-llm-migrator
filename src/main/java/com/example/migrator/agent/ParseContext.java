package com.example.migrator.agent;
import com.example.migrator.rag.RagRetriever; import java.util.List;
public record ParseContext(String dialectDoc, List<String> examples, RagRetriever retriever) {}
