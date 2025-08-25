package com.example.migrator.review;

import java.io.IOException; import java.nio.file.*; import java.util.*; import java.util.regex.*;

public final class UnifiedDiffApplier {
    private UnifiedDiffApplier(){}
    public static void apply(Path root, String patch) throws IOException {
        List<String> lines = Arrays.asList(patch.split("\r?\n"));
        int i = 0; Path currentFile = null; List<String> fileLines = null;
        while (i < lines.size()) {
            String l = lines.get(i);
            if (l.startsWith("--- ")) { i++; continue; }
            if (l.startsWith("+++ ")) {
                String path = l.substring(4).trim();
                if (path.startsWith("b/") || path.startsWith("a/")) path = path.substring(2);
                currentFile = root.resolve(path);
                if (!Files.exists(currentFile)) throw new IOException("Patch file not found: " + currentFile);
                fileLines = Files.readAllLines(currentFile);
                i++; continue;
            }
            if (l.startsWith("@@")) {
                Matcher m = Pattern.compile("@@ -\\d+(?:,\\d+)? \\+(\\d+)(?:,(\\d+))? @@.*").matcher(l);
                if (!m.matches()) { i++; continue; }
                int newLine = Integer.parseInt(m.group(1)) - 1;
                i++;
                List<String> newContent = new ArrayList<>(fileLines.subList(0, Math.min(newLine, fileLines.size())));
                while (i < lines.size() && !lines.get(i).startsWith("@@") && !lines.get(i).startsWith("--- ") && !lines.get(i).startsWith("+++ ")) {
                    String hl = lines.get(i);
                    if (hl.startsWith("+")) newContent.add(hl.substring(1));
                    else if (hl.startsWith("-")) { /* remove */ }
                    else newContent.add(hl.startsWith(" ") ? hl.substring(1) : hl);
                    i++;
                }
                fileLines = newContent;
                continue;
            }
            i++;
        }
        if (currentFile != null && fileLines != null) { Files.createDirectories(currentFile.getParent()); Files.write(currentFile, fileLines); }
    }
}
