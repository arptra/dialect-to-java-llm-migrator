package com.example.migrator.rag;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException; import java.nio.file.*; import java.util.*; import static java.util.Comparator.comparingDouble;

public final class VectorStore {
    private static final ObjectMapper M = new ObjectMapper();
    public static final class Record { public final String id,text,source; public final double[] vec;
        public Record(String id,double[]vec,String text,String source){this.id=id;this.vec=vec;this.text=text;this.source=source;}}
    private final List<Record> items=new ArrayList<>(); private final int dim;
    public VectorStore(int dim){this.dim=dim;}
    public void add(String id,double[] v,String text,String source){ if(v.length!=dim) throw new IllegalArgumentException("Wrong dim"); items.add(new Record(id,v,text,source)); }
    public List<Record> topK(String query, com.example.migrator.rag.EmbeddingsClient emb, int k) throws Exception {
        double[] q=emb.embed(query);
        PriorityQueue<Record> pq=new PriorityQueue<>(comparingDouble(r->sim(q,r.vec)));
        for(Record r:items){ pq.offer(r); if(pq.size()>k)pq.poll(); }
        List<Record> out=new ArrayList<>(pq); out.sort((a,b)->Double.compare(sim(q,b.vec), sim(q,a.vec))); return out;
    }
    private static double sim(double[]a,double[]b){ double s=0; for(int i=0;i<Math.min(a.length,b.length);i++) s+=a[i]*b[i]; return s; }
    public void save(Path path) throws IOException {
        ObjectNode root=M.createObjectNode(); root.put("dim",dim); ArrayNode arr=root.putArray("items");
        for(Record r:items){ ObjectNode o=arr.addObject(); o.put("id",r.id); o.put("text",r.text); o.put("source",r.source); ArrayNode v=o.putArray("vec"); for(double x:r.vec)v.add(x); }
        Files.createDirectories(path.getParent()); M.writerWithDefaultPrettyPrinter().writeValue(path.toFile(), root);
    }
    public static VectorStore load(Path path) throws IOException {
        var root=M.readTree(path.toFile()); int dim=root.get("dim").asInt(); VectorStore vs=new VectorStore(dim);
        for(var it: root.withArray("items")){ String id=it.get("id").asText(); String text=it.get("text").asText(); String source=it.get("source").asText();
            var vec=it.withArray("vec"); double[] v=new double[vec.size()]; for(int i=0;i<vec.size();i++) v[i]=vec.get(i).asDouble(); vs.add(id,v,text,source); }
        return vs;
    }
}
