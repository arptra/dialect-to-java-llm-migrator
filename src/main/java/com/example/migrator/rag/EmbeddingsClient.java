package com.example.migrator.rag;
public interface EmbeddingsClient {
    double[] embed(String text) throws Exception;
    int dim();
}
