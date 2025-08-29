package lockbased.Synchronization;

import java.util.*;
import java.util.concurrent.*;

public class SynchronizationDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== SYNCHRONIZATION PATTERNS DEMO ===");
        System.out.println("Testing coarse vs fine-grained locking...\n");

        PositionManager posManager = new PositionManager();
        long startTime = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(10);

        for (int i = 0; i < 10; i++) {
            final String symbol = "STOCK" + (i % 3);
            executor.submit(() -> {
                for (int j = 0; j < 1000; j++) {
                    posManager.updatePosition(symbol, 10, 100.0 + j * 0.01);
                }
                latch.countDown();
            });
        }

        latch.await();
        long coarseTime = System.currentTimeMillis() - startTime;
        System.out.printf("Coarse-grained locking: %d ms%n", coarseTime);

        OrderBook orderBook = new OrderBook();
        CountDownLatch latch2 = new CountDownLatch(10);
        startTime = System.currentTimeMillis();

        for (int i = 0; i < 10; i++) {
            final String symbol = "STOCK" + (i % 3);
            executor.submit(() -> {
                for (int j = 0; j < 1000; j++) {
                    orderBook.updateBook(symbol, new BookOrder(symbol, 10, 100.0));
                }
                latch2.countDown();
            });
        }

        latch2.await();
        long fineTime = System.currentTimeMillis() - startTime;
        System.out.printf("Fine-grained locking: %d ms (%.1fx faster)%n",
                fineTime, (double)coarseTime/fineTime);

        executor.shutdown();
        
        System.out.println("\nDemo completed - Fine-grained locking improves performance!");
    }
}

class Position {
    private final String symbol;
    private int totalQuantity;
    private double totalValue;

    Position(String symbol) {
        this.symbol = symbol;
    }

    void addTrade(int quantity, double price) {
        totalQuantity += quantity;
        totalValue += quantity * price;
    }

    Position copy() {
        Position p = new Position(symbol);
        p.totalQuantity = totalQuantity;
        p.totalValue = totalValue;
        return p;
    }
}

class PositionManager {
    private final Object lock = new Object();
    private final Map<String, Position> positions = new HashMap<>();

    void updatePosition(String symbol, int quantity, double price) {
        synchronized (lock) {
            Position pos = positions.get(symbol);
            if (pos == null) {
                pos = new Position(symbol);
                positions.put(symbol, pos);
            }
            pos.addTrade(quantity, price);
        }
    }

    Position getPosition(String symbol) {
        synchronized (lock) {
            Position pos = positions.get(symbol);
            return pos != null ? pos.copy() : null;
        }
    }
}

class BookOrder {
    final String symbol;
    final int quantity;
    final double price;

    BookOrder(String symbol, int quantity, double price) {
        this.symbol = symbol;
        this.quantity = quantity;
        this.price = price;
    }
}

class OrderBook {
    private final int stripes = 16;
    private final Object[] locks = new Object[stripes];
    private final Map<String, List<BookOrder>> books = new ConcurrentHashMap<>();

    OrderBook() {
        for (int i = 0; i < stripes; i++) {
            locks[i] = new Object();
        }
    }

    private Object getLock(String symbol) {
        int hash = symbol.hashCode();
        return locks[Math.abs(hash) % stripes];
    }

    void updateBook(String symbol, BookOrder order) {
        synchronized (getLock(symbol)) {
            books.computeIfAbsent(symbol, k -> new ArrayList<>()).add(order);
        }
    }
}