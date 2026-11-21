package org.example.sortlist;

public interface SortableList extends Iterable<String> {
    void addFirst(String value);

    int size();

    // false означает, что пары с таким индексом пока нет.
    boolean step(int index, long insideDelayMillis) throws InterruptedException;
}
