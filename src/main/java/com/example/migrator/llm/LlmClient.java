package com.example.migrator.llm;
public interface LlmClient {
    String complete(String prompt, String systemRole) throws Exception;
}
