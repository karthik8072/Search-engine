package com.example.demo;
import org.jsoup.nodes.Document;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
    @Bean
    CommandLineRunner runCrawler() {
        return args -> {
            String url1 = "https://en.wikipedia.org/wiki/GitHub";
            Document doc = Crawler.retrieveHTML(url1);
            if (doc != null) {
                System.out.println("retrieve completed");
            }
        };
    }
}