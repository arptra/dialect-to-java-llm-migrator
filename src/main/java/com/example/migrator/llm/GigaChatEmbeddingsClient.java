package com.example.migrator.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.cdimascio.dotenv.Dotenv;
import okhttp3.*;

import javax.net.ssl.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

/** GigaChat embeddings HTTP client (/api/v1/embeddings). */
public final class GigaChatEmbeddingsClient {
    private static final ObjectMapper M = new ObjectMapper();
    private final OkHttpClient http;
    private final String ngwUrl, apiUrl, authKey, scope, model;
    private String cachedToken; private Instant tokenExp = Instant.EPOCH;

    public GigaChatEmbeddingsClient() {
        Dotenv.configure().ignoreIfMissing().load();
        this.authKey = must("GIGACHAT_AUTH_KEY");
        this.scope = System.getenv().getOrDefault("GIGACHAT_SCOPE", "GIGACHAT_API_PERS");
        this.model = System.getenv().getOrDefault("GIGACHAT_EMBEDDINGS_MODEL", "Embeddings");
        this.ngwUrl = System.getenv().getOrDefault("GIGACHAT_NGW_URL", "https://ngw.devices.sberbank.ru:9443");
        this.apiUrl = System.getenv().getOrDefault("GIGACHAT_API_URL", "https://gigachat.devices.sberbank.ru");
        boolean verify = !"false".equalsIgnoreCase(System.getenv().getOrDefault("GIGACHAT_VERIFY_SSL", "true"));
        this.http = verify ? new OkHttpClient() : insecureClient();
    }

    public double[] embed(String text) throws Exception {
        String token = ensureToken();
        var body = M.createObjectNode(); body.put("model", model); body.put("input", text);
        Request req = new Request.Builder()
                .url(apiUrl + "/api/v1/embeddings")
                .header("Authorization", "Bearer " + token)
                .post(RequestBody.create(body.toString().getBytes(StandardCharsets.UTF_8), MediaType.parse("application/json")))
                .build();
        try (Response resp = http.newCall(req).execute()) {
            if (!resp.isSuccessful()) throw new IOException("Embeddings failed: " + resp.code() + " " + resp.message());
            String s = requireNonNull(resp.body()).string();
            JsonNode root = M.readTree(s);
            JsonNode data = root.get("data");
            if (data == null || !data.isArray() || data.size()==0) throw new IOException("Empty embeddings data");
            JsonNode emb = data.get(0).get("embedding");
            double[] v = new double[emb.size()];
            for (int i=0;i<emb.size();i++) v[i] = emb.get(i).asDouble();
            return v;
        }
    }

    private String ensureToken() throws Exception {
        if (Instant.now().isBefore(tokenExp.minusSeconds(30)) && cachedToken != null) return cachedToken;
        String rqUid = UUID.randomUUID().toString();
        Request req = new Request.Builder()
                .url(ngwUrl + "/api/v2/oauth")
                .header("Authorization", "Basic " + authKey)
                .header("RqUID", rqUid)
                .post(new FormBody.Builder().add("scope", scope).build())
                .build();
        try (Response resp = http.newCall(req).execute()) {
            if (!resp.isSuccessful()) throw new IOException("OAuth failed: " + resp.code() + " " + resp.message());
            String s = requireNonNull(resp.body()).string();
            JsonNode root = M.readTree(s);
            String token = root.has("access_token") ? root.get("access_token").asText() : null;
            int expires = root.has("expires_at") ? 300 : (root.has("expires_in") ? root.get("expires_in").asInt() : 300);
            if (token == null || token.isBlank()) throw new IOException("No access_token");
            this.cachedToken = token; this.tokenExp = Instant.now().plusSeconds(Math.max(60, expires-10));
            return token;
        }
    }

    private static OkHttpClient insecureClient() {
        try {
            TrustManager[] trustAll = new TrustManager[]{ new X509TrustManager() {
                public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) {}
                public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) {}
                public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[0]; }
            }};
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, trustAll, new SecureRandom());
            return new OkHttpClient.Builder()
                    .sslSocketFactory(ctx.getSocketFactory(), (X509TrustManager) trustAll[0])
                    .hostnameVerifier((h, s) -> true).build();
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    private static String must(String key) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) throw new IllegalStateException("Missing env: " + key);
        return v;
    }
}
