package lockbased.CopyOnWrite;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class CopyOnWriteDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== COPY-ON-WRITE PATTERN DEMO ===");
        System.out.println("Testing read-heavy workload...\n");

        SymbolWatchlist watchlist = new SymbolWatchlist();
        watchlist.addSymbol("AAPL");
        watchlist.addSymbol("GOOGL");
        watchlist.addSymbol("MSFT");

        ExecutorService executor = Executors.newFixedThreadPool(10);
        AtomicLong readCount = new AtomicLong();
        AtomicLong writeCount = new AtomicLong();

        for (int i = 0; i < 9; i++) {
            executor.submit(() -> {
                for (int j = 0; j < 10000; j++) {
                    watchlist.isWatched("AAPL");
                    watchlist.processWatchlist();
                    readCount.incrementAndGet();
                }
            });
        }

        executor.submit(() -> {
            for (int i = 0; i < 100; i++) {
                watchlist.addSymbol("STOCK" + i);
                writeCount.incrementAndGet();
                try { 
                    Thread.sleep(10); 
                } catch (Exception e) {}
            }
        });

        Thread.sleep(1000);
        executor.shutdown();
//        executor.awaitTermination(5, TimeUnit.SECONDS);

        System.out.printf("Reads: %d, Writes: %d (Ratio: %.0f:1)%n",
                readCount.get(), writeCount.get(),
                (double)readCount.get()/writeCount.get());
                
        System.out.println("\nDemo completed - Copy-on-write optimal for read-heavy workloads!");
    }
}

class SymbolWatchlist {
    private volatile List<String> watchedSymbols = new ArrayList<>();

    synchronized void addSymbol(String symbol) {
        List<String> newList = new ArrayList<>(watchedSymbols);
        newList.add(symbol);
        watchedSymbols = newList;
    }

    boolean isWatched(String symbol) {
        return watchedSymbols.contains(symbol);
    }

    void processWatchlist() {
        List<String> snapshot = watchedSymbols;
        for (String symbol : snapshot) {
            // Simulate processing
        }
    }
    
    int getWatchlistSize() {
        return watchedSymbols.size();
    }
}