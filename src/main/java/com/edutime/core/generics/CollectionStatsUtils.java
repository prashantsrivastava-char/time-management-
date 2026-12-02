package com.edutime.core.generics;

import java.util.*;
import java.util.function.Function;

/**
 * Reusable generic collection utilities using wildcards and bounded type parameters.
 */
public final class CollectionStatsUtils {

    private CollectionStatsUtils() {
    }

    public static <T> Map<String, Long> frequencyMap(Collection<? extends T> items,
                                                     Function<? super T, String> keyClassifier) {
        Map<String, Long> counts = new LinkedHashMap<>();
        if (items == null) {
            return counts;
        }
        for (T item : items) {
            String key = keyClassifier.apply(item);
            if (key != null) {
                counts.merge(key, 1L, Long::sum);
            }
        }
        return counts;
    }

    public static <T extends Number> double average(Collection<T> numbers) {
        if (numbers == null || numbers.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        int count = 0;
        for (T n : numbers) {
            if (n != null) {
                sum += n.doubleValue();
                count++;
            }
        }
        return count == 0 ? 0.0 : Math.round((sum / count) * 100.0) / 100.0;
    }
}
