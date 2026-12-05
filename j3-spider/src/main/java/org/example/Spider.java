package org.example;

import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;

public class Spider implements AutoCloseable {
    private final ResponseFetcher fetcher;
    private final ExecutorService executor;
    private final Set<String> visited;
    private final List<String> messages;
    private final Phaser phaser;

    public Spider(ResponseFetcher fetcher) {
        this.fetcher = fetcher;
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
        this.visited = ConcurrentHashMap.newKeySet();
        this.messages = Collections.synchronizedList(new ArrayList<>());
        this.phaser = new Phaser(1);
    }

    public List<String> crawl(String startPath) {
        phaser.register();
        executor.submit(() -> process(startPath));
        phaser.arriveAndAwaitAdvance();
        return messages;
    }

    private void process(String path) {
        try {
            if (!visited.add(path)) return;

            Response response = fetcher.fetch(path);
            messages.add(response.message());

            for (String child : response.successors()) {
                if (!visited.contains(child)) {
                    phaser.register();
                    executor.submit(() -> process(child));
                }
            }
        } catch (Exception e) {
            System.err.println("Ошибка с " + path + ": " + e);
        } finally {
            phaser.arriveAndDeregister();
        }
    }

    @Override
    public void close() {
        executor.close();
    }
}
