package com.example.migrator.cli;

import com.example.migrator.agent.AgentConfig;
import com.example.migrator.agent.AgentRunner;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class Cli {
    public static void main(String[] args) throws Exception {
        Map<String,String> a = parseArgs(args);
        if (a.containsKey("help")) {
            System.out.println("Usage: --mode=ir|java|ir+java --repoRoot=PATH --out=PATH --doc=PATH --parallel=N --retries=N --rebuild=never|if-stale|always --profile=jdbc|spring");
            return;
        }
        Path repo = Path.of(a.getOrDefault("repoRoot", "./samples/src"));
        Path out  = Path.of(a.getOrDefault("out", "./out"));
        Path doc  = Path.of(a.getOrDefault("doc", "./docs/language_spec_example.doc_hint.txt"));
        int par   = Integer.parseInt(a.getOrDefault("parallel", "4"));
        int retry = Integer.parseInt(a.getOrDefault("retries", "2"));
        String mode = a.getOrDefault("mode", "ir+java");
        String profile = a.getOrDefault("profile", "jdbc");
        String rebuild = a.getOrDefault("rebuild", "if-stale");
        var cfg = new AgentConfig(repo, out, doc, par, retry, mode, profile, rebuild);
        new AgentRunner(cfg).run();
    }
    private static Map<String,String> parseArgs(String[] args) {
        Map<String,String> m = new HashMap<>();
        for (String s : args) if (s.startsWith("--") && s.contains("=")) { int i=s.indexOf('='); m.put(s.substring(2,i), s.substring(i+1)); }
        return m;
    }
}
