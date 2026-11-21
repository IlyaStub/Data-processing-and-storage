package org.example.sortlist;

public final class Benchmark {
    private Benchmark() {
    }

    public static void main(final String[] args) throws InterruptedException {
        final int size = 100;
        final long between = 10;
        final long inside = 10;
        final long duration = 3000;

        System.out.println("type,threads,elapsed_ms,steps,ideal_steps");

        for (final int count : new int[]{1, 2, 10}) {
            measure("linked", new LinkedStringList(), size, count, between, inside, duration);
            measure("array", new ArrayStringList(), size, count, between, inside, duration);
        }
    }

    private static void measure(final String type, final SortableList list, final int size,
                                final int count, final long between, final long inside,
                                final long duration) throws InterruptedException {
        for (int index = 0; index < size; index++) {
            list.addFirst(String.format("%04d", index));
        }

        final long start = System.nanoTime();
        final Sorters sorters = new Sorters(list, count, between, inside);

        try (sorters) {
            Thread.sleep(duration);
        }

        final double elapsed = (System.nanoTime() - start) / 1_000_000.0;
        final double idealRate = type.equals("linked")
                ? 1000.0 * count / (between + inside)
                : Math.min(1000.0 * count / (between + inside), 1000.0 / inside);

        System.out.printf(java.util.Locale.ROOT, "%s,%d,%.1f,%d,%.1f%n",
                type, count, elapsed, sorters.steps(), idealRate * duration / 1000.0);
    }
}
