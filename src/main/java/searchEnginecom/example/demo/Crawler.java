package com.example.demo;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import java.io.IOException;

public class Crawler {
    public static void main(String[] args) {
        String url1 = "https://en.wikipedia.org/wiki/GitHub";
        Document doc = retrieveHTML(url1);
        if (doc != null) {
            System.out.println("retrieve completed");
        }
    }
    public static Document retrieveHTML(String url) {
        try {
            Document doc = Jsoup.connect(url).get();
            System.out.println(doc.html());
            return doc;
        } catch (IOException e) {
            System.err.println("failed " + url);
            e.printStackTrace();
        }
        return null;
    }
}