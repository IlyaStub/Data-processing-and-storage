package org.example;

import java.util.List;

public class Main {
    private static final String DEFAULT_ORIGIN = "http://localhost:8080";
    private static final String ROOT = "/";

    public static void main(String[] args) throws Exception {
        final String baseUrl = args.length > 0 ? args[0] : DEFAULT_ORIGIN;
        final var fetcher = new ResponseFetcher(baseUrl);

        final var stopwatch = new Stopwatch();
        stopwatch.start();

        List<String> messages;
        try (var crawler = new Spider(fetcher)) {
            messages = crawler.crawl(ROOT);
        }

        stopwatch.stop();

        messages.stream().sorted().forEach(System.out::println);

        System.err.printf("Собрано %d сообщений за %s%n", messages.size(), stopwatch.elapsedFormatted());
    }
}