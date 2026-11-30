package searchEnginecom.example.demo;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import searchEnginecom.example.demo.model.CrawledDoc;
import searchEnginecom.example.demo.parser.DataParser;
import searchEnginecom.example.demo.repo.CrawledDocRepo;

@Service
public class Crawler {
    private static final int MAX_DEPTH = 2;
    private static final int MAX_NEW_PAGES = 50;
    private static final Path STORAGE_FILE = Paths.get("data", "crawled-url.txt");
    private static final List<String> KEYWORDS = List.of(
            "search", "engine", "java", "index", "rank", "crawl", "blog", "tutorial", "guide"
    );

    private final DataParser dataParser;
    private final CrawledDocRepo crawledDocRepo;

    public Crawler(DataParser dataParser, CrawledDocRepo crawledDocRepo) {
        this.dataParser = dataParser;
        this.crawledDocRepo = crawledDocRepo;
    }

    private record CrawlTask(String url, int depth, int priority) {}

    public Set<String> loadKnownUrls() {
        Set<String> known = new LinkedHashSet<>();

        for (CrawledDoc doc : crawledDocRepo.findAll()) {
            String cleaned = normalizeUrl(doc.getUrl());
            if (isValidHttpUrl(cleaned)) {
                known.add(cleaned);
            }
        }

        if (Files.exists(STORAGE_FILE)) {
            try {
                for (String line : Files.readAllLines(STORAGE_FILE, StandardCharsets.UTF_8)) {
                    String cleaned = normalizeUrl(line);
                    if (isValidHttpUrl(cleaned)) {
                        known.add(cleaned);
                    }
                }
            } catch (IOException e) {
                System.err.println("failed to load the stored url:-" + e.getMessage());
            }
        }
        return known;
    }

    public void saveStoredUrls(Collection<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return;
        }
        try {
            if (STORAGE_FILE.getParent() != null) {
                Files.createDirectories(STORAGE_FILE.getParent());
            }

            Set<String> existing = new LinkedHashSet<>();
            if (Files.exists(STORAGE_FILE)) {
                for (String line : Files.readAllLines(STORAGE_FILE, StandardCharsets.UTF_8)) {
                    String cleaned = normalizeUrl(line);
                    if (isValidHttpUrl(cleaned)) {
                        existing.add(cleaned);
                    }
                }
            }

            List<String> toAppend = new ArrayList<>();
            for (String url : urls) {
                String cleaned = normalizeUrl(url);
                if (isValidHttpUrl(cleaned) && existing.add(cleaned)) {
                    toAppend.add(cleaned);
                }
            }

            if (!toAppend.isEmpty()) {
                Files.write(
                        STORAGE_FILE,
                        toAppend,
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND
                );
            }
        } catch (IOException e) {
            System.err.println("failed to save urls:-" + e.getMessage());
        }
    }

    public Set<String> crawl(String seedUrl, Set<String> alreadyStoredUrls) {
        Set<String> newlyCrawled = new LinkedHashSet<>();
        String normalizedSeed = normalizeUrl(seedUrl);
        if (!isValidHttpUrl(normalizedSeed)) {
            return newlyCrawled;
        }
        if (alreadyStoredUrls != null && alreadyStoredUrls.contains(normalizedSeed)) {
            System.out.println("Seed URL already stored. Skipping crawl: " + normalizedSeed);
            return newlyCrawled;
        }

        String seedHost = extractHost(normalizedSeed);
        PriorityQueue<CrawlTask> frontier = new PriorityQueue<>(
                Comparator.comparingInt(CrawlTask::priority).reversed()
                        .thenComparingInt(CrawlTask::depth)
        );
        Set<String> seenUrls = new HashSet<>();
        if (alreadyStoredUrls != null) {
            for (String stored : alreadyStoredUrls) {
                String cleaned = normalizeUrl(stored);
                if (isValidHttpUrl(cleaned)) {
                    seenUrls.add(cleaned);
                }
            }
        }
        frontier.add(new CrawlTask(normalizedSeed, 1, 100));
        seenUrls.add(normalizedSeed);

        while (!frontier.isEmpty() && newlyCrawled.size() < MAX_NEW_PAGES) {
            CrawlTask current = frontier.poll();
            if (current.depth() > MAX_DEPTH) {
                continue;
            }
            System.out.println("Crawling (depth " + current.depth() + ", priority " + current.priority() + "): " + current.url());
            Document doc = retrieveHTML(current.url());
            if (doc == null) {
                continue;
            }

            DataParser.ParsedPage parsed = dataParser.parse(current.url(), doc);
            if (parsed != null) {
                String normalizedDocUrl = normalizeUrl(parsed.url());
                if (isValidHttpUrl(normalizedDocUrl) && !crawledDocRepo.existsByUrl(normalizedDocUrl)) {
                    CrawledDoc entity = new CrawledDoc(
                            normalizedDocUrl,
                            parsed.host(),
                            parsed.title(),
                            parsed.h1(),
                            parsed.metaDescription(),
                            parsed.bodyText(),
                            parsed.wordCount(),
                            current.depth(),
                            parsed.contentHash(),
                            Instant.now()
                    );
                    try {
                        crawledDocRepo.save(entity);
                    } catch (DataIntegrityViolationException ex) {
                        System.out.println("Duplicate URL skipped by DB constraint: " + normalizedDocUrl);
                    }
                }
            }

            System.out.println("page title:" + (parsed != null ? parsed.title() : doc.title()));
            newlyCrawled.add(current.url());

            if (current.depth() == MAX_DEPTH) {
                continue;
            }

            Elements links = doc.select("a[href]");
            for (Element link : links) {
                String nextUrl = normalizeUrl(link.absUrl("href"));
                if (!isValidHttpUrl(nextUrl) || seenUrls.contains(nextUrl)) {
                    continue;
                }
                int nextDepth = current.depth() + 1;
                int priority = scoreLink(nextUrl, link.text(), nextDepth, seedHost);

                seenUrls.add(nextUrl);
                frontier.add(new CrawlTask(nextUrl, nextDepth, priority));
            }
        }
        return newlyCrawled;
    }

    private int scoreLink(String url, String anchorText, int depth, String seedHost) {
        int score = 0;
        String lowerUrl = url.toLowerCase(Locale.ROOT);
        String lowerAnchor = anchorText == null ? "" : anchorText.toLowerCase(Locale.ROOT);
        String targetHost = extractHost(url);
        if (seedHost != null && targetHost != null && seedHost.equalsIgnoreCase(targetHost)) {
            score += 40;
        }
        for (String kw : KEYWORDS) {
            if (lowerUrl.contains(kw)) {
                score += 15;
            }
            if (lowerAnchor.contains(kw)) {
                score += 10;
            }
        }
        score -= (depth - 1) * 10;
        return score;
    }

    private String normalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return "";
        }
        String cleaned = rawUrl.trim();
        int hashIndex = cleaned.indexOf('#');
        if (hashIndex >= 0) {
            cleaned = cleaned.substring(0, hashIndex);
        }
        try {
            URI uri = URI.create(cleaned).normalize();
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme != null && host != null) {
                String lowerScheme = scheme.toLowerCase(Locale.ROOT);
                String lowerHost = host.toLowerCase(Locale.ROOT);
                int port = uri.getPort();
                String path = uri.getRawPath();
                if (path == null || path.isEmpty()) {
                    path = "/";
                } else if (path.length() > 1 && path.endsWith("/")) {
                    path = path.substring(0, path.length() - 1);
                }
                String query = uri.getRawQuery();
                StringBuilder sb = new StringBuilder();
                sb.append(lowerScheme).append("://").append(lowerHost);
                if (port != -1 && !((lowerScheme.equals("http") && port == 80)
                        || (lowerScheme.equals("https") && port == 443))) {
                    sb.append(":").append(port);
                }
                sb.append(path);
                if (query != null && !query.isBlank()) {
                    sb.append("?").append(query);
                }
                return sb.toString();
            }
        } catch (IllegalArgumentException ignored) {
            // Fall through to basic cleanup if URI parsing fails
        }
        if (cleaned.endsWith("/") && cleaned.length() > 8) {
            cleaned = cleaned.substring(0, cleaned.length() - 1);
        }
        return cleaned;
    }

    private String extractHost(String url) {
        try {
            return URI.create(url).getHost();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean isValidHttpUrl(String url) {
        return url != null && (url.startsWith("http://") || url.startsWith("https://"));
    }

    public Document retrieveHTML(String url) {
        try {
            return Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (compatible; LearningCrawler/1.0)")
                    .timeout(5000)
                    .get();
        } catch (IOException e) {
            System.err.println("Failed to fetch: " + url);
            return null;
        }
    }
}