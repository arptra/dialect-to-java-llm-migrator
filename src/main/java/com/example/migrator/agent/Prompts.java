package com.example.migrator.agent;
public final class Prompts {
    private Prompts(){}
    public static String parsePrompt(String doc, String examples, String rag, String code) {
        return """
SYSTEM:
Ты — строгий компилятор. Верни ТОЛЬКО валидный JSON IR по схеме (statements.kind строго из списка).
Если семантика неясна — semantics:"unknown" и assumptions:[...].

USER:
Документация/контекст:
<<<DOC
%s

[RAG CONTEXT]
%s
DOC

Примеры IR:
<<<EXAMPLES
%s
EXAMPLES

Код диалекта:
<<<SRC
%s
SRC
""".formatted(doc, rag, examples, code);
    }
    public static String repairPrompt(String invalidIr, String errors) {
        return """
SYSTEM:
Ты — валидатор/ремедиатор IR. Исправь JSON так, чтобы он соответствовал схеме.
Сохрани порядок statements и семантику. Верни ТОЛЬКО JSON.

USER:
JSON:
%s

Ошибки валидации:
%s
""".formatted(invalidIr, errors);
    }
    public static String generateJavaPrompt(String ir, String profile) {
        return """
SYSTEM:
Ты — генератор Java. На входе валидный IR и профиль генерации.
Верни бандл файлов:
---FILE: path/File1.java
<code>
---FILE: path/File2.java
<code>

USER:
IR:
<<<IR
%s
IR

Профиль:
%s
""".formatted(ir, profile);
    }
    public static String reviewPrompt(String codeOrDiff, String logs) {
        return """
SYSTEM:
Ты — ревьюер. На входе Java-код/дифф и логи сборки. Верни минимальный unified diff patch.

USER:
CODE/DIFF:
%s

LOGS:
%s
""".formatted(codeOrDiff, logs);
    }
}
