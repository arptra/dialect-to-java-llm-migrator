package com.example.migrator.review;

import javax.tools.*; import java.io.IOException; import java.nio.file.*; import java.util.*; import java.util.stream.Collectors;

public final class CompileRunner {
    private CompileRunner(){}
    public static String compileDir(Path srcDir, List<String> classpath) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) return "No system Java compiler (JDK required)";
        List<Path> files; try (var s = Files.walk(srcDir)) { files = s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList()); }
        if (files.isEmpty()) return "No Java files to compile";
        List<String> opts = new ArrayList<>();
        if (classpath != null && !classpath.isEmpty()) {
            opts.add("-classpath"); opts.add(String.join(System.getProperty("path.separator"), classpath));
        }
        opts.add("-d"); opts.add(srcDir.resolve("bin").toString());
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        StandardJavaFileManager fm = compiler.getStandardFileManager(diagnostics, null, null);
        Iterable<? extends JavaFileObject> units = fm.getJavaFileObjectsFromFiles(files.stream().map(Path::toFile).collect(Collectors.toList()));
        Boolean ok = compiler.getTask(null, fm, diagnostics, opts, null, units).call();
        fm.close();
        StringBuilder sb = new StringBuilder(); sb.append("OK=").append(ok).append("\n");
        for (Diagnostic<?> d : diagnostics.getDiagnostics()) {
            sb.append(d.getKind()).append(" ").append(d.getSource()).append(":").append(d.getLineNumber()).append(": ").append(d.getMessage(null)).append("\n");
        }
        return sb.toString();
    }
}
