package com.example.migrator.rag;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.*; import java.nio.file.*;

public final class DocIngestor {
    private DocIngestor(){}
    public static String loadText(Path path) throws IOException {
        String name = path.getFileName().toString().toLowerCase();
        if (name.endsWith(".docx")) return fromDocx(path);
        if (name.endsWith(".doc"))  return fromDoc(path);
        if (name.endsWith(".pdf"))  return fromPdf(path);
        if (name.endsWith(".md") || name.endsWith(".txt")) return Files.readString(path);
        return Files.readString(path);
    }
    private static String fromDocx(Path p) throws IOException {
        try (InputStream is = Files.newInputStream(p);
             XWPFDocument doc = new XWPFDocument(is);
             XWPFWordExtractor ex = new XWPFWordExtractor(doc)) { return ex.getText(); }
    }
    private static String fromDoc(Path p) throws IOException {
        try (InputStream is = Files.newInputStream(p);
             HWPFDocument doc = new HWPFDocument(is);
             WordExtractor ex = new WordExtractor(doc)) { return ex.getText(); }
    }
    private static String fromPdf(Path p) throws IOException {
        try (PDDocument pd = PDDocument.load(p.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper(); return stripper.getText(pd);
        }
    }
}
