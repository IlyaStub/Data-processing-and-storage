package org.example;

public final class Stopwatch {
    private long startNanos;
    private long elapsedNanos;

    public void start() {
        startNanos = System.nanoTime();
        elapsedNanos = 0;
    }

    public void stop() {
        elapsedNanos = System.nanoTime() - startNanos;
    }

    public long elapsedMillis() {
        return elapsedNanos / 1_000_000;
    }

    public String elapsedFormatted() {
        long ms = elapsedMillis();
        long seconds = ms / 1000;
        long millis = ms % 1000;
        return String.format("%d.%03d s", seconds, millis);
    }
}