package lockbased.SemaphoreDemo;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class SemaphoreDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== SEMAPHORE DEMO ===");
        System.out.println("Resource pool management with counting semaphores...\n");

        demonstrateResourcePool();
        demonstrateConnectionLimiting();

        System.out.println("\nDemo completed - Semaphores use locks and blocking internally!");
    }

    private static void demonstrateResourcePool() throws Exception {
        System.out.println("1. Database Connection Pool (Limited Resources):");
        
        DatabaseConnectionPool pool = new DatabaseConnectionPool(3);
        
        ExecutorService executor = Executors.newFixedThreadPool(8);
        CountDownLatch latch = new CountDownLatch(8);

        for (int i = 0; i < 8; i++) {
            final int taskId = i;
            executor.submit(() -> {
                try {
                    DatabaseConnection connection = pool.acquireConnection();
                    
                    // Simulate database work
                    int workTime = 200 + (int)(Math.random() * 300);
                    System.out.printf("Task-%d: Using %s for %dms%n", taskId, connection, workTime);
                    Thread.sleep(workTime);
                    
                    pool.releaseConnection(connection);
                    System.out.printf("Task-%d: Released %s%n", taskId, connection);
                    
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();
        
        System.out.printf("Pool stats: Available=%d, Total=%d%n%n", 
                pool.getAvailableConnections(), pool.getTotalConnections());
    }

    private static void demonstrateConnectionLimiting() throws Exception {
        System.out.println("2. Rate Limiting (Permits per time window):");
        
        RateLimiter rateLimiter = new RateLimiter(5); // 5 permits
        ExecutorService executor = Executors.newFixedThreadPool(10);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger blockedCount = new AtomicInteger();

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 10; i++) {
            final int requestId = i;
            executor.submit(() -> {
                try {
                    System.out.printf("Request-%d: Waiting for permit...%n", requestId);
                    rateLimiter.acquire();
                    
                    System.out.printf("Request-%d: Processing (permit acquired)%n", requestId);
                    Thread.sleep(100); // Simulate processing
                    
                    rateLimiter.release();
                    System.out.printf("Request-%d: Completed%n", requestId);
                    successCount.incrementAndGet();
                    
                } catch (InterruptedException e) {
                    System.out.printf("Request-%d: Blocked/Interrupted%n", requestId);
                    blockedCount.incrementAndGet();
                    Thread.currentThread().interrupt();
                }
            });
        }

        Thread.sleep(2000);
        executor.shutdownNow();
        
        long endTime = System.currentTimeMillis();
        System.out.printf("Rate limiting results: Success=%d, Blocked=%d, Time=%.1fs%n", 
                successCount.get(), blockedCount.get(), (endTime - startTime) / 1000.0);
    }
}

class DatabaseConnectionPool {
    private final Semaphore available;
    private final DatabaseConnection[] connections;
    private final boolean[] used;
    
    DatabaseConnectionPool(int size) {
        available = new Semaphore(size, true); // Fair semaphore
        connections = new DatabaseConnection[size];
        used = new boolean[size];
        
        for (int i = 0; i < size; i++) {
            connections[i] = new DatabaseConnection("DB-Conn-" + i);
        }
    }

    DatabaseConnection acquireConnection() throws InterruptedException {
        available.acquire();
        return getConnection();
    }

    void releaseConnection(DatabaseConnection connection) {
        if (doReleaseConnection(connection)) {
            available.release();
        }
    }

    private synchronized DatabaseConnection getConnection() {
        for (int i = 0; i < connections.length; i++) {
            if (!used[i]) {
                used[i] = true;
                return connections[i];
            }
        }
        throw new IllegalStateException("No available connection");
    }

    private synchronized boolean doReleaseConnection(DatabaseConnection connection) {
        for (int i = 0; i < connections.length; i++) {
            if (connections[i] == connection) {
                if (used[i]) {
                    used[i] = false;
                    return true;
                }
            }
        }
        return false;
    }

    int getAvailableConnections() {
        return available.availablePermits();
    }

    int getTotalConnections() {
        return connections.length;
    }
}

class DatabaseConnection {
    private final String name;

    DatabaseConnection(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}

class RateLimiter {
    private final Semaphore permits;

    RateLimiter(int permitsPerSecond) {
        this.permits = new Semaphore(permitsPerSecond);
        
        // Background thread to replenish permits
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "RateLimiter-Replenisher");
            t.setDaemon(true);
            return t;
        });
        
        scheduler.scheduleAtFixedRate(() -> {
            int available = permits.availablePermits();
            if (available < permitsPerSecond) {
                permits.release(1);
            }
        }, 200, 200, TimeUnit.MILLISECONDS);
    }

    void acquire() throws InterruptedException {
        permits.acquire();
    }

    void release() {
        // In this simple rate limiter, we don't release permits
        // They are replenished by the scheduled task
    }

    int getAvailablePermits() {
        return permits.availablePermits();
    }
}