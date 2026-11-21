package org.example.sortlist;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

public final class Sorters implements AutoCloseable {
    private final List<Thread> threads = new ArrayList<>();
    private final LongAdder steps = new LongAdder();

    public Sorters(final SortableList list, final int count,
                   final long betweenDelayMillis, final long insideDelayMillis) {
        for (int number = 0; number < count; number++) {
            final Thread thread = new Thread(
                    () -> sort(list, betweenDelayMillis, insideDelayMillis), "sorter-" + number);

            threads.add(thread);
            thread.start();
        }
    }

    private void sort(final SortableList list, final long betweenDelayMillis,
                      final long insideDelayMillis) {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                final int pairs = Math.max(0, list.size() - 1);

                for (int index = 0; index < pairs; index++) {
                    if (list.step(index, insideDelayMillis)) {
                        steps.increment();
                    }

                    Thread.sleep(betweenDelayMillis);
                }

                if (pairs == 0) {
                    Thread.sleep(Math.max(1, betweenDelayMillis));
                }
            }
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    public long steps() {
        return steps.sum();
    }

    @Override
    public void close() {
        for (final Thread thread : threads) {
            thread.interrupt();
        }

        boolean interrupted = false;

        for (final Thread thread : threads) {
            while (thread.isAlive()) {
                try {
                    thread.join();
                } catch (final InterruptedException exception) {
                    interrupted = true;
                }
            }
        }

        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
