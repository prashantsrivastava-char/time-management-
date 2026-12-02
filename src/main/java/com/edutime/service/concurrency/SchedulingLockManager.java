package com.edutime.service.concurrency;

import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Thread-safe striped lock manager using per-weekday ReentrantLock instances
 * inside a ConcurrentHashMap to prevent race conditions during concurrent timetable scheduling.
 */
@Component
public class SchedulingLockManager {

    private final ConcurrentHashMap<DayOfWeek, ReentrantLock> dayLocks = new ConcurrentHashMap<>();
    private final AtomicLong totalLockAcquisitions = new AtomicLong(0);
    private final AtomicLong totalConcurrentSaves = new AtomicLong(0);

    public <T> T executeWithDayLock(DayOfWeek dayOfWeek, Supplier<T> action) {
        ReentrantLock lock = dayLocks.computeIfAbsent(dayOfWeek, d -> new ReentrantLock(true));
        lock.lock();
        totalLockAcquisitions.incrementAndGet();
        try {
            T result = action.get();
            totalConcurrentSaves.incrementAndGet();
            return result;
        } finally {
            lock.unlock();
        }
    }

    public long getTotalLockAcquisitions() {
        return totalLockAcquisitions.get();
    }

    public long getTotalConcurrentSaves() {
        return totalConcurrentSaves.get();
    }

    public int getActiveLockBuckets() {
        return dayLocks.size();
    }
}
