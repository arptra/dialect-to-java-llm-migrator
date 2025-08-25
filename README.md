# Dialect → IR → Java (GigaChat) — Agent + RAG + Cache + Auto-Review + Tests

## .env пример
```
GIGACHAT_AUTH_KEY=Basic_xxx
GIGACHAT_SCOPE=GIGACHAT_API_PERS
GIGACHAT_MODEL=GigaChat-Max
GIGACHAT_VERIFY_SSL=false

# Для RAG на эмбеддингах GigaChat (опционально)
EMBEDDER=gigachat
GIGACHAT_EMBEDDINGS_MODEL=Embeddings
```

## Запуск
```
./gradlew clean build
./gradlew run --args="--mode=ir+java --repoRoot=./samples/src --out=./out --parallel=4 --rebuild=if-stale --profile=jdbc"
```
Смотри код и комментарии в пакетах `agent`, `llm`, `core`, `rag`, `review`, `gen`.
