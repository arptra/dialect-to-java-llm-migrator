package com.example.migrator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Разбирает формат:
 * ---FILE: path
 * <content>
 * ---FILE: next/path
 * <content>
 */
public class CodeBundle {
    public static void writeFilesFromBundle(String bundle, Path root) throws IOException {
        List<String> lines = List.of(bundle.split("\\R"));
        List<FilePart> parts = new ArrayList<>();

        String currentPath = null;
        StringBuilder current = new StringBuilder();
        for (String l : lines) {
            if (l.startsWith("---FILE: ")) {
                if (currentPath != null) {
                    parts.add(new FilePart(currentPath, current.toString()));
                }
                currentPath = l.substring(9).trim();
                current = new StringBuilder();
            } else {
                current.append(l).append(System.lineSeparator());
            }
        }
        if (currentPath != null) {
            parts.add(new FilePart(currentPath, current.toString()));
        }

        for (FilePart p : parts) {
            Path out = root.resolve(p.path);
            Files.createDirectories(out.getParent());
            Files.writeString(out, p.content);
        }
    }

    record FilePart(String path, String content) {}
}
