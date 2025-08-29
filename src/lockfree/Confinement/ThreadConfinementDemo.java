package lockfree.Confinement;

import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
//import java.util.concurrent.TimeUnit;

public class ThreadConfinementDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== THREAD CONFINEMENT PATTERN DEMO ===");
        System.out.println("Each thread has its own formatter and accumulator...\n");

        OrderProcessor processor = new OrderProcessor();
        ExecutorService executor = Executors.newFixedThreadPool(3);

        for (int t = 0; t < 3; t++) {
            final int threadId = t;
            executor.submit(() -> {
                for (int i = 0; i < 5; i++) {
                    ProcessOrder order = new ProcessOrder("AAPL", 100 + i, 150.0 + i);
                    processor.processOrder(order);
                    System.out.printf("Thread-%d processed order: %s%n",
                            threadId, processor.formatPrice(order.price));
                }
                processor.flushOrders();
            });
        }

        executor.shutdown();
//        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        System.out.println("\nDemo completed - ThreadLocal ensures each thread has isolated state!");
    }
}

class ProcessOrder {
    final String symbol;
    final int quantity;
    final double price;

    ProcessOrder(String symbol, int quantity, double price) {
        this.symbol = symbol;
        this.quantity = quantity;
        this.price = price;
    }

    @Override
    public String toString() {
        return String.format("Order[%s, qty=%d, price=%.2f]", symbol, quantity, price);
    }
}

class OrderProcessor {
    private static final ThreadLocal<DecimalFormat> PRICE_FORMAT =
            ThreadLocal.withInitial(() -> new DecimalFormat("#.##"));

    private static final ThreadLocal<List<ProcessOrder>> accumulator =
            ThreadLocal.withInitial(ArrayList::new);

    void processOrder(ProcessOrder order) {
        accumulator.get().add(order);
    }

    String formatPrice(double price) {
        return PRICE_FORMAT.get().format(price);
    }

    void flushOrders() {
        List<ProcessOrder> orders = accumulator.get();
        System.out.printf("Thread %s flushing %d orders%n",
                Thread.currentThread().getName(), orders.size());
        orders.clear();
    }
}