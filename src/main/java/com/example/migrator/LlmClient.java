package com.example.migrator;

import java.util.Optional;

/**
 * Простой интерфейс клиента LLM. Реализацию подключите к вашему API (OpenAI, GigaChat и т.п.).
 */
public interface LlmClient {
    String complete(String prompt, String systemRole);

    static LlmClient defaultClient() {
        // Был заглушечный EnvEchoClient — теперь реальный GigaChat
        return new GigaChatLlmClient();
    }

    class EnvEchoClient implements LlmClient {
        @Override
        public String complete(String prompt, String systemRole) {
            // Заглушка. Верните здесь реальный вызов API.
            // Чтобы демонстрация не падала, возвращаем sample артефакты из переменных окружения.
            String stub = System.getenv().getOrDefault(
                systemRole.equals("compiler") ? "STUB_IR" : "STUB_JAVA_FILES",
                "{}"
            );
            return stub;
        }
    }
}
