package searchEnginecom.example.demo.service;

import java.util.*;
import org.springframework.stereotype.Service;
import searchEnginecom.example.demo.index.InvertedIndexService;
import searchEnginecom.example.demo.index.InvertedIndexService.Posting;
import searchEnginecom.example.demo.index.TextAnalyzer;
import searchEnginecom.example.demo.model.CrawledDoc;

@Service
public class SearchService {

    private static final double K1 = 1.5;
    private static final double B = 0.75;
    private static final double TITLE_BONUS = 0.75;
    private static final double H1_BONUS = 0.40;

    public record SearchResult(
            Long id,
            String url,
            String host,
            String title,
            String h1,
            String snippet,
            double score
    ) {}

    private final InvertedIndexService indexService;
    private final TextAnalyzer textAnalyzer;

    public SearchService(InvertedIndexService indexService, TextAnalyzer textAnalyzer) {
        this.indexService = indexService;
        this.textAnalyzer = textAnalyzer;
    }

    public List<SearchResult> search(String query, int limit) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        int totalDocs = indexService.getTotalDocs();
        double avgDocLength = indexService.getAvgDocLength();
        if (totalDocs == 0 || avgDocLength <= 0.0) {
            return List.of();
        }

        // Deduplicate query terms while preserving order
        Set<String> queryTerms = new LinkedHashSet<>(textAnalyzer.tokenize(query));
        if (queryTerms.isEmpty()) {
            return List.of();
        }

        Map<Long, Double> scoresByDocId = new HashMap<>();

        for (String term : queryTerms) {
            List<Posting> postings = indexService.getPostings(term);
            if (postings.isEmpty()) {
                continue;
            }

            int docFreq = postings.size();
            double idf = Math.log(((totalDocs - docFreq + 0.5) / (docFreq + 0.5)) + 1.0);

            for (Posting posting : postings) {
                Long docId = posting.docId();
                int tf = posting.termFrequency();
                int docLen = indexService.getDocLength(docId);

                double tfComponent = (tf * (K1 + 1.0))
                        / (tf + K1 * (1.0 - B + B * (docLen / avgDocLength)));
                double termScore = idf * tfComponent;

                if (posting.inTitle()) {
                    termScore += TITLE_BONUS;
                }
                if (posting.inH1()) {
                    termScore += H1_BONUS;
                }

                scoresByDocId.merge(docId, termScore, Double::sum);
            }
        }

        int safeLimit = limit <= 0 ? 10 : Math.min(limit, 100);
        List<SearchResult> results = new ArrayList<>();

        for (Map.Entry<Long, Double> entry : scoresByDocId.entrySet()) {
            CrawledDoc doc = indexService.getDocument(entry.getKey());
            if (doc == null) {
                continue;
            }
            String snippet = buildSnippet(doc, queryTerms);
            double roundedScore = Math.round(entry.getValue() * 10000.0) / 10000.0;
            results.add(new SearchResult(
                    doc.getId(),
                    doc.getUrl(),
                    doc.getHost(),
                    doc.getTitle(),
                    doc.getH1(),
                    snippet,
                    roundedScore
            ));
        }

        results.sort(Comparator.comparingDouble(SearchResult::score).reversed());
        return results.size() > safeLimit ? results.subList(0, safeLimit) : results;
    }

    public void rebuildIndex() {
        indexService.rebuildIndex();
    }

    private String buildSnippet(CrawledDoc doc, Set<String> queryTerms) {
        String source = (doc.getBodyText() != null && !doc.getBodyText().isBlank())
                ? doc.getBodyText()
                : doc.getMetaDescription();

        if (source == null || source.isBlank()) {
            return "";
        }

        String normalizedWhitespace = source.replaceAll("\\s+", " ").trim();
        String lower = normalizedWhitespace.toLowerCase(Locale.ROOT);

        int bestIndex = -1;
        for (String term : queryTerms) {
            int idx = lower.indexOf(term);
            if (idx >= 0 && (bestIndex == -1 || idx < bestIndex)) {
                bestIndex = idx;
            }
        }

        int snippetLen = 180;
        if (bestIndex < 0) {
            return normalizedWhitespace.length() <= snippetLen
                    ? normalizedWhitespace
                    : normalizedWhitespace.substring(0, snippetLen) + "...";
        }

        int start = Math.max(0, bestIndex - 60);
        int end = Math.min(normalizedWhitespace.length(), start + snippetLen);
        String prefix = start > 0 ? "..." : "";
        String suffix = end < normalizedWhitespace.length() ? "..." : "";
        return prefix + normalizedWhitespace.substring(start, end).trim() + suffix;
    }
}