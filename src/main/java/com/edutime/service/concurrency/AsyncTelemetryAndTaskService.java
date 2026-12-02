package com.edutime.service.concurrency;

import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Provides thread-safe telemetry counters, a synchronized bounded event buffer,
 * and an ExecutorService worker pool for asynchronous background tasks.
 */
@Component
public class AsyncTelemetryAndTaskService {

    private static final int MAX_EVENTS = 20;
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ExecutorService executorService;
    private final LinkedList<String> recentThreadEvents = new LinkedList<>();

    private final AtomicLong conflictChecksRun = new AtomicLong(0);
    private final AtomicLong conflictsBlocked = new AtomicLong(0);
    private final AtomicLong jdbcQueriesExecuted = new AtomicLong(0);
    private final AtomicLong servletRequestsServed = new AtomicLong(0);

    public AsyncTelemetryAndTaskService() {
        this.executorService = Executors.newFixedThreadPool(2, runnable -> {
            Thread t = new Thread(runnable, "edutime-worker-" + System.nanoTime());
            t.setDaemon(true);
            return t;
        });
    }

    public void recordConflictCheck(boolean conflictDetected) {
        conflictChecksRun.incrementAndGet();
        if (conflictDetected) {
            conflictsBlocked.incrementAndGet();
        }
    }

    public void recordJdbcQuery() {
        jdbcQueriesExecuted.incrementAndGet();
    }

    public void recordServletRequest() {
        servletRequestsServed.incrementAndGet();
    }

    public Future<?> submitBackgroundEvent(String message) {
        return executorService.submit(() -> appendEvent("[" + Thread.currentThread().getName() + "] " + message));
    }

    public CompletableFuture<String> runAsyncHealthTask(String taskName) {
        return CompletableFuture.supplyAsync(() -> {
            String summary = taskName + " completed on " + Thread.currentThread().getName()
                    + " at " + LocalDateTime.now().format(TS_FMT);
            appendEvent(summary);
            return summary;
        }, executorService);
    }

    public synchronized void appendEvent(String event) {
        if (recentThreadEvents.size() >= MAX_EVENTS) {
            recentThreadEvents.removeFirst();
        }
        recentThreadEvents.addLast(LocalDateTime.now().format(TS_FMT) + " - " + event);
    }

    public synchronized List<String> getRecentEventsSnapshot() {
        List<String> snapshot = new ArrayList<>(recentThreadEvents);
        Collections.reverse(snapshot);
        return snapshot;
    }

    public long getConflictChecksRun() { return conflictChecksRun.get(); }
    public long getConflictsBlocked() { return conflictsBlocked.get(); }
    public long getJdbcQueriesExecuted() { return jdbcQueriesExecuted.get(); }
    public long getServletRequestsServed() { return servletRequestsServed.get(); }

    @PreDestroy
    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(3, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException ex) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
