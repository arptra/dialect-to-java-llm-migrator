package com.example.migrator;
import chat.giga.model.ModelName;

public class ModelNameResolver extends ModelName {

    private ModelNameResolver() {
        // utility class — не создаём экземпляры
    }

    /**
     * Возвращает имя модели по строке (без учёта регистра).
     * Если не найдено — возвращает GIGA_CHAT_MAX.
     */
    public static String fromString(String name) {
        if (name == null) {
            return GIGA_CHAT_MAX; // дефолт
        }
        switch (name.trim().toLowerCase()) {
            case "gigachat": return GIGA_CHAT;
            case "gigachat-2": return GIGA_CHAT_2;
            case "gigachat-pro": return GIGA_CHAT_PRO;
            case "gigachat-2-pro": return GIGA_CHAT_PRO_2;
            case "gigachat-max": return GIGA_CHAT_MAX;
            case "gigachat-2-max": return GIGA_CHAT_MAX_2;
            case "embeddings": return EMBEDDINGS;
            case "embeddingsgigar": return EMBEDDINGS_GIGA_R;
            default:
                return GIGA_CHAT_MAX;
        }
    }
}
