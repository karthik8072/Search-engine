package searchEnginecom.example.demo.index;

import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class TextAnalyzer {

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "by", "for", "from",
            "has", "he", "in", "is", "it", "its", "of", "on", "or", "that",
            "the", "to", "was", "were", "will", "with"
    );

    public List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String cleaned = text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .trim();
        if (cleaned.isEmpty()) {
            return List.of();
        }
        return java.util.Arrays.stream(cleaned.split("\\s+"))
                .filter(token -> token.length() > 1 && !STOP_WORDS.contains(token))
                .toList();
    }

    public Map<String, Integer> termFrequencies(String text) {
        List<String> tokens = tokenize(text);
        if (tokens.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Integer> tf = new HashMap<>();
        for (String token : tokens) {
            tf.merge(token, 1, Integer::sum);
        }
        return tf;
    }
}