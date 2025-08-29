package lockfree.CompletableFutureDemo;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public class CompletableFutureDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== COMPLETABLE FUTURE LOCK-FREE DEMO ===");
        System.out.println("Asynchronous computation chaining without locks...\n");

        // Create a custom executor for demonstration
        ForkJoinPool customExecutor = new ForkJoinPool(4);
        AtomicInteger taskCounter = new AtomicInteger();

        System.out.println("1. Basic async computation chain:");
        CompletableFuture<String> futureChain = CompletableFuture
                .supplyAsync(() -> {
                    System.out.println("  Step 1: Computing initial value...");
                    return 42;
                }, customExecutor)
                .thenApply(value -> {
                    System.out.println("  Step 2: Transforming " + value + " -> " + (value * 2));
                    return value * 2;
                })
                .thenApply(value -> {
                    System.out.println("  Step 3: Converting to string: " + value);
                    return "Result: " + value;
                });

        System.out.println("Final result: " + futureChain.get() + "\n");

        // Parallel processing without locks
        System.out.println("2. Parallel processing of multiple futures:");
        CompletableFuture<Integer>[] futures = IntStream.range(1, 6)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    int taskId = taskCounter.incrementAndGet();
                    System.out.printf("  Task %d processing number %d%n", taskId, i);
                    try { Thread.sleep(100); } catch (InterruptedException e) {}
                    return i * i;
                }, customExecutor))
                .toArray(CompletableFuture[]::new);

        // Combine all results
        CompletableFuture<Void> allFutures = CompletableFuture.allOf(futures);
        allFutures.get();

        System.out.print("  Squares computed: ");
        for (CompletableFuture<Integer> future : futures) {
            System.out.print(future.get() + " ");
        }
        System.out.println("\n");

        // Exception handling without locks
        System.out.println("3. Exception handling chain:");
        CompletableFuture<String> errorHandling = CompletableFuture
                .supplyAsync(() -> {
                    if (Math.random() > 0.5) {
                        throw new RuntimeException("Random failure!");
                    }
                    return "Success!";
                })
                .exceptionally(throwable -> {
                    System.out.println("  Handled exception: " + throwable.getMessage());
                    return "Recovered from error";
                })
                .thenApply(result -> "Final: " + result);

        System.out.println("Error handling result: " + errorHandling.get() + "\n");

        // Async composition
        System.out.println("4. Async composition:");
        CompletableFuture<String> asyncComposition = CompletableFuture
                .supplyAsync(() -> {
                    System.out.println("  Getting user ID...");
                    return 123;
                })
                .thenCompose(userId -> CompletableFuture.supplyAsync(() -> {
                    System.out.println("  Fetching user data for ID: " + userId);
                    return "User-" + userId;
                }))
                .thenCompose(userData -> CompletableFuture.supplyAsync(() -> {
                    System.out.println("  Processing user data: " + userData);
                    return "Processed: " + userData;
                }));

        System.out.println("Composition result: " + asyncComposition.get() + "\n");

        customExecutor.shutdown();
        
        System.out.println("Demo completed - CompletableFuture uses lock-free CAS operations!");
    }
}