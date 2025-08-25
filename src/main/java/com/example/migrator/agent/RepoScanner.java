package com.example.migrator.agent;
import java.io.IOException; import java.nio.file.*; import java.nio.file.attribute.BasicFileAttributes; import java.util.*; import static java.nio.file.FileVisitResult.CONTINUE;
public final class RepoScanner {
    private RepoScanner(){}
    public static List<Path> scan(Path root, List<String> globs) throws IOException {
        var res = new ArrayList<Path>();
        var matchers = globs.stream().map(p -> FileSystems.getDefault().getPathMatcher("glob:" + p)).toList();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (matchers.stream().anyMatch(m -> m.matches(root.relativize(file)))) res.add(file);
                return CONTINUE;
            }
        });
        return res;
    }
}
