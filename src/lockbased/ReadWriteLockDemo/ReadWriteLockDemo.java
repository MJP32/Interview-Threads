package lockbased.ReadWriteLockDemo;

import java.util.concurrent.*;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.HashMap;
import java.util.Map;

public class ReadWriteLockDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== READ/WRITE LOCK DEMO ===");
        System.out.println("Optimizing for read-heavy workloads with separate read/write locks...\n");

        PriceCache cache = new PriceCache();
        
        // Populate initial data
        cache.updatePrice("AAPL", 150.0);
        cache.updatePrice("GOOGL", 2800.0);
        cache.updatePrice("MSFT", 300.0);
        
        int numReaders = 8;
        int numWriters = 2;
        int readsPerReader = 10000;
        int writesPerWriter = 1000;
        
        ExecutorService executor = Executors.newFixedThreadPool(numReaders + numWriters);
        CountDownLatch latch = new CountDownLatch(numReaders + numWriters);
        AtomicInteger totalReads = new AtomicInteger();
        AtomicInteger totalWrites = new AtomicInteger();
        
        long startTime = System.nanoTime();

        // Start reader threads
        for (int i = 0; i < numReaders; i++) {
            final int readerId = i;
            executor.submit(() -> {
                String[] symbols = {"AAPL", "GOOGL", "MSFT"};
                for (int j = 0; j < readsPerReader; j++) {
                    String symbol = symbols[j % symbols.length];
                    double price = cache.getPrice(symbol);
                    totalReads.incrementAndGet();
                    
                    if (j % 2000 == 0) {
                        System.out.printf("Reader-%d: %s = %.2f%n", readerId, symbol, price);
                    }
                }
                latch.countDown();
            });
        }

        // Start writer threads
        for (int i = 0; i < numWriters; i++) {
            final int writerId = i;
            executor.submit(() -> {
                String[] symbols = {"AAPL", "GOOGL", "MSFT"};
                for (int j = 0; j < writesPerWriter; j++) {
                    String symbol = symbols[j % symbols.length];
                    double newPrice = 100 + Math.random() * 200;
                    cache.updatePrice(symbol, newPrice);
                    totalWrites.incrementAndGet();
                    
                    if (j % 200 == 0) {
                        System.out.printf("Writer-%d: Updated %s to %.2f%n", writerId, symbol, newPrice);
                    }
                    
                    try { Thread.sleep(5); } catch (InterruptedException e) {}
                }
                latch.countDown();
            });
        }

        latch.await();
        long endTime = System.nanoTime();

        executor.shutdown();

        System.out.printf("\nPerformance Results:%n");
        System.out.printf("Total reads: %d%n", totalReads.get());
        System.out.printf("Total writes: %d%n", totalWrites.get());
        System.out.printf("Read/Write ratio: %.1f:1%n", (double)totalReads.get() / totalWrites.get());
        System.out.printf("Total time: %.2f ms%n", (endTime - startTime) / 1_000_000.0);
        System.out.printf("Read throughput: %.0f reads/sec%n", 
                totalReads.get() / ((endTime - startTime) / 1_000_000_000.0));

        // Demonstrate lock upgrade scenario
        System.out.println("\nDemonstrating read-to-write lock scenarios:");
        cache.conditionalUpdate("AAPL", 145.0, 155.0);
        cache.conditionalUpdate("GOOGL", 2900.0, 2850.0);
        
        System.out.println("\nDemo completed - ReadWriteLock allows concurrent reads but exclusive writes!");
    }
}

class PriceCache {
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final Map<String, Double> prices = new HashMap<>();

    public double getPrice(String symbol) {
        lock.readLock().lock();
        try {
            return prices.getOrDefault(symbol, 0.0);
        } finally {
            lock.readLock().unlock();
        }
    }

    public void updatePrice(String symbol, double price) {
        lock.writeLock().lock();
        try {
            prices.put(symbol, price);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean conditionalUpdate(String symbol, double expectedPrice, double newPrice) {
        // First, try to read with read lock
        lock.readLock().lock();
        try {
            double currentPrice = prices.getOrDefault(symbol, 0.0);
            if (Math.abs(currentPrice - expectedPrice) > 0.01) {
                System.out.printf("Conditional update failed: %s current=%.2f, expected=%.2f%n", 
                        symbol, currentPrice, expectedPrice);
                return false;
            }
        } finally {
            lock.readLock().unlock();
        }

        // Need to upgrade to write lock
        lock.writeLock().lock();
        try {
            // Double-check after acquiring write lock
            double currentPrice = prices.getOrDefault(symbol, 0.0);
            if (Math.abs(currentPrice - expectedPrice) <= 0.01) {
                prices.put(symbol, newPrice);
                System.out.printf("Conditional update succeeded: %s %.2f -> %.2f%n", 
                        symbol, expectedPrice, newPrice);
                return true;
            } else {
                System.out.printf("Conditional update failed after write lock: %s current=%.2f, expected=%.2f%n", 
                        symbol, currentPrice, expectedPrice);
                return false;
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Map<String, Double> getAllPrices() {
        lock.readLock().lock();
        try {
            return new HashMap<>(prices);
        } finally {
            lock.readLock().unlock();
        }
    }
}