package searchEnginecom.example.demo.parser;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.Set;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

@Component
public class DataParser {

    public record ParsedPage(
            String url,
            String host,
            String title,
            String h1,
            String metaDescription,
            String bodyText,
            int wordCount,
            String contentHash,
            Set<String> outlinks
    ) {}

    public ParsedPage parse(String url, Document doc) {
        if (doc == null) {
            return null;
        }

        Document cleanDoc = doc.clone();

        String host = extractHost(url);
        String title = cleanText(cleanDoc.title());

        Element h1Element = cleanDoc.selectFirst("h1");
        String h1 = h1Element != null ? cleanText(h1Element.text()) : "";

        String metaDescription = extractMetaDescription(cleanDoc);

        Set<String> outlinks = new LinkedHashSet<>();
        Elements links = cleanDoc.select("a[href]");
        for (Element link : links) {
            String absHref = cleanText(link.absUrl("href"));
            if (absHref.startsWith("http://") || absHref.startsWith("https://")) {
                outlinks.add(absHref);
            }
        }

        cleanDoc.select(
                "script, style, noscript, svg, nav, footer, aside, form, "
                        + ".mw-editsection, .reference, sup"
        ).remove();

        Element mainContent = cleanDoc.selectFirst("main, article, #mw-content-text, #content");
        String rawBody = "";
        if (mainContent != null) {
            rawBody = mainContent.text();
        } else if (cleanDoc.body() != null) {
            rawBody = cleanDoc.body().text();
        }

        String bodyText = cleanText(rawBody);
        int wordCount = bodyText.isBlank() ? 0 : bodyText.split("\\s+").length;
        String contentHash = sha256(bodyText);

        return new ParsedPage(
                url,
                host,
                title,
                h1,
                metaDescription,
                bodyText,
                wordCount,
                contentHash,
                outlinks
        );
    }

    private String extractMetaDescription(Document doc) {
        Element metaDesc = doc.selectFirst("meta[name=description]");
        if (metaDesc != null && !metaDesc.attr("content").isBlank()) {
            return cleanText(metaDesc.attr("content"));
        }
        Element ogDesc = doc.selectFirst("meta[property=og:description]");
        if (ogDesc != null && !ogDesc.attr("content").isBlank()) {
            return cleanText(ogDesc.attr("content"));
        }
        return "";
    }

    private String extractHost(String url) {
        try {
            String host = URI.create(url).getHost();
            return host != null ? host.toLowerCase() : "";
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private String cleanText(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        return input.replaceAll("\\s+", " ").trim();
    }

    private String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}