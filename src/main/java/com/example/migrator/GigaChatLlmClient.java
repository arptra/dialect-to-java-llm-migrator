package com.example.migrator;

import chat.giga.client.GigaChatClient;
import chat.giga.client.auth.AuthClient;
import chat.giga.model.ModelName;
import chat.giga.model.completion.ChatMessage;
import chat.giga.model.completion.ChatMessageRole;
import chat.giga.model.completion.CompletionRequest;
import chat.giga.model.completion.CompletionResponse;
import chat.giga.client.auth.AuthClientBuilder.OAuthBuilder;
import chat.giga.model.Scope;

public class GigaChatLlmClient implements LlmClient {

    private final GigaChatClient client;
    private final String model;

    public GigaChatLlmClient() {
        // ENV-переменные:
        // GIGACHAT_AUTH_KEY — Authorization Key из кабинета
        // GIGACHAT_SCOPE   — GIGACHAT_API_PERS | GIGACHAT_API_B2B | GIGACHAT_API_CORP
        // GIGACHAT_MODEL   — имя модели из enum (например, GIGA_CHAT_MAX)
        // GIGACHAT_VERIFY_SSL=false — если нужен обход проверки сертификатов (не реком.)
        String authKey = System.getenv("GIGACHAT_AUTH_KEY");
        String clientId = System.getenv("GIGACHAT_CLIENT_ID");
        String scopeStr = System.getenv().getOrDefault("GIGACHAT_SCOPE", "GIGACHAT_API_PERS");
        Scope scope = Scope.valueOf(scopeStr);

        String modelStr = System.getenv().getOrDefault("GIGACHAT_MODEL", "GIGA_CHAT_MAX");
        this.model = ModelNameResolver.fromString(modelStr);

        boolean verifySsl = !"false".equalsIgnoreCase(System.getenv().getOrDefault("GIGACHAT_VERIFY_SSL", "true"));

        this.client = GigaChatClient.builder()
                .verifySslCerts(verifySsl)
                .authClient(AuthClient.builder()
                        .withOAuth(OAuthBuilder.builder()
                                .scope(scope)
                                .authKey(authKey)
                                .clientId(clientId)
                                .build())
                        .build())
                .build();
    }

    private static String mustGetEnv(String key) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) {
            throw new IllegalStateException("Missing required env var: " + key);
        }
        return v;
    }

    @Override
    public String complete(String prompt, String systemRole) {
        // Мы храним в prompt уже сформированный SYSTEM/USER текст.
        // Тем не менее добавим «настоящий» system-message с ролью:
        ChatMessage systemMsg = ChatMessage.builder()
                .role(ChatMessageRole.SYSTEM)
                .content("You are a " + (systemRole == null ? "helpful assistant" : systemRole) + ".")
                .build();

        ChatMessage userMsg = ChatMessage.builder()
                .role(ChatMessageRole.USER)
                .content(prompt)
                .build();

        CompletionRequest request = CompletionRequest.builder()
                .model(this.model)
                .message(systemMsg)
                .message(userMsg)
                // при необходимости можно добавить .temperature(), .top_p(), .max_tokens()
                .build();

        CompletionResponse resp = client.completions(request);
        // Возьмём первый choice
        if (resp == null || resp.choices() == null || resp.choices().isEmpty()) {
            throw new IllegalStateException("Empty response from GigaChat");
        }
        return resp.choices().get(0).message().content();
    }
}
