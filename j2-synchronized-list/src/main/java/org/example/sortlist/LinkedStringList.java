package org.example.sortlist;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public final class LinkedStringList implements SortableList {
    private final Node head = new Node(null);
    private final AtomicInteger size = new AtomicInteger();
    private final ReentrantReadWriteLock snapshotLock = new ReentrantReadWriteLock(true);

    @Override
    public void addFirst(final String value) {
        head.lock.lock();

        try {
            snapshotLock.readLock().lock();

            try {
                final Node node = new Node(value);

                node.next = head.next;
                head.next = node;
                size.incrementAndGet();
            } finally {
                snapshotLock.readLock().unlock();
            }
        } finally {
            head.lock.unlock();
        }
    }

    @Override
    public int size() {
        return size.get();
    }

    @Override
    public boolean step(final int index, final long insideDelayMillis) throws InterruptedException {
        Node previous = head;
        previous.lock.lockInterruptibly();

        try {
            for (int position = 0; position < index; position++) {
                final Node next = previous.next;

                if (next == null) {
                    return false;
                }

                next.lock.lockInterruptibly();
                previous.lock.unlock();
                previous = next;
            }

            final Node left = previous.next;

            if (left == null) {
                return false;
            }

            left.lock.lockInterruptibly();

            try {
                final Node right = left.next;

                if (right == null) {
                    return false;
                }

                right.lock.lockInterruptibly();

                try {
                    final boolean swap = left.value.compareTo(right.value) > 0;

                    Thread.sleep(insideDelayMillis);

                    snapshotLock.readLock().lock();

                    try {
                        if (swap) {
                            left.next = right.next;
                            right.next = left;
                            previous.next = right;
                        }
                    } finally {
                        snapshotLock.readLock().unlock();
                    }

                    return true;
                } finally {
                    right.lock.unlock();
                }
            } finally {
                left.lock.unlock();
            }
        } finally {
            previous.lock.unlock();
        }
    }

    @Override
    public Iterator<String> iterator() {
        final ArrayList<String> snapshot = new ArrayList<>();

        snapshotLock.writeLock().lock();

        try {
            for (Node node = head.next; node != null; node = node.next) {
                snapshot.add(node.value);
            }
        } finally {
            snapshotLock.writeLock().unlock();
        }

        return snapshot.iterator();
    }

    private static final class Node {
        private final String value;
        private final ReentrantLock lock = new ReentrantLock(true);

        private Node next;

        private Node(final String value) {
            this.value = value;
        }
    }
}
