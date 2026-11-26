package org.example;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;

public class Spider implements AutoCloseable {
    private final ResponseFetcher fetcher;
    private final ExecutorService executor;
    private final Set<String> visited;
    private final Set<String> messages;
    private final Phaser phaser;

    public Spider(ResponseFetcher fetcher) {
        this.fetcher = fetcher;
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
        this.visited = ConcurrentHashMap.newKeySet();
        this.messages = ConcurrentHashMap.newKeySet();
        this.phaser = new Phaser(1);
    }

    public Set<String> crawl(String startPath) {
        phaser.register();
        executor.submit(() -> process(startPath));
        phaser.arriveAndAwaitAdvance();
        return messages;
    }

    private void process(String path) {
        try {
            String normalized = path.startsWith("/") ? path : "/" + path;
            if (!visited.add(normalized)) return;

            Response page = fetcher.fetch(normalized);
            messages.add(page.message());

            for (String successor : page.successors()) {
                String child = successor.startsWith("/") ? successor : "/" + successor;
                if (!visited.contains(child)) {
                    phaser.register();
                    executor.submit(() -> process(child));
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to process " + path + ": " + e);
        } finally {
            phaser.arriveAndDeregister();
        }
    }

    @Override
    public void close() {
        executor.close();
    }
}
