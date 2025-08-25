package com.example.migrator.agent;
import java.nio.file.Path; import java.util.concurrent.atomic.AtomicInteger;
public final class Metrics {
    private static final AtomicInteger OK=new AtomicInteger(), FAIL=new AtomicInteger();
    private Metrics(){}
    public static void ok(Path p){ OK.incrementAndGet(); System.out.println("[OK] "+p); }
    public static void fail(Path p, Throwable t){ FAIL.incrementAndGet(); System.err.println("[FAIL] "+p+" :: "+(t.getMessage()==null?t:t.getMessage())); }
    public static String summary(){ return "ok="+OK.get()+", fail="+FAIL.get(); }
}
