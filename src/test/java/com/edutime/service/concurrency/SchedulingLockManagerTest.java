package com.edutime.service.concurrency;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class SchedulingLockManagerTest {

    @Test
    void shouldSerializeConflictingConcurrentSavesAcrossThreads() throws Exception {
        SchedulingLockManager lockManager = new SchedulingLockManager();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicBoolean slotTaken = new AtomicBoolean(false);

        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            futures.add(pool.submit(() -> {
                startGate.await();
                return lockManager.executeWithDayLock(DayOfWeek.MONDAY, () -> {
                    if (!slotTaken.get()) {
                        // Simulate DB overlap check + persist latency
                        try {
                            Thread.sleep(15);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        slotTaken.set(true);
                        return true;
                    }
                    return false;
                });
            }));
        }

        startGate.countDown();
        int successes = 0;
        for (Future<Boolean> f : futures) {
            if (Boolean.TRUE.equals(f.get(5, TimeUnit.SECONDS))) {
                successes++;
            }
        }
        pool.shutdownNow();

        assertEquals(1, successes, "Exactly one concurrent thread should acquire the slot");
        assertEquals(8L, lockManager.getTotalLockAcquisitions());
        assertEquals(8L, lockManager.getTotalConcurrentSaves());
    }

    @Test
    void shouldExecuteBackgroundTaskAndMaintainSynchronizedEventBuffer() throws Exception {
        AsyncTelemetryAndTaskService telemetry = new AsyncTelemetryAndTaskService();
        try {
            String output = telemetry.runAsyncHealthTask("Unit Check").get(5, TimeUnit.SECONDS);
            assertTrue(output.contains("Unit Check completed"));
            assertFalse(telemetry.getRecentEventsSnapshot().isEmpty());
        } finally {
            telemetry.shutdown();
        }
    }
}
