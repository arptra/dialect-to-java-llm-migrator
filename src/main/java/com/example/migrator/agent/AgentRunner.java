package com.example.migrator.agent;

import com.example.migrator.core.IrNormalizer;
import com.example.migrator.core.Sanitizer;
import com.example.migrator.core.Validator;
import com.example.migrator.core.IrCache;
import com.example.migrator.llm.GigaChatHttpClient;
import com.example.migrator.llm.LlmClient;
import com.example.migrator.gen.CodeBundle;
import com.example.migrator.gen.TestGenerator;
import com.example.migrator.review.CompileRunner;
import com.example.migrator.review.UnifiedDiffApplier;

import java.nio.file.*;
import java.util.List;
import java.util.concurrent.*;

public class AgentRunner {
    private final AgentConfig cfg;
    private final LlmClient llm;
    public AgentRunner(AgentConfig cfg) { this.cfg = cfg; this.llm = new GigaChatHttpClient(); }

    public void run() throws Exception {
        Files.createDirectories(cfg.outDir());
        var ctx = ContextBuilder.build(cfg.dialectDoc(), cfg.outDir());
        List<Path> files = RepoScanner.scan(cfg.repoRoot(), List.of("**/*.dialect", "**/*.pls", "**/*.pkg", "**/*.sql"));

        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, cfg.maxParallel()));
        try {
            for (Path f : files) pool.submit(() -> processOne(f, ctx));
            pool.shutdown();
            pool.awaitTermination(7, TimeUnit.DAYS);
        } finally { pool.shutdownNow(); }
        System.out.println("Done. " + Metrics.summary());
    }

    private void processOne(Path srcFile, ParseContext ctx) {
        try {
            String code = Files.readString(srcFile);
            Path irOut = cfg.outDir().resolve("ir").resolve(cfg.repoRoot().relativize(srcFile).toString() + ".ir.json");
            Files.createDirectories(irOut.getParent());
            String parserVersion = "agent-1.1";
            String promptVersion = "parse_v1";
            String ragHash = "unknown";
            String docCtx = ctx.dialectDoc();
            int iHash = docCtx.indexOf("[RAG_INDEX_HASH]=");
            if (iHash >= 0) { ragHash = docCtx.substring(iHash + 16).split("\n")[0].trim(); }
            var policy = IrCache.parsePolicy(cfg.rebuildPolicy());
            var cacheCheck = IrCache.checkOrLoad(irOut, code, parserVersion, promptVersion, ragHash, policy);
            String ir;

            if (cacheCheck.reuse() && cacheCheck.irJson() != null) {
                ir = cacheCheck.irJson();
            } else {
                List<String> rag = ctx.retriever().topKContexts(code, 6);
                String ragBlock = String.join("\n\n---RAG---\n\n", rag);
                String parse = Prompts.parsePrompt(ctx.dialectDoc(), String.join("\n---\n", ctx.examples()), ragBlock, code);
                ir = Sanitizer.jsonOnly(llm.complete(parse, "compiler"));
                ir = IrNormalizer.normalize(ir);
                try {
                    Validator.validateOrThrow(ir);
                } catch (org.everit.json.schema.ValidationException vex) {
                    String msg = Validator.explain(vex);
                    String repair = Prompts.repairPrompt(ir, msg);
                    ir = Sanitizer.jsonOnly(llm.complete(repair, "remediator"));
                    ir = IrNormalizer.normalize(ir);
                    Validator.validateOrThrow(ir);
                }
                ir = IrCache.withMeta(ir, srcFile, code, parserVersion, promptVersion, ragHash);
                Files.writeString(irOut, ir);
            }

            if ("ir".equalsIgnoreCase(cfg.mode())) { Metrics.ok(srcFile); return; }

            String genPrompt = Prompts.generateJavaPrompt(ir, cfg.profile());
            String bundle = llm.complete(genPrompt, "generator");
            Path javaRoot = cfg.outDir().resolve("java");
            CodeBundle.writeFilesFromBundle(bundle, javaRoot);

            Path testRoot = cfg.outDir().resolve("java-tests");
            TestGenerator.generateSqlArgChecks(irOut, testRoot);

            String logs = CompileRunner.compileDir(javaRoot, java.util.List.of());
            if (!logs.startsWith("OK=true")) {
                String patchPrompt = Prompts.reviewPrompt(bundle, logs);
                String patch = llm.complete(patchPrompt, "reviewer");
                try { UnifiedDiffApplier.apply(javaRoot, patch); } catch (Exception ignored) {}
                logs = CompileRunner.compileDir(javaRoot, java.util.List.of());
            }

            Metrics.ok(srcFile);
        } catch (Exception ex) {
            Metrics.fail(srcFile, ex);
        }
    }
}
