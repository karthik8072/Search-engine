package searchEnginecom.example.demo;

import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class DemoApplication {

    private static final String DEFAULT_SEED_URL = "https://en.wikipedia.org/wiki/GitHub";

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

    @Bean
    CommandLineRunner runCrawler(Crawler crawler) {
        return args -> {
            String seedUrl = DEFAULT_SEED_URL;
            if (args != null && args.length > 0 && args[0] != null && !args[0].isBlank()) {
                seedUrl = args[0].trim();
            }

            Set<String> knownUrls = crawler.loadKnownUrls();
            System.out.println("Previously known URLs: " + knownUrls.size());

            Set<String> newlyCrawled = crawler.crawl(seedUrl, knownUrls);
            crawler.saveStoredUrls(newlyCrawled);

            System.out.println("New pages crawled this run: " + newlyCrawled.size());
            System.out.println("Total URLs known: " + (knownUrls.size() + newlyCrawled.size()));
        };
    }
}