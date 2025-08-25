package com.example.migrator.core;
public final class Sanitizer {
    private Sanitizer(){}
    public static String jsonOnly(String raw) {
        if (raw == null) return "{}";
        String s = raw.trim();
        int a = s.indexOf('{'); int b = s.lastIndexOf('}');
        return (a >= 0 && b > a) ? s.substring(a, b+1) : s;
    }
}
