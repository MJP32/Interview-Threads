package lockfree.LockFreeAtomics;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

public class LockFreeAtomicsDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== LOCK-FREE ATOMICS DEMO ===");
        System.out.println("High-performance statistics tracking...\n");

        TradingStats stats = new TradingStats();
        int numThreads = 5;
        int tradesPerThread = 10000;

        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);

        long startTime = System.nanoTime();

        for (int i = 0; i < numThreads; i++) {
            executor.submit(() -> {
                for (int j = 0; j < tradesPerThread; j++) {
                    Trade trade = new Trade("AAPL", 100, 150.0, System.nanoTime());
                    stats.recordTrade(trade);
                }
                latch.countDown();
            });
        }

        latch.await();
        long endTime = System.nanoTime();

        System.out.printf("Processed %d trades in %.2f ms%n",
                stats.getTotalTrades(),
                (endTime - startTime) / 1_000_000.0);
        System.out.printf("Total volume: %d%n", stats.getTotalVolume());
        System.out.printf("Throughput: %.0f trades/sec%n",
                (numThreads * tradesPerThread) / ((endTime - startTime) / 1_000_000_000.0));

        executor.shutdown();
        
        System.out.println("\nDemo completed - Lock-free atomics provide maximum throughput!");
    }
}

class Trade {
    final String symbol;
    final int volume;
    final double price;
    final long executionNanos;

    Trade(String symbol, int volume, double price, long executionNanos) {
        this.symbol = symbol;
        this.volume = volume;
        this.price = price;
        this.executionNanos = executionNanos;
    }
}

class TradingStats {
    private final AtomicLong totalTrades = new AtomicLong();
    private final AtomicLong totalVolume = new AtomicLong();
    private final LongAdder executionTimes = new LongAdder();

    void recordTrade(Trade trade) {
        totalTrades.incrementAndGet();
        totalVolume.addAndGet(trade.volume);
        executionTimes.add(trade.executionNanos);
    }

    long getTotalTrades() { 
        return totalTrades.get(); 
    }
    
    long getTotalVolume() { 
        return totalVolume.get(); 
    }
    
    long getTotalExecutionTime() {
        return executionTimes.sum();
    }
}