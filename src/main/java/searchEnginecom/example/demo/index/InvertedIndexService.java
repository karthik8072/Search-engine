package searchEnginecom.example.demo.index;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import searchEnginecom.example.demo.model.CrawledDoc;
import searchEnginecom.example.demo.repo.CrawledDocRepo;

@Service
public class InvertedIndexService {

    public record Posting(
            Long docId,
            int termFrequency,
            boolean inTitle,
            boolean inH1
    ) {}

    private final CrawledDocRepo crawledDocRepo;
    private final TextAnalyzer textAnalyzer;

    private final Map<Long, CrawledDoc> documentsById = new ConcurrentHashMap<>();
    private final Map<Long, Integer> docLengths = new ConcurrentHashMap<>();
    private final Map<String, List<Posting>> index = new ConcurrentHashMap<>();

    private volatile int totalDocs = 0;
    private volatile double avgDocLength = 0.0;

    public InvertedIndexService(CrawledDocRepo crawledDocRepo, TextAnalyzer textAnalyzer) {
        this.crawledDocRepo = crawledDocRepo;
        this.textAnalyzer = textAnalyzer;
    }

    @PostConstruct
    public void init() {
        rebuildIndex();
    }

    public synchronized void rebuildIndex() {
        List<CrawledDoc> docs = crawledDocRepo.findAll();

        Map<Long, CrawledDoc> newDocsById = new HashMap<>();
        Map<Long, Integer> newDocLengths = new HashMap<>();
        Map<String, List<Posting>> newIndex = new HashMap<>();

        long totalTokens = 0L;

        for (CrawledDoc doc : docs) {
            if (doc.getId() == null) {
                continue;
            }
            newDocsById.put(doc.getId(), doc);

            Map<String, Integer> titleTf = textAnalyzer.termFrequencies(doc.getTitle());
            Map<String, Integer> h1Tf = textAnalyzer.termFrequencies(doc.getH1());
            Map<String, Integer> metaTf = textAnalyzer.termFrequencies(doc.getMetaDescription());
            Map<String, Integer> bodyTf = textAnalyzer.termFrequencies(doc.getBodyText());

            Set<String> allTerms = new HashSet<>();
            allTerms.addAll(titleTf.keySet());
            allTerms.addAll(h1Tf.keySet());
            allTerms.addAll(metaTf.keySet());
            allTerms.addAll(bodyTf.keySet());

            int docLength = 0;
            for (String term : allTerms) {
                int tf = titleTf.getOrDefault(term, 0) * 3
                        + h1Tf.getOrDefault(term, 0) * 2
                        + metaTf.getOrDefault(term, 0) * 2
                        + bodyTf.getOrDefault(term, 0);

                docLength += tf;

                Posting posting = new Posting(
                        doc.getId(),
                        tf,
                        titleTf.containsKey(term),
                        h1Tf.containsKey(term)
                );
                newIndex.computeIfAbsent(term, k -> new ArrayList<>()).add(posting);
            }

            newDocLengths.put(doc.getId(), Math.max(docLength, 1));
            totalTokens += Math.max(docLength, 1);
        }

        documentsById.clear();
        documentsById.putAll(newDocsById);

        docLengths.clear();
        docLengths.putAll(newDocLengths);

        index.clear();
        index.putAll(newIndex);

        totalDocs = newDocsById.size();
        avgDocLength = totalDocs == 0 ? 0.0 : (double) totalTokens / totalDocs;
    }

    public List<Posting> getPostings(String term) {
        if (term == null || term.isBlank()) {
            return Collections.emptyList();
        }
        return index.getOrDefault(term.toLowerCase(), Collections.emptyList());
    }

    public CrawledDoc getDocument(Long docId) {
        return documentsById.get(docId);
    }

    public int getDocLength(Long docId) {
        return docLengths.getOrDefault(docId, 1);
    }

    public int getTotalDocs() {
        return totalDocs;
    }

    public double getAvgDocLength() {
        return avgDocLength;
    }
}