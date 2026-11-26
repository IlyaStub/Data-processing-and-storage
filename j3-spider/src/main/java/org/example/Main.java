package org.example;

import java.util.Set;

public class Main {
    private static final String DEFAULT_ORIGIN = "http://localhost:8080";
    private static final String ROOT = "/";

    public static void main(String[] args) throws Exception {
        String baseUrl = args.length > 0 ? args[0] : DEFAULT_ORIGIN;
        var fetcher = new ResponseFetcher(baseUrl);

        var stopwatch = new Stopwatch();
        stopwatch.start();

        Set<String> messages;
        try (var crawler = new Spider(fetcher)) {
            messages = crawler.crawl(ROOT);
        }

        stopwatch.stop();

        messages.stream().sorted().forEach(System.out::println);

        System.err.printf("Собрано %d сообщений за %s%n", messages.size(), stopwatch.elapsedFormatted());
    }
}