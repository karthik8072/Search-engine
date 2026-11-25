package searchEnginecom.example.demo;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

@Service
public class Crawler {

    private static final int MAX_DEPTH = 2;

    public Set<String> crawl(String seedUrl) {
        Set<String> visitedUrls = new HashSet<>();
        crawlRecursive(seedUrl, 1, visitedUrls);
        return visitedUrls;
    }

    private void crawlRecursive(String url, int depth, Set<String> visitedUrls) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return;
        }
        if (depth > MAX_DEPTH || visitedUrls.contains(url)) {
            return;
        }

        System.out.println("Crawling (depth " + depth + "): " + url);
        visitedUrls.add(url);

        Document doc = retrieveHTML(url);
        if (doc != null) {
            System.out.println("Page Title: " + doc.title());
            Elements links = doc.select("a[href]");
            for (Element link : links) {
                String nextUrl = link.absUrl("href");
                if (!nextUrl.isEmpty() && !visitedUrls.contains(nextUrl)) {
                    crawlRecursive(nextUrl, depth + 1, visitedUrls);
                }
            }
        }
    }

    public Document retrieveHTML(String url) {
        try {
            return Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (compatible; LearningCrawler/1.0)")
                    .get();
        } catch (IOException e) {
            System.err.println("Failed to fetch: " + url);
            return null;
        }
    }
}