package com.example.migrator.rag;
import java.nio.charset.StandardCharsets; import java.util.Locale;
public final class LocalMiniEmbedder implements EmbeddingsClient {
    private static final int DIM = 512;
    @Override public double[] embed(String text) {
        double[] v = new double[DIM];
        if (text == null) return v;
        String[] toks = text.toLowerCase(Locale.ROOT).replaceAll("[^a-zа-я0-9_]+"," ").trim().split("\\s+");
        for (String t : toks) {
            int h = Math.abs(murmur32(t.getBytes(StandardCharsets.UTF_8)));
            v[h % DIM] += 1.0;
        }
        double norm=0; for (double x:v) norm+=x*x; norm=Math.sqrt(Math.max(1e-9,norm));
        for (int i=0;i<v.length;i++) v[i]/=norm;
        return v;
    }
    @Override public int dim(){ return DIM; }
    private static int murmur32(byte[] data){ int h=0x9747b28c,len=data.length,i=0; while(len>=4){ int k=(data[i]&0xff)|((data[i+1]&0xff)<<8)|((data[i+2]&0xff)<<16)|((data[i+3]&0xff)<<24); k*=0xcc9e2d51; k=(k<<15)|(k>>>17); k*=0x1b873593; h^=k; h=(h<<13)|(h>>>19); h=h*5+0xe6546b64; i+=4; len-=4;} int k1=0; switch(len){case 3:k1^=(data[i+2]&0xff)<<16; case 2:k1^=(data[i+1]&0xff)<<8; case 1:k1^=(data[i]&0xff); k1*=0xcc9e2d51; k1=(k1<<15)|(k1>>>17); k1*=0x1b873593; h^=k1;} h^=data.length; h^=(h>>>16); h*=0x85ebca6b; h^=(h>>>13); h*=0xc2b2ae35; h^=(h>>>16); return h; }
}
