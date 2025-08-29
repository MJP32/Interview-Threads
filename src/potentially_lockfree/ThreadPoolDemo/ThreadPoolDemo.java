package potentially_lockfree.ThreadPoolDemo;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.List;
import java.util.ArrayList;

public class ThreadPoolDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== THREAD POOL / EXECUTOR SERVICE DEMO ===");
        System.out.println("Comparing different thread pool implementations...\n");

        demonstrateForkJoinPool();
        demonstrateFixedThreadPool();
        demonstrateWorkStealingPool();

        System.out.println("\nDemo completed - Some pools use lock-free work-stealing queues!");
    }

    private static void demonstrateForkJoinPool() throws Exception {
        System.out.println("1. ForkJoinPool (Work-Stealing - Potentially Lock-Free):");
        
        ForkJoinPool forkJoinPool = new ForkJoinPool(4);
        AtomicInteger taskCounter = new AtomicInteger();
        
        List<Future<Integer>> futures = new ArrayList<>();
        long startTime = System.nanoTime();

        // Submit CPU-intensive tasks
        for (int i = 0; i < 20; i++) {
            final int taskId = i;
            Future<Integer> future = forkJoinPool.submit(() -> {
                int id = taskCounter.incrementAndGet();
                System.out.printf("ForkJoin Task-%d (id=%d) running on %s%n", 
                        taskId, id, Thread.currentThread().getName());
                
                // Simulate CPU work
                int result = 0;
                for (int j = 0; j < 1000000; j++) {
                    result += j % 100;
                }
                
                return result;
            });
            futures.add(future);
        }

        // Collect results
        int totalResult = 0;
        for (Future<Integer> future : futures) {
            totalResult += future.get();
        }

        long endTime = System.nanoTime();
        System.out.printf("ForkJoinPool: Total result=%d, Time=%.2fms, Parallelism=%d%n", 
                totalResult, (endTime - startTime) / 1_000_000.0, forkJoinPool.getParallelism());
        System.out.printf("Active threads: %d, Queue size: %d%n%n", 
                forkJoinPool.getActiveThreadCount(), forkJoinPool.getQueuedTaskCount());

        forkJoinPool.shutdown();
    }

    private static void demonstrateFixedThreadPool() throws Exception {
        System.out.println("2. FixedThreadPool (Traditional - Uses Blocking Queue):");
        
        ExecutorService fixedPool = Executors.newFixedThreadPool(4);
        AtomicInteger taskCounter = new AtomicInteger();
        
        List<Future<Integer>> futures = new ArrayList<>();
        long startTime = System.nanoTime();

        // Submit same tasks as ForkJoinPool for comparison
        for (int i = 0; i < 20; i++) {
            final int taskId = i;
            Future<Integer> future = fixedPool.submit(() -> {
                int id = taskCounter.incrementAndGet();
                System.out.printf("Fixed Task-%d (id=%d) running on %s%n", 
                        taskId, id, Thread.currentThread().getName());
                
                // Same CPU work
                int result = 0;
                for (int j = 0; j < 1000000; j++) {
                    result += j % 100;
                }
                
                return result;
            });
            futures.add(future);
        }

        // Collect results
        int totalResult = 0;
        for (Future<Integer> future : futures) {
            totalResult += future.get();
        }

        long endTime = System.nanoTime();
        System.out.printf("FixedThreadPool: Total result=%d, Time=%.2fms%n%n", 
                totalResult, (endTime - startTime) / 1_000_000.0);

        fixedPool.shutdown();
    }

    private static void demonstrateWorkStealingPool() throws Exception {
        System.out.println("3. Work-Stealing Pool (Lock-Free Work Stealing):");
        
        ExecutorService workStealingPool = Executors.newWorkStealingPool();
        AtomicInteger taskCounter = new AtomicInteger();
        AtomicInteger stealCounter = new AtomicInteger();
        
        List<Future<Void>> futures = new ArrayList<>();
        long startTime = System.nanoTime();

        // Create tasks with varying work loads to encourage stealing
        for (int i = 0; i < 16; i++) {
            final int taskId = i;
            final boolean heavyTask = i % 4 == 0; // Every 4th task is heavy
            
            Future<Void> future = workStealingPool.submit(() -> {
                int id = taskCounter.incrementAndGet();
                String threadName = Thread.currentThread().getName();
                
                if (heavyTask) {
                    System.out.printf("HEAVY Task-%d (id=%d) on %s - may trigger work stealing%n", 
                            taskId, id, threadName);
                    
                    // Heavy computation that takes longer
                    for (int j = 0; j < 5000000; j++) {
                        Math.sin(j * 0.001);
                    }
                } else {
                    System.out.printf("Light Task-%d (id=%d) on %s%n", taskId, id, threadName);
                    
                    // Light work
                    for (int j = 0; j < 100000; j++) {
                        Math.sqrt(j);
                    }
                }
                
                // Check if this thread might have stolen work
                if (threadName.contains("ForkJoinPool")) {
                    stealCounter.incrementAndGet();
                }
                
                return null;
            });
            futures.add(future);
        }

        // Wait for completion
        for (Future<Void> future : futures) {
            future.get();
        }

        long endTime = System.nanoTime();
        System.out.printf("WorkStealingPool: Time=%.2fms, Potential steals=%d%n", 
                (endTime - startTime) / 1_000_000.0, stealCounter.get());

        workStealingPool.shutdown();
    }
}

// Custom task that can demonstrate work stealing behavior
class StealableTask implements Runnable {
    private final int taskId;
    private final int workAmount;
    private static final AtomicInteger executedCount = new AtomicInteger();

    StealableTask(int taskId, int workAmount) {
        this.taskId = taskId;
        this.workAmount = workAmount;
    }

    @Override
    public void run() {
        String threadName = Thread.currentThread().getName();
        System.out.printf("StealableTask-%d executing on %s (work=%d)%n", taskId, threadName, workAmount);
        
        // Simulate work
        double result = 0;
        for (int i = 0; i < workAmount; i++) {
            result += Math.sin(i * 0.001);
        }
        
        int completed = executedCount.incrementAndGet();
        if (completed % 5 == 0) {
            System.out.printf("  Progress: %d tasks completed%n", completed);
        }
    }

    public static int getExecutedCount() {
        return executedCount.get();
    }

    public static void resetCounter() {
        executedCount.set(0);
    }
}