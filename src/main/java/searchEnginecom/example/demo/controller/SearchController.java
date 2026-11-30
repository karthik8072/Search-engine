package searchEnginecom.example.demo.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import searchEnginecom.example.demo.service.SearchService;
import searchEnginecom.example.demo.service.SearchService.SearchResult;

@RestController
@RequestMapping("/api")
public class SearchController {

    public record SearchResponse(
            String query,
            int count,
            List<SearchResult> results
    ) {}

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public SearchResponse search(
            @RequestParam(name = "q", required = false, defaultValue = "") String query,
            @RequestParam(name = "limit", required = false, defaultValue = "10") int limit
    ) {
        List<SearchResult> results = searchService.search(query, limit);
        return new SearchResponse(query, results.size(), results);
    }

    @PostMapping("/index/rebuild")
    public Map<String, String> rebuildIndex() {
        searchService.rebuildIndex();
        return Map.of("status", "rebuilt");
    }
}