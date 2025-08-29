package lockfree.LockFreeFixedPool;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Supplier;

public class LockFreeFixedPoolDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== LOCK-FREE FIXED THREAD POOL DEMO ===");
        System.out.println("Michael & Scott lock-free queue algorithm\n");

        demonstrateFIFOOrdering();
        demonstrateHighThroughput();
        demonstrateQueueBehavior();

        System.out.println("\nDemo completed - Fixed pool uses Michael & Scott lock-free queue!");
    }

    private static void demonstrateFIFOOrdering() throws Exception {
        System.out.println("1. FIFO Ordering Guarantee:");
        
        LockFreeFixedThreadPool pool = new LockFreeFixedThreadPool(2); // Only 2 workers
        
        // Submit tasks with delays to show FIFO ordering
        for (int i = 0; i < 10; i++) {
            final int taskId = i;
            pool.submit(() -> {
                System.out.printf("Executing Task-%d on %s (FIFO order)%n", 
                        taskId, Thread.currentThread().getName());
                
                // Small delay to make ordering visible
                try { Thread.sleep(100); } catch (InterruptedException e) {}
                return taskId;
            });
            
            // Small delay between submissions
            Thread.sleep(50);
        }

        Thread.sleep(2000); // Let all tasks complete
        
        System.out.printf("Queue operations: %d enqueues, %d dequeues%n%n", 
                pool.getEnqueueCount(), pool.getDequeueCount());

        pool.shutdown();
    }

    private static void demonstrateHighThroughput() throws Exception {
        System.out.println("2. High-Throughput Performance Test:");
        
        LockFreeFixedThreadPool pool = new LockFreeFixedThreadPool(4);
        AtomicInteger taskCounter = new AtomicInteger();
        
        int numTasks = 10000;
        long startTime = System.nanoTime();
        
        List<LockFreeFuture<Integer>> futures = new ArrayList<>();
        
        // Submit many lightweight tasks to test throughput
        for (int i = 0; i < numTasks; i++) {
            final int taskId = i;
            LockFreeFuture<Integer> future = pool.submit(() -> {
                int id = taskCounter.incrementAndGet();
                
                // Lightweight computation
                int result = 0;
                for (int j = 0; j < 1000; j++) {
                    result += j % 10;
                }
                
                return result;
            });
            futures.add(future);
        }

        // Non-blocking result collection
        int completedTasks = 0;
        long totalResult = 0;
        
        while (completedTasks < numTasks) {
            for (LockFreeFuture<Integer> future : futures) {
                Integer result = future.getNonBlocking();
                if (result != null) {
                    totalResult += result;
                    completedTasks++;
                }
            }
            if (completedTasks < numTasks) {
                Thread.yield();
            }
        }

        long endTime = System.nanoTime();
        double duration = (endTime - startTime) / 1_000_000.0; // ms
        
        System.out.printf("Processed %d tasks in %.2f ms%n", numTasks, duration);
        System.out.printf("Throughput: %.0f tasks/second%n", numTasks / (duration / 1000.0));
        System.out.printf("Queue operations: %d enqueues, %d dequeues%n", 
                pool.getEnqueueCount(), pool.getDequeueCount());
        System.out.printf("Total result: %d%n%n", totalResult);

        pool.shutdown();
    }

    private static void demonstrateQueueBehavior() throws Exception {
        System.out.println("3. Lock-Free Queue Behavior Under Contention:");
        
        LockFreeFixedThreadPool pool = new LockFreeFixedThreadPool(6);
        AtomicInteger contendingProducers = new AtomicInteger(0);
        AtomicInteger contendingConsumers = new AtomicInteger(0);
        
        // Submit tasks that will create contention
        List<LockFreeFuture<String>> futures = new ArrayList<>();
        
        for (int i = 0; i < 20; i++) {
            final int taskId = i;
            final boolean slowTask = i % 3 == 0; // Every 3rd task is slow
            
            LockFreeFuture<String> future = pool.submit(() -> {
                if (slowTask) {
                    contendingProducers.incrementAndGet();
                    
                    System.out.printf("SLOW Task-%d starting on %s (creating queue contention)%n", 
                            taskId, Thread.currentThread().getName());
                    
                    // Slow task to create consumer contention
                    try { Thread.sleep(200); } catch (InterruptedException e) {}
                    
                    System.out.printf("SLOW Task-%d completed on %s%n", 
                            taskId, Thread.currentThread().getName());
                    
                    return "SLOW-" + taskId;
                } else {
                    contendingConsumers.incrementAndGet();
                    
                    System.out.printf("Fast Task-%d on %s%n", 
                            taskId, Thread.currentThread().getName());
                    
                    // Fast task
                    for (int j = 0; j < 10000; j++) {
                        Math.sqrt(j);
                    }
                    
                    return "Fast-" + taskId;
                }
            });
            futures.add(future);
        }

        // Collect results showing how lock-free queue handles contention
        List<String> results = new ArrayList<>();
        for (LockFreeFuture<String> future : futures) {
            String result;
            while ((result = future.getNonBlocking()) == null) {
                Thread.yield();
            }
            results.add(result);
        }
        
        System.out.println("Execution completed despite contention:");
        System.out.printf("Slow tasks: %d, Fast tasks: %d%n", 
                contendingProducers.get(), contendingConsumers.get());
        System.out.printf("Queue operations: %d enqueues, %d dequeues%n", 
                pool.getEnqueueCount(), pool.getDequeueCount());
        System.out.printf("Results collected: %d%n", results.size());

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

// Michael & Scott lock-free queue implementation
class MichaelScottQueue<T> {
    private static class Node<T> {
        final AtomicReference<T> item;
        final AtomicReference<Node<T>> next;
        
        Node(T item) {
            this.item = new AtomicReference<>(item);
            this.next = new AtomicReference<>(null);
        }
    }
    
    private final AtomicReference<Node<T>> head;
    private final AtomicReference<Node<T>> tail;
    private final AtomicLong enqueueCount = new AtomicLong(0);
    private final AtomicLong dequeueCount = new AtomicLong(0);
    
    MichaelScottQueue() {
        Node<T> dummy = new Node<>(null);
        head = new AtomicReference<>(dummy);
        tail = new AtomicReference<>(dummy);
    }
    
    // Lock-free enqueue operation
    void enqueue(T item) {
        Node<T> newNode = new Node<>(item);
        
        while (true) {
            Node<T> last = tail.get();
            Node<T> next = last.next.get();
            
            // Check if tail is still pointing to the last node
            if (last == tail.get()) {
                if (next == null) {
                    // Try to append new node to the end
                    if (last.next.compareAndSet(null, newNode)) {
                        // Successfully appended, now move tail
                        tail.compareAndSet(last, newNode);
                        enqueueCount.incrementAndGet();
                        return;
                    }
                } else {
                    // Tail is lagging, help move it forward
                    tail.compareAndSet(last, next);
                }
            }
        }
    }
    
    // Lock-free dequeue operation  
    T dequeue() {
        while (true) {
            Node<T> first = head.get();
            Node<T> last = tail.get();
            Node<T> next = first.next.get();
            
            // Check if head is still pointing to the first node
            if (first == head.get()) {
                if (first == last) {
                    if (next == null) {
                        // Queue is empty
                        return null;
                    }
                    // Tail is lagging, help move it forward
                    tail.compareAndSet(last, next);
                } else {
                    // Queue is not empty, read item
                    T item = next.item.get();
                    
                    // Try to move head to next node
                    if (head.compareAndSet(first, next)) {
                        dequeueCount.incrementAndGet();
                        return item;
                    }
                }
            }
        }
    }
    
    long getEnqueueCount() {
        return enqueueCount.get();
    }
    
    long getDequeueCount() {
        return dequeueCount.get();
    }
    
    int estimateSize() {
        return (int) Math.max(0, enqueueCount.get() - dequeueCount.get());
    }
}

// Lock-free fixed thread pool implementation
class LockFreeFixedThreadPool {
    private final MichaelScottQueue<Runnable> queue = new MichaelScottQueue<>();
    private final Worker[] workers;
    private final AtomicBoolean shutdown = new AtomicBoolean(false);
    
    LockFreeFixedThreadPool(int numThreads) {
        workers = new Worker[numThreads];
        
        // Start worker threads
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
        
        queue.enqueue(wrapper);
        return future;
    }
    
    void shutdown() {
        shutdown.set(true);
        for (Worker w : workers) {
            w.interrupt();
        }
    }
    
    long getEnqueueCount() {
        return queue.getEnqueueCount();
    }
    
    long getDequeueCount() {
        return queue.getDequeueCount();
    }
    
    int getQueueSize() {
        return queue.estimateSize();
    }
    
    class Worker extends Thread {
        private final int index;
        
        Worker(int index) {
            this.index = index;
            setName("FixedPool-Worker-" + index);
        }
        
        @Override
        public void run() {
            while (!shutdown.get()) {
                Runnable task = queue.dequeue();
                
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
    }
}