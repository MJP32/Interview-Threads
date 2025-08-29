package lockfree.LockFreeWorkStealing;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Supplier;

public class LockFreeWorkStealingDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== LOCK-FREE WORK-STEALING POOL DEMO ===");
        System.out.println("Enhanced work-stealing with steal detection and load balancing\n");

        demonstrateStealDetection();
        demonstrateLoadBalancing();
        demonstrateStealingEfficiency();

        System.out.println("\nDemo completed - Work-stealing pool optimally distributes load!");
    }

    private static void demonstrateStealDetection() throws Exception {
        System.out.println("1. Work-Steal Detection and Monitoring:");
        
        LockFreeWorkStealingPool pool = new LockFreeWorkStealingPool(4);
        
        // Create uneven workload to force stealing
        List<LockFreeFuture<String>> futures = new ArrayList<>();
        
        // Submit many tasks to worker 0's queue initially
        for (int i = 0; i < 12; i++) {
            final int taskId = i;
            final boolean isLongTask = i < 4; // First 4 tasks are long
            
            LockFreeFuture<String> future = pool.submitToWorker(0, () -> {
                String threadName = Thread.currentThread().getName();
                
                if (isLongTask) {
                    System.out.printf("LONG Task-%d starting on %s (will cause stealing)%n", 
                            taskId, threadName);
                    
                    // Long computation to block worker 0
                    for (int j = 0; j < 2000000; j++) {
                        Math.sin(j * 0.001);
                    }
                    
                    System.out.printf("LONG Task-%d completed on %s%n", taskId, threadName);
                    return "LONG-" + taskId;
                } else {
                    System.out.printf("Quick Task-%d on %s (likely stolen)%n", taskId, threadName);
                    
                    // Quick task
                    for (int j = 0; j < 50000; j++) {
                        Math.sqrt(j);
                    }
                    
                    return "Quick-" + taskId;
                }
            });
            futures.add(future);
        }

        // Collect results and show steal statistics
        List<String> results = new ArrayList<>();
        for (LockFreeFuture<String> future : futures) {
            String result;
            while ((result = future.getNonBlocking()) == null) {
                Thread.yield();
            }
            results.add(result);
        }
        
        pool.printStealStatistics();
        System.out.println();

        pool.shutdown();
    }

    private static void demonstrateLoadBalancing() throws Exception {
        System.out.println("2. Automatic Load Balancing:");
        
        LockFreeWorkStealingPool pool = new LockFreeWorkStealingPool(3);
        AtomicInteger[] workerTaskCounts = new AtomicInteger[3];
        for (int i = 0; i < 3; i++) {
            workerTaskCounts[i] = new AtomicInteger(0);
        }
        
        // Submit tasks and see how they get distributed
        List<LockFreeFuture<Integer>> futures = new ArrayList<>();
        
        for (int i = 0; i < 15; i++) {
            final int taskId = i;
            // Vary task complexity
            final int workAmount = (i % 3 == 0) ? 1000000 : 100000;
            
            LockFreeFuture<Integer> future = pool.submit(() -> {
                String threadName = Thread.currentThread().getName();
                
                // Extract worker number from thread name
                int workerNum = Integer.parseInt(threadName.substring(threadName.lastIndexOf("-") + 1));
                workerTaskCounts[workerNum].incrementAndGet();
                
                System.out.printf("Task-%d (work=%d) executing on %s%n", 
                        taskId, workAmount, threadName);
                
                // Variable work
                int result = 0;
                for (int j = 0; j < workAmount; j++) {
                    result += j % 100;
                }
                
                return result;
            });
            futures.add(future);
        }

        // Wait for completion and show load distribution
        int totalResult = 0;
        for (LockFreeFuture<Integer> future : futures) {
            Integer result;
            while ((result = future.getNonBlocking()) == null) {
                Thread.yield();
            }
            totalResult += result;
        }
        
        System.out.println("Load distribution across workers:");
        for (int i = 0; i < 3; i++) {
            System.out.printf("Worker-%d: %d tasks%n", i, workerTaskCounts[i].get());
        }
        
        pool.printStealStatistics();
        System.out.printf("Total result: %d%n%n", totalResult);

        pool.shutdown();
    }

    private static void demonstrateStealingEfficiency() throws Exception {
        System.out.println("3. Work-Stealing Efficiency Analysis:");
        
        LockFreeWorkStealingPool pool = new LockFreeWorkStealingPool(4);
        
        long startTime = System.nanoTime();
        
        // Create a scenario that maximally benefits from work-stealing
        List<LockFreeFuture<Long>> futures = new ArrayList<>();
        
        // Mix of CPU-intensive and I/O-like tasks
        for (int i = 0; i < 20; i++) {
            final int taskId = i;
            final TaskType taskType = TaskType.values()[i % TaskType.values().length];
            
            LockFreeFuture<Long> future = pool.submit(() -> {
                String threadName = Thread.currentThread().getName();
                System.out.printf("%s Task-%d starting on %s%n", taskType, taskId, threadName);
                
                long result = 0;
                switch (taskType) {
                    case CPU_INTENSIVE:
                        // Heavy CPU work
                        for (int j = 0; j < 3000000; j++) {
                            result += (long) Math.sin(j * 0.001);
                        }
                        break;
                        
                    case IO_SIMULATION:
                        // Simulate I/O wait
                        try { Thread.sleep(200); } catch (InterruptedException e) {}
                        result = taskId * 1000L;
                        break;
                        
                    case MIXED:
                        // Mixed workload
                        for (int j = 0; j < 500000; j++) {
                            result += j % 1000;
                        }
                        try { Thread.sleep(50); } catch (InterruptedException e) {}
                        break;
                        
                    case QUICK:
                        // Quick task that benefits from stealing
                        for (int j = 0; j < 10000; j++) {
                            result += j;
                        }
                        break;
                }
                
                System.out.printf("%s Task-%d completed on %s%n", taskType, taskId, threadName);
                return result;
            });
            futures.add(future);
        }

        // Collect results
        long totalResult = 0;
        for (LockFreeFuture<Long> future : futures) {
            Long result;
            while ((result = future.getNonBlocking()) == null) {
                Thread.yield();
            }
            totalResult += result;
        }
        
        long endTime = System.nanoTime();
        double duration = (endTime - startTime) / 1_000_000.0;
        
        System.out.printf("Mixed workload completed in %.2f ms%n", duration);
        System.out.printf("Total computation result: %d%n", totalResult);
        
        pool.printDetailedStatistics();

        pool.shutdown();
    }

    enum TaskType {
        CPU_INTENSIVE, IO_SIMULATION, MIXED, QUICK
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

// Enhanced work-stealing deque with statistics
class EnhancedWorkStealingDeque<T> {
    private final AtomicReferenceArray<T> items;
    private final AtomicInteger top = new AtomicInteger(0);
    private final AtomicInteger bottom = new AtomicInteger(0);
    private final AtomicLong pushCount = new AtomicLong(0);
    private final AtomicLong popCount = new AtomicLong(0);
    private final AtomicLong stealAttempts = new AtomicLong(0);
    private final AtomicLong successfulSteals = new AtomicLong(0);
    private final int capacity;
    
    EnhancedWorkStealingDeque(int capacity) {
        this.capacity = Integer.highestOneBit(capacity);
        this.items = new AtomicReferenceArray<>(this.capacity);
    }
    
    void push(T item) {
        int b = bottom.get();
        items.set(b & (capacity - 1), item);
        bottom.set(b + 1);
        pushCount.incrementAndGet();
    }
    
    T pop() {
        int b = bottom.get() - 1;
        bottom.set(b);
        
        int t = top.get();
        if (b < t) {
            bottom.set(t);
            return null;
        }
        
        T item = items.get(b & (capacity - 1));
        
        if (b == t) {
            if (!top.compareAndSet(t, t + 1)) {
                bottom.set(t + 1);
                return null;
            }
            bottom.set(t + 1);
        }
        
        if (item != null) {
            popCount.incrementAndGet();
        }
        return item;
    }
    
    T steal() {
        stealAttempts.incrementAndGet();
        
        int t = top.get();
        int b = bottom.get();
        
        if (t >= b) return null;
        
        T item = items.get(t & (capacity - 1));
        if (!top.compareAndSet(t, t + 1)) {
            return null;
        }
        
        if (item != null) {
            successfulSteals.incrementAndGet();
        }
        return item;
    }
    
    int size() {
        return Math.max(0, bottom.get() - top.get());
    }
    
    // Statistics methods
    long getPushCount() { return pushCount.get(); }
    long getPopCount() { return popCount.get(); }
    long getStealAttempts() { return stealAttempts.get(); }
    long getSuccessfulSteals() { return successfulSteals.get(); }
    double getStealSuccessRate() {
        long attempts = stealAttempts.get();
        return attempts == 0 ? 0.0 : (double) successfulSteals.get() / attempts;
    }
}

// Enhanced work-stealing pool with detailed statistics
class LockFreeWorkStealingPool {
    private final EnhancedWorkStealingDeque<Runnable>[] queues;
    private final Worker[] workers;
    private final AtomicBoolean shutdown = new AtomicBoolean(false);
    private final AtomicLong totalStealCount = new AtomicLong(0);
    private final AtomicLong totalTaskCount = new AtomicLong(0);
    private final int numThreads;
    
    @SuppressWarnings("unchecked")
    LockFreeWorkStealingPool(int numThreads) {
        this.numThreads = numThreads;
        this.queues = new EnhancedWorkStealingDeque[numThreads];
        this.workers = new Worker[numThreads];
        
        // Initialize queues
        for (int i = 0; i < numThreads; i++) {
            queues[i] = new EnhancedWorkStealingDeque<>(1024);
        }
        
        // Start workers
        for (int i = 0; i < numThreads; i++) {
            workers[i] = new Worker(i);
            workers[i].start();
        }
    }
    
    <T> LockFreeFuture<T> submit(Supplier<T> task) {
        return submitToWorker(ThreadLocalRandom.current().nextInt(numThreads), task);
    }
    
    <T> LockFreeFuture<T> submitToWorker(int workerId, Supplier<T> task) {
        LockFreeFuture<T> future = new LockFreeFuture<>();
        Runnable wrapper = () -> {
            try {
                T result = task.get();
                future.complete(result);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        };
        
        queues[workerId].push(wrapper);
        totalTaskCount.incrementAndGet();
        
        return future;
    }
    
    void shutdown() {
        shutdown.set(true);
        for (Worker w : workers) {
            w.interrupt();
        }
    }
    
    void printStealStatistics() {
        System.out.println("Work-Stealing Statistics:");
        long totalSteals = 0;
        long totalStealAttempts = 0;
        
        for (int i = 0; i < numThreads; i++) {
            EnhancedWorkStealingDeque<Runnable> queue = queues[i];
            long steals = queue.getSuccessfulSteals();
            long attempts = queue.getStealAttempts();
            totalSteals += steals;
            totalStealAttempts += attempts;
            
            System.out.printf("Worker-%d: %d steals from %d attempts (%.1f%% success)%n", 
                    i, steals, attempts, queue.getStealSuccessRate() * 100);
        }
        
        System.out.printf("Total: %d steals from %d attempts (%.1f%% success)%n", 
                totalSteals, totalStealAttempts, 
                totalStealAttempts == 0 ? 0.0 : (double) totalSteals / totalStealAttempts * 100);
    }
    
    void printDetailedStatistics() {
        System.out.println("Detailed Work-Stealing Statistics:");
        
        for (int i = 0; i < numThreads; i++) {
            EnhancedWorkStealingDeque<Runnable> queue = queues[i];
            System.out.printf("Queue-%d: pushed=%d, popped=%d, stolen_from=%d, queue_size=%d%n", 
                    i, queue.getPushCount(), queue.getPopCount(), 
                    queue.getSuccessfulSteals(), queue.size());
        }
        
        System.out.printf("Total tasks processed: %d%n", totalTaskCount.get());
        System.out.printf("Total steals: %d%n", totalStealCount.get());
        
        double stealRatio = totalTaskCount.get() == 0 ? 0.0 : 
                (double) totalStealCount.get() / totalTaskCount.get();
        System.out.printf("Steal ratio: %.2f%% (lower is better for balanced load)%n", stealRatio * 100);
    }
    
    class Worker extends Thread {
        private final int index;
        private final AtomicLong localStealCount = new AtomicLong(0);
        
        Worker(int index) {
            this.index = index;
            setName("WorkStealing-Worker-" + index);
        }
        
        @Override
        public void run() {
            while (!shutdown.get()) {
                Runnable task = queues[index].pop();
                
                if (task == null) {
                    task = tryStealWork();
                }
                
                if (task != null) {
                    try {
                        task.run();
                    } catch (Exception e) {
                        System.err.println("Task execution error: " + e.getMessage());
                    }
                } else {
                    Thread.yield();
                }
            }
        }
        
        private Runnable tryStealWork() {
            // Try to steal from other workers' queues
            // Use round-robin starting from a random position to avoid bias
            int start = ThreadLocalRandom.current().nextInt(numThreads);
            
            for (int i = 0; i < numThreads; i++) {
                int target = (start + i) % numThreads;
                
                if (target != index) {
                    Runnable task = queues[target].steal();
                    if (task != null) {
                        localStealCount.incrementAndGet();
                        totalStealCount.incrementAndGet();
                        return task;
                    }
                }
            }
            
            return null;
        }
        
        long getStealCount() {
            return localStealCount.get();
        }
    }
}