package lockfree.LockFreeForkJoin;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Supplier;

public class LockFreeForkJoinDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== LOCK-FREE FORK-JOIN POOL DEMO ===");
        System.out.println("Work-stealing deques using CAS operations\n");

        demonstrateWorkStealing();
        demonstrateParallelComputation();
        demonstrateDivideAndConquer();

        System.out.println("\nDemo completed - Fork-Join uses lock-free work-stealing deques!");
    }

    private static void demonstrateWorkStealing() throws Exception {
        System.out.println("1. Work-Stealing Behavior:");
        
        LockFreeForkJoinPool pool = new LockFreeForkJoinPool(4);
        AtomicInteger taskCounter = new AtomicInteger();
        
        List<LockFreeFuture<Integer>> futures = new ArrayList<>();

        // Create tasks with varying workloads to encourage stealing
        for (int i = 0; i < 16; i++) {
            final int taskId = i;
            final boolean heavyTask = i % 4 == 0; // Every 4th task is heavy
            
            LockFreeFuture<Integer> future = pool.submit(() -> {
                int id = taskCounter.incrementAndGet();
                String threadName = Thread.currentThread().getName();
                
                if (heavyTask) {
                    System.out.printf("HEAVY Task-%d (id=%d) on %s - may cause work stealing%n", 
                            taskId, id, threadName);
                    
                    // Heavy computation
                    int result = 0;
                    for (int j = 0; j < 5000000; j++) {
                        result += Math.sin(j * 0.001);
                    }
                    return result;
                } else {
                    System.out.printf("Light Task-%d (id=%d) on %s%n", taskId, id, threadName);
                    
                    // Light computation  
                    int result = 0;
                    for (int j = 0; j < 100000; j++) {
                        result += j % 100;
                    }
                    return result;
                }
            });
            futures.add(future);
        }

        // Non-blocking result collection
        int totalResult = 0;
        for (LockFreeFuture<Integer> future : futures) {
            Integer result;
            while ((result = future.getNonBlocking()) == null) {
                Thread.yield();
            }
            totalResult += result;
        }

        System.out.printf("Work-stealing completed. Total result: %d%n", totalResult);
        System.out.printf("Work steals detected: %d%n%n", pool.getStealCount());

        pool.shutdown();
    }

    private static void demonstrateParallelComputation() throws Exception {
        System.out.println("2. Parallel Computation Performance:");
        
        LockFreeForkJoinPool pool = new LockFreeForkJoinPool(4);
        
        long startTime = System.nanoTime();
        
        // Submit multiple parallel computations
        List<LockFreeFuture<Long>> futures = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            final int taskId = i;
            LockFreeFuture<Long> future = pool.submit(() -> {
                System.out.printf("Computing sum for range %d on %s%n", 
                        taskId, Thread.currentThread().getName());
                
                long sum = 0;
                int start = taskId * 1000000;
                int end = start + 1000000;
                
                for (int j = start; j < end; j++) {
                    sum += j;
                }
                
                return sum;
            });
            futures.add(future);
        }

        // Collect results
        long totalSum = 0;
        for (LockFreeFuture<Long> future : futures) {
            Long result;
            while ((result = future.getNonBlocking()) == null) {
                Thread.yield();
            }
            totalSum += result;
        }

        long endTime = System.nanoTime();
        
        System.out.printf("Parallel sum: %d%n", totalSum);
        System.out.printf("Time taken: %.2f ms%n", (endTime - startTime) / 1_000_000.0);
        System.out.printf("Steal count: %d%n%n", pool.getStealCount());

        pool.shutdown();
    }

    private static void demonstrateDivideAndConquer() throws Exception {
        System.out.println("3. Divide-and-Conquer Pattern:");
        
        LockFreeForkJoinPool pool = new LockFreeForkJoinPool(4);
        
        // Simulate divide-and-conquer by submitting hierarchical tasks
        System.out.println("Submitting hierarchical tasks to demonstrate work distribution:");
        
        LockFreeFuture<String> rootTask = pool.submit(() -> {
            String threadName = Thread.currentThread().getName();
            System.out.printf("Root task executing on %s%n", threadName);
            
            // Simulate spawning sub-tasks by doing work
            StringBuilder result = new StringBuilder("Root");
            for (int i = 0; i < 3; i++) {
                result.append("-Child").append(i);
                // Simulate some work
                for (int j = 0; j < 100000; j++) {
                    Math.sqrt(j);
                }
            }
            
            return result.toString();
        });

        // Submit additional tasks to show work distribution
        List<LockFreeFuture<String>> childTasks = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            final int childId = i;
            LockFreeFuture<String> childTask = pool.submit(() -> {
                String threadName = Thread.currentThread().getName();
                System.out.printf("Child-%d executing on %s%n", childId, threadName);
                
                // Simulate child work
                for (int j = 0; j < 50000; j++) {
                    Math.sin(j * 0.01);
                }
                
                return "Child-" + childId;
            });
            childTasks.add(childTask);
        }

        // Collect all results
        String rootResult;
        while ((rootResult = rootTask.getNonBlocking()) == null) {
            Thread.yield();
        }
        System.out.printf("Root result: %s%n", rootResult);

        for (int i = 0; i < childTasks.size(); i++) {
            String childResult;
            while ((childResult = childTasks.get(i).getNonBlocking()) == null) {
                Thread.yield();
            }
            System.out.printf("Child result %d: %s%n", i, childResult);
        }

        System.out.printf("Total work steals in divide-and-conquer: %d%n", pool.getStealCount());

        pool.shutdown();
    }
}

// Lock-free future implementation
class LockFreeFuture<T> {
    private static final Object PENDING = new Object();
    private final AtomicReference<Object> result = new AtomicReference<>(PENDING);
    
    void complete(T value) {
        result.compareAndSet(PENDING, value);
    }
    
    void completeExceptionally(Throwable t) {
        result.compareAndSet(PENDING, new ExceptionWrapper(t));
    }
    
    @SuppressWarnings("unchecked")
    T getNonBlocking() {
        Object r = result.get();
        if (r == PENDING) return null;
        if (r instanceof ExceptionWrapper) {
            throw new RuntimeException(((ExceptionWrapper) r).cause);
        }
        return (T) r;
    }
    
    private static class ExceptionWrapper {
        final Throwable cause;
        ExceptionWrapper(Throwable cause) { this.cause = cause; }
    }
}

// Lock-free work-stealing deque (Chase-Lev algorithm)
class WorkStealingDeque<T> {
    private final AtomicReferenceArray<T> items;
    private final AtomicInteger top = new AtomicInteger(0);
    private final AtomicInteger bottom = new AtomicInteger(0);
    private final int capacity;
    
    WorkStealingDeque(int capacity) {
        this.capacity = Integer.highestOneBit(capacity); // Ensure power of 2
        this.items = new AtomicReferenceArray<>(this.capacity);
    }
    
    // Owner thread pushes to bottom
    void push(T item) {
        int b = bottom.get();
        items.set(b & (capacity - 1), item);
        bottom.set(b + 1);
    }
    
    // Owner thread pops from bottom
    T pop() {
        int b = bottom.get() - 1;
        bottom.set(b);
        
        int t = top.get();
        if (b < t) {
            bottom.set(t);
            return null; // Empty
        }
        
        T item = items.get(b & (capacity - 1));
        
        if (b == t) {
            // Last item, race with thieves
            if (!top.compareAndSet(t, t + 1)) {
                // Lost race to thief
                bottom.set(t + 1);
                return null;
            }
            bottom.set(t + 1);
        }
        
        return item;
    }
    
    // Thief threads steal from top
    T steal() {
        int t = top.get();
        int b = bottom.get();
        
        if (t >= b) return null; // Empty
        
        T item = items.get(t & (capacity - 1));
        if (!top.compareAndSet(t, t + 1)) {
            return null; // Lost race
        }
        
        return item;
    }
    
    int size() {
        return Math.max(0, bottom.get() - top.get());
    }
}

// Lock-free Fork-Join pool implementation
class LockFreeForkJoinPool {
    private final WorkStealingDeque<Runnable>[] queues;
    private final Worker[] workers;
    private final AtomicBoolean shutdown = new AtomicBoolean(false);
    private final AtomicLong stealCount = new AtomicLong(0);
    private final int numThreads;
    
    @SuppressWarnings("unchecked")
    LockFreeForkJoinPool(int numThreads) {
        this.numThreads = numThreads;
        this.queues = new WorkStealingDeque[numThreads];
        this.workers = new Worker[numThreads];
        
        // Initialize queues first
        for (int i = 0; i < numThreads; i++) {
            queues[i] = new WorkStealingDeque<>(1024);
        }
        
        // Then start workers
        for (int i = 0; i < numThreads; i++) {
            workers[i] = new Worker(i);
            workers[i].start();
        }
    }
    
    <T> LockFreeFuture<T> submit(Supplier<T> task) {
        LockFreeFuture<T> future = new LockFreeFuture<>();
        Runnable wrapper = () -> {
            try {
                T result = task.get();
                future.complete(result);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        };
        
        // Submit to random worker's queue to balance load
        int target = ThreadLocalRandom.current().nextInt(numThreads);
        queues[target].push(wrapper);
        
        return future;
    }
    
    void shutdown() {
        shutdown.set(true);
        for (Worker w : workers) {
            w.interrupt();
        }
    }
    
    long getStealCount() {
        return stealCount.get();
    }
    
    class Worker extends Thread {
        private final int index;
        
        Worker(int index) {
            this.index = index;
            setName("ForkJoin-Worker-" + index);
        }
        
        @Override
        public void run() {
            while (!shutdown.get()) {
                // Try to get task from own queue first
                Runnable task = queues[index].pop();
                
                if (task == null) {
                    // No local work, try to steal from other queues
                    task = trySteal();
                }
                
                if (task != null) {
                    try {
                        task.run();
                    } catch (Exception e) {
                        System.err.println("Task execution error: " + e.getMessage());
                    }
                } else {
                    // No work available, yield CPU
                    Thread.yield();
                }
            }
        }
        
        private Runnable trySteal() {
            // Try to steal from all other queues
            for (int i = 0; i < numThreads; i++) {
                if (i != index) {
                    Runnable task = queues[i].steal();
                    if (task != null) {
                        stealCount.incrementAndGet();
                        return task;
                    }
                }
            }
            return null;
        }
    }
}