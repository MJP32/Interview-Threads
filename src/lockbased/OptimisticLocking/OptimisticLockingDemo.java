package lockbased.OptimisticLocking;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;

public class OptimisticLockingDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== OPTIMISTIC LOCKING DEMO ===");
        System.out.println("Concurrent order updates with versioning...\n");

        OptimisticOrderManager orderManager = new OptimisticOrderManager();

        String orderId = "ORDER-001";
        orderManager.createOrder(orderId, new Order("AAPL", 100, 150.0));

        ExecutorService executor = Executors.newFixedThreadPool(5);
        CountDownLatch latch = new CountDownLatch(5);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger retryCount = new AtomicInteger();

        for (int i = 0; i < 5; i++) {
            final int threadId = i;
            executor.submit(() -> {
                for (int j = 0; j < 10; j++) {
                    int retries = orderManager.updateOrderWithRetry(orderId, order ->
                            new Order(order.symbol, order.quantity + 1, order.price + 0.01)
                    );

                    if (retries > 0) {
                        retryCount.addAndGet(retries);
                    }
                    successCount.incrementAndGet();

                    System.out.printf("Thread-%d updated order (retries: %d)%n",
                            threadId, retries);
                }
                latch.countDown();
            });
        }

        latch.await();
        executor.shutdown();

        Order finalOrder = orderManager.getOrder(orderId);
        System.out.printf("\nFinal order: %s%n", finalOrder);
        System.out.printf("Success: %d, Total retries: %d%n",
                successCount.get(), retryCount.get());
                
        System.out.println("\nDemo completed - Optimistic locking reduces contention!");
    }
}

class Order {
    final String symbol;
    final int quantity;
    final double price;

    Order(String symbol, int quantity, double price) {
        this.symbol = symbol;
        this.quantity = quantity;
        this.price = price;
    }

    @Override
    public String toString() {
        return String.format("Order[%s, qty=%d, price=%.2f]", symbol, quantity, price);
    }
}

class OptimisticOrderManager {
    private final Map<String, VersionedOrder> orders = new ConcurrentHashMap<>();

    static class VersionedOrder {
        final Order order;
        final long version;

        VersionedOrder(Order order, long version) {
            this.order = order;
            this.version = version;
        }
    }

    void createOrder(String orderId, Order order) {
        orders.put(orderId, new VersionedOrder(order, 0));
    }

    Order getOrder(String orderId) {
        VersionedOrder vo = orders.get(orderId);
        return vo != null ? vo.order : null;
    }

    int updateOrderWithRetry(String orderId, Function<Order, Order> updater) {
        int retries = 0;
        while (retries < 3) {
            VersionedOrder current = orders.get(orderId);
            if (current == null) return -1;

            Order updated = updater.apply(current.order);
            VersionedOrder newVersion = new VersionedOrder(updated, current.version + 1);

            if (orders.replace(orderId, current, newVersion)) {
                return retries;
            }

            retries++;
            LockSupport.parkNanos(1000);
        }

        throw new ConcurrentModificationException("Failed to update order after " + retries + " retries");
    }
}