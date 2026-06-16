package com.wagyu.scanner.crawler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class WebCrawler {
    private static final Logger logger = LoggerFactory.getLogger(WebCrawler.class);
    private static final Pattern LINK_PATTERN = Pattern.compile(
            "href=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE
    );
    private static final Pattern SRC_PATTERN = Pattern.compile(
            "src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE
    );

    private final Executor crawlerExecutor;
    private final Set<String> visited = ConcurrentHashMap.newKeySet();
    private final List<CrawledPage> pages = new CopyOnWriteArrayList<>();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger pageCount = new AtomicInteger(0);

    public WebCrawler(@org.springframework.beans.factory.annotation.Qualifier("crawlerExecutor") Executor crawlerExecutor) {
        this.crawlerExecutor = crawlerExecutor;
    }

    public CompletableFuture<CrawlResult> crawl(String startUrl) {
        return CompletableFuture.supplyAsync(() -> {
            running.set(true);
            visited.clear();
            pages.clear();
            pageCount.set(0);

            try {
                HttpClient client = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build();

                Queue<String> queue = new ConcurrentLinkedQueue<>();
                queue.add(startUrl);

                while (!queue.isEmpty() && running.get()) {
                    String url = queue.poll();
                    if (url == null || visited.contains(url)) continue;
                    visited.add(url);

                    try {
                        HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .timeout(Duration.ofSeconds(10))
                                .header("User-Agent", "WagyuSuite-Crawler/1.0")
                                .GET()
                                .build();

                        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                        CrawledPage page = new CrawledPage(
                                url,
                                response.statusCode(),
                                response.headers().firstValue("Content-Type").orElse(""),
                                response.body().length(),
                                extractLinks(url, response.body())
                        );
                        pages.add(page);
                        pageCount.incrementAndGet();

                        String baseUrl = getBaseUrl(url);
                        for (String link : page.links()) {
                            if (link.startsWith(baseUrl) && !visited.contains(link)) {
                                queue.add(link);
                            }
                        }

                        logger.debug("Crawled: {} (status: {}, links: {})", url, response.statusCode(), page.links().size());
                        Thread.sleep(100);
                    } catch (Exception e) {
                        logger.debug("Failed to crawl: {}", url);
                    }
                }
            } catch (Exception e) {
                logger.error("Crawl error", e);
            }

            running.set(false);
            return new CrawlResult(startUrl, new ArrayList<>(pages), pageCount.get());
        }, crawlerExecutor);
    }

    public void stop() {
        running.set(false);
        logger.info("Crawler stopped");
    }

    private List<String> extractLinks(String baseUrl, String html) {
        Set<String> links = new HashSet<>();
        Matcher hrefMatcher = LINK_PATTERN.matcher(html);
        while (hrefMatcher.find()) {
            String link = resolveUrl(baseUrl, hrefMatcher.group(1));
            if (link != null) links.add(link);
        }
        Matcher srcMatcher = SRC_PATTERN.matcher(html);
        while (srcMatcher.find()) {
            String link = resolveUrl(baseUrl, srcMatcher.group(1));
            if (link != null) links.add(link);
        }
        return new ArrayList<>(links);
    }

    private String resolveUrl(String baseUrl, String relative) {
        try {
            URI base = URI.create(baseUrl);
            URI resolved = base.resolve(relative);
            return resolved.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private String getBaseUrl(String url) {
        try {
            URI uri = URI.create(url);
            return uri.getScheme() + "://" + uri.getHost();
        } catch (Exception e) {
            return url;
        }
    }

    public boolean isRunning() { return running.get(); }
    public int getPageCount() { return pageCount.get(); }

    public record CrawledPage(String url, int statusCode, String contentType, int length, List<String> links) {}
    public record CrawlResult(String startUrl, List<CrawledPage> pages, int totalPages) {}
}
