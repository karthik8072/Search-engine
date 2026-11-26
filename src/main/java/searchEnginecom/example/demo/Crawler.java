package searchEnginecom.example.demo;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

@Service
public class Crawler {
    private static final int MAX_DEPTH = 2;
    private static final int MAX_NEW_PAGES=50;
    private static final Path STORAGE_FILE=Paths.get("data","crawled-url.txt");
    private static final List<String> KEYWORDS=List.of("search","engine","java","index","rank","crawl","blog","tutorial","guide");
    //--------
    private record CrawlTask(String url,int depth,int priority){}
    public Set<String> loadStoredUrls(){
        Set<String> stored=new LinkedHashSet<>();
        if(!Files.exists(STORAGE_FILE))
        {
            return stored;
        }
        try{
            for(String line:Files.readAllLines(STORAGE_FILE,StandardCharsets.UTF_8))
            {
             String cleaned=normalizeUrl(line);
             if(isValidHttpUrl(cleaned))
             {
                 stored.add(cleaned);
             }
            }
        }
        catch(IOException e)
        {
            System.err.println("failed to load the stored url:-"+e.getMessage());
        }
        return stored;
    }
    //----------
    public void saveStoredUrls(Collection<String> urls)
    {
        if(urls == null || urls.isEmpty())
        {
            return;
        }
        try{
            if(STORAGE_FILE.getParent() != null)
            {
                Files.createDirectories(STORAGE_FILE.getParent());
            }
            Files.write(
                    STORAGE_FILE,
                    urls,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        }
        catch(IOException e)
        {
            System.err.println("failed to save urls:-"+e.getMessage());
        }
    }
    //----------
    public Set<String> crawl(String seedUrl,Set<String> alreadyStoredUrls)
    {
        Set<String> newlyCrawled=new LinkedHashSet<>();
        String normalizedSeed=normalizeUrl(seedUrl);
        if(!isValidHttpUrl(normalizedSeed))
        {
            return newlyCrawled;
        }
        if (alreadyStoredUrls != null && alreadyStoredUrls.contains(normalizedSeed))
        {
            System.out.println("Seed URL already stored. Skipping crawl: " + normalizedSeed);
            return newlyCrawled;
        }
        String seedHost =extractHost(normalizedSeed);
        PriorityQueue<CrawlTask> frontier = new PriorityQueue<>(Comparator.comparingInt(CrawlTask::priority).reversed()
                                  .thenComparingInt(CrawlTask::depth)
        );
        Set<String> seenUrls =new HashSet<>();
        if(alreadyStoredUrls!=null)
        {
            seenUrls.addAll(alreadyStoredUrls);
        }
        frontier.add(new CrawlTask(normalizedSeed,1,100));
        seenUrls.add(normalizedSeed);

        while(!frontier.isEmpty() && newlyCrawled.size()<MAX_NEW_PAGES)
        {
            CrawlTask current=frontier.poll();
            if(current.depth()>MAX_DEPTH)
            {
                continue;
            }
            System.out.println("Crawling (depth " + current.depth()+ ", priority " + current.priority() + "): " + current.url());
            Document doc = retrieveHTML(current.url());
            if (doc == null)
            {
                continue;
            }
            System.out.println("page title:"+doc.title());
            newlyCrawled.add(current.url());
            if(current.depth()==MAX_DEPTH)
            {
                continue;
            }
            Elements links =doc.select("a[href]");
            for(Element link:links)
            {
                String nextUrl=normalizeUrl(link.absUrl("href"));
                if(!isValidHttpUrl(nextUrl) || seenUrls.contains(nextUrl))
                {
                    continue;
                }
                int nextDepth=current.depth()+1;
                int priority=scoreLink(nextUrl, link.text(), nextDepth, seedHost);

                seenUrls.add(nextUrl);
                frontier.add(new CrawlTask(nextUrl, nextDepth, priority));
            }
            
        }
        return newlyCrawled;
    }
    //--------------
    private int scoreLink(String url,String anchorText, int depth,String seedHost)
    {
        int score=0;
        String lowerUrl=url.toLowerCase(Locale.ROOT);
        String lowerAnchor=anchorText==null ? "":anchorText.toLowerCase(Locale.ROOT);
        String targetHost=extractHost(url);
        if(seedHost !=null && targetHost != null && seedHost.equalsIgnoreCase(targetHost))
        {
            score +=40;
        }
        for(String kw:KEYWORDS)
        {
            if(lowerUrl.contains(kw))
            {
             score +=15;   
            }
            if(lowerAnchor.contains(kw))
            {
                score +=10;
            }
        }
        score -=(depth -1)*10;
        return score;
    }
    //--------
    private String normalizeUrl(String rawUrl)
    {
        if(rawUrl ==null || rawUrl.isBlank())
        {
            return "";
        }
        String cleaned = rawUrl.trim();
        int hashIndex=cleaned.indexOf('#');
        if(hashIndex >=0)
        {
            cleaned=cleaned.substring(0,hashIndex);
        }
        if(cleaned.endsWith("/") && cleaned.length() > 8)
        {
            cleaned=cleaned.substring(0,cleaned.length()-1);
        }
        return cleaned;
    }
    //-----
    private String extractHost(String url){
        try
        {
            return URI.create(url).getHost();
        }
        catch(IllegalArgumentException e){
            return null;
        }
    }
    //-----
    private boolean isValidHttpUrl(String url) {
            return url != null && (url.startsWith("http://") || url.startsWith("https://"));
        }
    //-----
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