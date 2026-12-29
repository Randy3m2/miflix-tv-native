package com.miflix.native2.data;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded in-memory LRU cache; no signed URLs or add-on credentials are written to disk. */
public final class PlaybackLinkCache<K, V> {
    public static final long TTL_MS = 3L * 60L * 60L * 1000L;
    private final int capacity;
    private final long ttlMs;
    public interface Clock { long nowMs(); }
    private final Clock clock;
    private final Map<K, Entry<V>> entries = new LinkedHashMap<>(16, 0.75f, true);
    private static final class Entry<V> {
        final V value;
        final long createdAt;
        Entry(V value, long createdAt) { this.value=value; this.createdAt=createdAt; }
    }
    public PlaybackLinkCache(int capacity, Clock clock) {
        this(capacity, TTL_MS, clock);
    }
    public PlaybackLinkCache(int capacity, long ttlMs, Clock clock) {
        if (capacity < 1 || ttlMs < 1) throw new IllegalArgumentException("Positive capacity and TTL required");
        this.capacity=capacity; this.ttlMs=ttlMs; this.clock=clock;
    }
    public synchronized V get(K key) {
        Entry<V> entry=entries.get(key);
        if (entry==null) return null;
        long elapsed=clock.nowMs()-entry.createdAt;
        if (elapsed<0 || elapsed>=ttlMs) { entries.remove(key); return null; }
        return entry.value;
    }
    public synchronized void put(K key, V value) {
        entries.put(key,new Entry<>(value,clock.nowMs()));
        while(entries.size()>capacity) entries.remove(entries.keySet().iterator().next());
    }
    public synchronized void remove(K key) { entries.remove(key); }
    public synchronized void clear() { entries.clear(); }
}
