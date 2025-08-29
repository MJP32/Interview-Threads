package lockbased.StampedLockDemo;

import java.util.concurrent.*;
import java.util.concurrent.locks.StampedLock;
import java.util.concurrent.atomic.AtomicInteger;

public class StampedLockDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== STAMPED LOCK DEMO ===");
        System.out.println("Optimistic reading with lock-free upgrades...\n");

        Point point = new Point(0.0, 0.0);
        
        int numReaders = 6;
        int numWriters = 2;
        int readsPerReader = 5000;
        int writesPerWriter = 1000;
        
        ExecutorService executor = Executors.newFixedThreadPool(numReaders + numWriters);
        CountDownLatch latch = new CountDownLatch(numReaders + numWriters);
        AtomicInteger optimisticReadSuccess = new AtomicInteger();
        AtomicInteger optimisticReadFailed = new AtomicInteger();
        
        long startTime = System.nanoTime();

        // Reader threads using optimistic reads
        for (int i = 0; i < numReaders; i++) {
            final int readerId = i;
            executor.submit(() -> {
                for (int j = 0; j < readsPerReader; j++) {
                    boolean optimisticSuccess = point.readOptimistically();
                    if (optimisticSuccess) {
                        optimisticReadSuccess.incrementAndGet();
                    } else {
                        optimisticReadFailed.incrementAndGet();
                    }
                    
                    if (j % 1000 == 0) {
                        double distance = point.distanceFromOrigin();
                        System.out.printf("Reader-%d: Distance from origin = %.2f%n", readerId, distance);
                    }
                }
                latch.countDown();
            });
        }

        // Writer threads
        for (int i = 0; i < numWriters; i++) {
            final int writerId = i;
            executor.submit(() -> {
                for (int j = 0; j < writesPerWriter; j++) {
                    double newX = Math.random() * 100 - 50;
                    double newY = Math.random() * 100 - 50;
                    
                    point.move(newX, newY);
                    
                    if (j % 200 == 0) {
                        System.out.printf("Writer-%d: Moved point to (%.1f, %.1f)%n", writerId, newX, newY);
                    }
                    
                    try { Thread.sleep(1); } catch (InterruptedException e) {}
                }
                latch.countDown();
            });
        }

        latch.await();
        long endTime = System.nanoTime();

        executor.shutdown();

        System.out.printf("\nPerformance Results:%n");
        System.out.printf("Optimistic reads succeeded: %d%n", optimisticReadSuccess.get());
        System.out.printf("Optimistic reads failed: %d%n", optimisticReadFailed.get());
        System.out.printf("Success rate: %.2f%%%n", 
                100.0 * optimisticReadSuccess.get() / (optimisticReadSuccess.get() + optimisticReadFailed.get()));
        System.out.printf("Total time: %.2f ms%n", (endTime - startTime) / 1_000_000.0);

        // Demonstrate convert operations
        System.out.println("\nDemonstrating lock conversion:");
        point.conditionalMove(10.0, 20.0, 5.0);
        
        System.out.println("\nDemo completed - StampedLock optimizes readers but still uses locking!");
    }
}

class Point {
    private final StampedLock lock = new StampedLock();
    private double x, y;

    Point(double x, double y) {
        this.x = x;
        this.y = y;
    }

    // Optimistic read - lock-free unless validation fails
    boolean readOptimistically() {
        long stamp = lock.tryOptimisticRead();
        double curX = x;
        double curY = y;
        
        if (!lock.validate(stamp)) {
            // Optimistic read failed, fall back to pessimistic read
            stamp = lock.readLock();
            try {
                curX = x;
                curY = y;
            } finally {
                lock.unlockRead(stamp);
            }
            return false; // Indicates fallback to pessimistic read
        }
        
        // Use curX and curY (optimistic read succeeded)
        return true;
    }

    double distanceFromOrigin() {
        long stamp = lock.tryOptimisticRead();
        double curX = x;
        double curY = y;
        
        if (!lock.validate(stamp)) {
            // Fall back to pessimistic read
            stamp = lock.readLock();
            try {
                curX = x;
                curY = y;
            } finally {
                lock.unlockRead(stamp);
            }
        }
        
        return Math.sqrt(curX * curX + curY * curY);
    }

    void move(double newX, double newY) {
        long stamp = lock.writeLock();
        try {
            x = newX;
            y = newY;
        } finally {
            lock.unlockWrite(stamp);
        }
    }

    // Demonstrate read-to-write conversion
    void conditionalMove(double newX, double newY, double maxDistance) {
        long stamp = lock.readLock();
        try {
            while (x * x + y * y < maxDistance * maxDistance) {
                // Try to convert to write lock
                long writeStamp = lock.tryConvertToWriteLock(stamp);
                if (writeStamp != 0L) {
                    // Conversion succeeded
                    stamp = writeStamp;
                    x = newX;
                    y = newY;
                    System.out.printf("Conditional move: converted read->write, moved to (%.1f, %.1f)%n", newX, newY);
                    break;
                } else {
                    // Conversion failed, release read lock and acquire write lock
                    lock.unlockRead(stamp);
                    stamp = lock.writeLock();
                    // Re-check condition after acquiring write lock
                    if (x * x + y * y < maxDistance * maxDistance) {
                        x = newX;
                        y = newY;
                        System.out.printf("Conditional move: acquired write lock, moved to (%.1f, %.1f)%n", newX, newY);
                    } else {
                        System.out.println("Conditional move: condition no longer met after write lock acquisition");
                    }
                    break;
                }
            }
        } finally {
            lock.unlock(stamp);
        }
    }

    String getCoordinates() {
        long stamp = lock.tryOptimisticRead();
        double curX = x;
        double curY = y;
        
        if (!lock.validate(stamp)) {
            stamp = lock.readLock();
            try {
                curX = x;
                curY = y;
            } finally {
                lock.unlockRead(stamp);
            }
        }
        
        return String.format("(%.2f, %.2f)", curX, curY);
    }
}