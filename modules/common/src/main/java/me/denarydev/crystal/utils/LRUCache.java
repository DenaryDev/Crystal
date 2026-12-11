/*
 * Copyright (c) 2026 DenaryDev
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package me.denarydev.crystal.utils;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * A small thread-safe LRU (least recently used) cache with a fixed capacity.
 * <p>
 * When the number of entries exceeds the capacity, the entry that has not been
 * accessed for the longest time is evicted. Both reads and writes count as access.
 * <p>
 * All operations are synchronized on the cache instance, so it is safe to use from
 * multiple threads. Null keys and values are not supported.
 *
 * @param <K> the type of keys
 * @param <V> the type of values
 */
@NullMarked
public final class LRUCache<K, V> {
    private final LinkedHashMap<K, V> map;

    /**
     * Creates a new cache with the given maximum size.
     *
     * @param capacity the maximum number of entries to keep, must be at least 1
     * @throws IllegalArgumentException if {@code capacity} is less than 1
     */
    public LRUCache(final int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1: " + capacity);
        }

        final float loadFactor = 0.75F;
        this.map = new LinkedHashMap<>((int) Math.ceil(capacity / loadFactor), loadFactor, true) {
            @Override
            protected boolean removeEldestEntry(final Map.Entry<K, V> eldest) {
                return size() > capacity;
            }
        };
    }

    /**
     * Returns the value associated with the key and marks it as recently used.
     *
     * @param key the key to look up
     * @return the cached value, or {@code null} if there is no entry for the key
     */
    public synchronized @Nullable V get(final K key) {
        return map.get(key);
    }

    /**
     * Stores a value in the cache, replacing any existing value for the key.
     * <p>
     * If the cache is full, the least recently used entry is evicted.
     *
     * @param key   the key to associate the value with
     * @param value the value to store
     */
    public synchronized void put(final K key, final V value) {
        map.put(key, value);
    }

    /**
     * Removes the entry for the given key, if present.
     *
     * @param key the key to remove
     */
    public synchronized void remove(final K key) {
        map.remove(key);
    }

    /**
     * Returns the cached value for the key, or computes and stores it if absent.
     * <p>
     * The lookup and the computation happen atomically. The mapping function must not
     * modify this cache, and should be quick, since other threads are blocked while it runs.
     *
     * @param key    the key to look up
     * @param mapper the function that computes the value if the key is not cached
     * @return the existing or newly computed value
     */
    public synchronized V computeIfAbsent(final K key, final Function<? super K, ? extends V> mapper) {
        return map.computeIfAbsent(key, mapper);
    }
}
