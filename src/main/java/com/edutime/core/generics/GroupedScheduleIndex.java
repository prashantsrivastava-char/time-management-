package com.edutime.core.generics;

import java.util.*;
import java.util.function.Function;

/**
 * Generic sorted bucket index demonstrating Java Generics (bounded type parameters
 * and wildcards) alongside Collections (TreeMap, ArrayList, Collections.unmodifiableList).
 */
public class GroupedScheduleIndex<K extends Comparable<? super K>, V> {

    private final NavigableMap<K, List<V>> buckets = new TreeMap<>();
    private final Comparator<? super V> itemComparator;

    public GroupedScheduleIndex(Comparator<? super V> itemComparator) {
        this.itemComparator = Objects.requireNonNull(itemComparator, "Comparator must not be null");
    }

    public static <K extends Comparable<? super K>, V> GroupedScheduleIndex<K, V> indexAll(
            Collection<? extends V> items,
            Function<? super V, ? extends K> keyExtractor,
            Comparator<? super V> itemComparator) {
        GroupedScheduleIndex<K, V> index = new GroupedScheduleIndex<>(itemComparator);
        if (items != null) {
            for (V item : items) {
                index.add(keyExtractor.apply(item), item);
            }
        }
        return index;
    }

    public void add(K key, V value) {
        if (key == null || value == null) {
            return;
        }
        List<V> list = buckets.computeIfAbsent(key, k -> new ArrayList<>());
        list.add(value);
        list.sort(itemComparator);
    }

    public List<V> getBucket(K key) {
        List<V> list = buckets.get(key);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }

    public Set<K> getKeys() {
        return Collections.unmodifiableSet(buckets.keySet());
    }

    public Map<K, List<V>> asMap() {
        Map<K, List<V>> copy = new LinkedHashMap<>();
        for (Map.Entry<K, List<V>> entry : buckets.entrySet()) {
            copy.put(entry.getKey(), Collections.unmodifiableList(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    public int totalItems() {
        return buckets.values().stream().mapToInt(List::size).sum();
    }
}
