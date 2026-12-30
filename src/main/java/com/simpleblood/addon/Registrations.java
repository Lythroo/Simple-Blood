package com.simpleblood.addon;

import com.simpleblood.api.Registration;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Internal: things registered by other mods, newest first. Read from particle threads too. */
public final class Registrations<T> implements Iterable<T> {

    /** One per call, so the same object registered twice can be removed once. */
    private record Entry<T>(T value, Object ticket) {}

    private final List<Entry<T>> entries = new CopyOnWriteArrayList<>();

    public Registration add(T value) {
        Entry<T> entry = new Entry<>(value, new Object());
        entries.add(0, entry);
        return () -> entries.remove(entry);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    @Override
    public Iterator<T> iterator() {
        Iterator<Entry<T>> it = entries.iterator();
        return new Iterator<>() {
            @Override
            public boolean hasNext() {
                return it.hasNext();
            }

            @Override
            public T next() {
                return it.next().value();
            }
        };
    }
}
