package searchEnginecom.example.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(
        name = "crawled_documents",
        indexes = {
                @Index(name = "idx_crawled_doc_host", columnList = "host"),
                @Index(name = "idx_crawled_doc_hash", columnList = "content_hash")
        }
)
public class CrawledDoc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 768)
    private String url;

    @Column(length = 255)
    private String host;

    @Column(length = 512)
    private String title;

    @Column(length = 512)
    private String h1;

    @Column(name = "meta_description", length = 1000)
    private String metaDescription;

    @Column(name = "body_text", columnDefinition = "LONGTEXT")
    private String bodyText;

    @Column(name = "word_count", nullable = false)
    private int wordCount;

    @Column(name = "crawl_depth", nullable = false)
    private int crawlDepth;

    @Column(name = "content_hash", length = 64)
    private String contentHash;

    @Column(name = "crawled_at", nullable = false)
    private Instant crawledAt;

    public CrawledDoc() {
    }

    public CrawledDoc(
            String url,
            String host,
            String title,
            String h1,
            String metaDescription,
            String bodyText,
            int wordCount,
            int crawlDepth,
            String contentHash,
            Instant crawledAt
    ) {
        this.url = url;
        this.host = host;
        this.title = title;
        this.h1 = h1;
        this.metaDescription = metaDescription;
        this.bodyText = bodyText;
        this.wordCount = wordCount;
        this.crawlDepth = crawlDepth;
        this.contentHash = contentHash;
        this.crawledAt = crawledAt;
    }

    public Long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getH1() {
        return h1;
    }

    public void setH1(String h1) {
        this.h1 = h1;
    }

    public String getMetaDescription() {
        return metaDescription;
    }

    public void setMetaDescription(String metaDescription) {
        this.metaDescription = metaDescription;
    }

    public String getBodyText() {
        return bodyText;
    }

    public void setBodyText(String bodyText) {
        this.bodyText = bodyText;
    }

    public int getWordCount() {
        return wordCount;
    }

    public void setWordCount(int wordCount) {
        this.wordCount = wordCount;
    }

    public int getCrawlDepth() {
        return crawlDepth;
    }

    public void setCrawlDepth(int crawlDepth) {
        this.crawlDepth = crawlDepth;
    }

    public String getContentHash() {
        return contentHash;
    }

    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }

    public Instant getCrawledAt() {
        return crawledAt;
    }

    public void setCrawledAt(Instant crawledAt) {
        this.crawledAt = crawledAt;
    }
}