package com.example.migrator.agent;
import java.nio.file.Path;
public record AgentConfig(Path repoRoot, Path outDir, Path dialectDoc, int maxParallel, int maxRetries,
                          String mode, String profile, String rebuildPolicy) {}
