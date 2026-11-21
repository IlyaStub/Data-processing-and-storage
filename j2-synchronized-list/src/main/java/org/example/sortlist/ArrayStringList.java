package org.example.sortlist;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public final class ArrayStringList implements SortableList {
    private final List<String> values = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void addFirst(final String value) {
        values.add(0, value);
    }

    @Override
    public int size() {
        return values.size();
    }

    @Override
    public boolean step(final int index, final long insideDelayMillis) throws InterruptedException {
        synchronized (values) {
            if (index + 1 >= values.size()) {
                return false;
            }

            final String left = values.get(index);
            final String right = values.get(index + 1);
            final boolean swap = left.compareTo(right) > 0;

            Thread.sleep(insideDelayMillis);

            if (swap) {
                values.set(index, right);
                values.set(index + 1, left);
            }

            return true;
        }
    }

    @Override
    public Iterator<String> iterator() {
        synchronized (values) {
            return new ArrayList<>(values).iterator();
        }
    }
}
