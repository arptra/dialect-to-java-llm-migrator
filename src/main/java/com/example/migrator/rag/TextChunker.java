package com.example.migrator.rag;
import java.util.*; public final class TextChunker { private TextChunker(){} 
    public static List<String> split(String text, int chunkSize, int overlap){
        List<String> out=new ArrayList<>(); if(text==null||text.isBlank())return out;
        int n=text.length(),start=0; while(start<n){ int end=Math.min(n,start+chunkSize); out.add(text.substring(start,end)); if(end==n)break; start=Math.max(end-overlap, start+1);} return out;
    }
}
