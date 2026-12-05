package org.example;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.Semaphore;

public class ResponseFetcher {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final int MAX_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MS = 200;
    private static final int MAX_PARALLEL_REQUESTS = 100;

    private final String baseUrl;
    private final HttpClient client;
    private final ObjectMapper mapper;
    private final Semaphore requestsLimit = new Semaphore(MAX_PARALLEL_REQUESTS);

    public ResponseFetcher(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
        this.client = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        this.mapper = new ObjectMapper();
    }

    public Response fetch(String path) throws IOException, InterruptedException {
        IOException lastFailure = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return fetchOnce(path);
            } catch (IOException e) {
                lastFailure = e;
                if (attempt < MAX_ATTEMPTS) {
                    Thread.sleep(RETRY_DELAY_MS);
                }
            }
        }
        throw lastFailure;
    }

    private Response fetchOnce(String path) throws IOException, InterruptedException {
        final String normalizedPath = path.startsWith("/") ? path : "/" + path;
        final URI uri = URI.create(baseUrl + normalizedPath);

        requestsLimit.acquire();
        try {
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode() + " для " + normalizedPath);
            }

            return mapper.readValue(response.body(), Response.class);
        } finally {
            requestsLimit.release();
        }
    }
}