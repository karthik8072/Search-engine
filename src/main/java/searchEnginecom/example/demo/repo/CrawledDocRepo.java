package searchEnginecom.example.demo.repo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import searchEnginecom.example.demo.model.CrawledDoc;

public interface CrawledDocRepo extends JpaRepository<CrawledDoc, Long> {

    boolean existsByUrl(String url);

    boolean existsByContentHash(String contentHash);

    Optional<CrawledDoc> findByUrl(String url);

    @Query("SELECT d.url FROM CrawledDoc d")
    List<String> findAllUrls();
}