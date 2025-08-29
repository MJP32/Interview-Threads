package lockfree.ThreadPoolDemo;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Supplier;

public class LockFreeThreadPoolDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== LOCK-FREE THREAD POOL IMPLEMENTATIONS ===");
        System.out.println("All implementations use lock-free algorithms\n");

        demonstrateLockFreeForkJoin();
        demonstrateLockFreeFixedPool();
        demonstrateLockFreeWorkStealing();

        System.out.println("\nDemo completed - All pools are truly lock-free!");
    }

    private static void demonstrateLockFreeForkJoin() throws Exception {
        System.out.println("1. Lock-Free Fork-Join Pool:");
        
        LockFreeForkJoinPool pool = new LockFreeForkJoinPool(4);
        AtomicInteger taskCounter = new AtomicInteger();
        
        List<LockFreeFuture<Integer>> futures = new ArrayList<>();
        long startTime = System.nanoTime();

        for (int i = 0; i < 20; i++) {
            final int taskId = i;
            LockFreeFuture<Integer> future = pool.submit(() -> {
                int id = taskCounter.incrementAndGet();
                System.out.printf("LF-ForkJoin Task-%d (id=%d) running on %s%n", 
                        taskId, id, Thread.currentThread().getName());
                
                int result = 0;
                for (int j = 0; j < 1000000; j++) {
                    result += j % 100;
                }
                
                return result;
            });
            futures.add(future);
        }

        // Non-blocking result collection
        int totalResult = 0;
        for (LockFreeFuture<Integer> future : futures) {
            Integer result;
            while ((result = future.getNonBlocking()) == null) {
                Thread.yield(); // Non-blocking wait
            }
            totalResult += result;
        }

        long endTime = System.nanoTime();
        System.out.printf("Lock-Free ForkJoin: Total result=%d, Time=%.2fms%n%n", 
                totalResult, (endTime - startTime) / 1_000_000.0);

        pool.shutdown();
    }

    private static void demonstrateLockFreeFixedPool() throws Exception {
        System.out.println("2. Lock-Free Fixed Thread Pool:");
        
        LockFreeFixedThreadPool pool = new LockFreeFixedThreadPool(4);
        AtomicInteger taskCounter = new AtomicInteger();
        
        List<LockFreeFuture<Integer>> futures = new ArrayList<>();
        long startTime = System.nanoTime();

        for (int i = 0; i < 20; i++) {
            final int taskId = i;
            LockFreeFuture<Integer> future = pool.submit(() -> {
                int id = taskCounter.incrementAndGet();
                System.out.printf("LF-Fixed Task-%d (id=%d) running on %s%n", 
                        taskId, id, Thread.currentThread().getName());
                
                int result = 0;
                for (int j = 0; j < 1000000; j++) {
                    result += j % 100;
                }
                
                return result;
            });
            futures.add(future);
        }

        int totalResult = 0;
        for (LockFreeFuture<Integer> future : futures) {
            Integer result;
            while ((result = future.getNonBlocking()) == null) {
                Thread.yield();
            }
            totalResult += result;
        }

        long endTime = System.nanoTime();
        System.out.printf("Lock-Free Fixed Pool: Total result=%d, Time=%.2fms%n%n", 
                totalResult, (endTime - startTime) / 1_000_000.0);

        pool.shutdown();
    }

    private static void demonstrateLockFreeWorkStealing() throws Exception {
        System.out.println("3. Lock-Free Work-Stealing Pool:");
        
        LockFreeWorkStealingPool pool = new LockFreeWorkStealingPool(4);
        AtomicInteger taskCounter = new AtomicInteger();
        AtomicInteger stealCounter = new AtomicInteger();
        
        List<LockFreeFuture<Void>> futures = new ArrayList<>();
        long startTime = System.nanoTime();

        for (int i = 0; i < 16; i++) {
            final int taskId = i;
            final boolean heavyTask = i % 4 == 0;
            
            LockFreeFuture<Void> future = pool.submit(() -> {
                int id = taskCounter.incrementAndGet();
                String threadName = Thread.currentThread().getName();
                
                if (heavyTask) {
                    System.out.printf("HEAVY Task-%d (id=%d) on %s%n", 
                            taskId, id, threadName);
                    
                    for (int j = 0; j < 5000000; j++) {
                        Math.sin(j * 0.001);
                    }
                } else {
                    System.out.printf("Light Task-%d (id=%d) on %s%n", taskId, id, threadName);
                    
                    for (int j = 0; j < 100000; j++) {
                        Math.sqrt(j);
                    }
                }
                
                if (pool.wasWorkStolen()) {
                    stealCounter.incrementAndGet();
                }
                
                return null;
            });
            futures.add(future);
        }

        for (LockFreeFuture<Void> future : futures) {
            while (future.getNonBlocking() == null) {
                Thread.yield();
            }
        }

        long endTime = System.nanoTime();
        System.out.printf("Lock-Free Work-Stealing: Time=%.2fms, Work steals detected=%d%n", 
                (endTime - startTime) / 1_000_000.0, stealCounter.get());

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

// Lock-free queue implementation using Michael & Scott algorithm
class LockFreeQueue<T> {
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
    
    LockFreeQueue() {
        Node<T> dummy = new Node<>(null);
        head = new AtomicReference<>(dummy);
        tail = new AtomicReference<>(dummy);
    }
    
    void enqueue(T item) {
        Node<T> newNode = new Node<>(item);
        while (true) {
            Node<T> last = tail.get();
            Node<T> next = last.next.get();
            
            if (last == tail.get()) {
                if (next == null) {
                    if (last.next.compareAndSet(null, newNode)) {
                        tail.compareAndSet(last, newNode);
                        return;
                    }
                } else {
                    tail.compareAndSet(last, next);
                }
            }
        }
    }
    
    T dequeue() {
        while (true) {
            Node<T> first = head.get();
            Node<T> last = tail.get();
            Node<T> next = first.next.get();
            
            if (first == head.get()) {
                if (first == last) {
                    if (next == null) return null;
                    tail.compareAndSet(last, next);
                } else {
                    T item = next.item.get();
                    if (head.compareAndSet(first, next)) {
                        return item;
                    }
                }
            }
        }
    }
}

// Lock-free work-stealing deque
class WorkStealingDeque<T> {
    private final AtomicReferenceArray<T> items;
    private final AtomicInteger top = new AtomicInteger(0);
    private final AtomicInteger bottom = new AtomicInteger(0);
    private final int capacity;
    
    WorkStealingDeque(int capacity) {
        this.capacity = capacity;
        this.items = new AtomicReferenceArray<>(capacity);
    }
    
    void push(T item) {
        int b = bottom.get();
        items.set(b % capacity, item);
        bottom.set(b + 1);
    }
    
    T pop() {
        int b = bottom.get() - 1;
        bottom.set(b);
        
        int t = top.get();
        if (b < t) {
            bottom.set(t);
            return null;
        }
        
        T item = items.get(b % capacity);
        
        if (b == t) {
            if (!top.compareAndSet(t, t + 1)) {
                bottom.set(t + 1);
                return null;
            }
            bottom.set(t + 1);
        }
        
        return item;
    }
    
    T steal() {
        int t = top.get();
        int b = bottom.get();
        
        if (t >= b) return null;
        
        T item = items.get(t % capacity);
        if (!top.compareAndSet(t, t + 1)) {
            return null;
        }
        
        return item;
    }
}

// Base class for lock-free thread pools
abstract class LockFreeThreadPool {
    protected final Worker[] workers;
    protected final AtomicBoolean shutdown = new AtomicBoolean(false);
    protected final AtomicLong stealCount = new AtomicLong(0);
    
    protected LockFreeThreadPool(int numThreads) {
        workers = new Worker[numThreads];
    }
    
    protected void initializeWorkers() {
        for (int i = 0; i < workers.length; i++) {
            workers[i] = createWorker(i);
            workers[i].start();
        }
    }
    
    protected abstract Worker createWorker(int index);
    
    void shutdown() {
        shutdown.set(true);
        for (Worker w : workers) {
            w.interrupt();
        }
    }
    
    boolean wasWorkStolen() {
        return stealCount.get() > 0;
    }
    
    protected abstract class Worker extends Thread {
        protected final int index;
        
        Worker(int index) {
            this.index = index;
            setName("LF-Worker-" + index);
        }
    }
}

// Lock-free Fork-Join pool implementation
class LockFreeForkJoinPool extends LockFreeThreadPool {
    protected final WorkStealingDeque<Runnable>[] queues;
    
    @SuppressWarnings("unchecked")
    LockFreeForkJoinPool(int numThreads) {
        super(numThreads);
        queues = new WorkStealingDeque[numThreads];
        for (int i = 0; i < numThreads; i++) {
            queues[i] = new WorkStealingDeque<>(1024);
        }
        // Start workers after initialization
        initializeWorkers();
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
        
        // Submit to random worker's queue
        int target = ThreadLocalRandom.current().nextInt(workers.length);
        queues[target].push(wrapper);
        
        return future;
    }
    
    @Override
    protected Worker createWorker(int index) {
        return new ForkJoinWorker(index);
    }
    
    class ForkJoinWorker extends Worker {
        ForkJoinWorker(int index) {
            super(index);
        }
        
        @Override
        public void run() {
            while (!shutdown.get()) {
                Runnable task = queues[index].pop();
                
                if (task == null) {
                    // Try to steal from other queues
                    task = trySteal();
                }
                
                if (task != null) {
                    task.run();
                } else {
                    Thread.yield();
                }
            }
        }
        
        private Runnable trySteal() {
            for (int i = 0; i < queues.length; i++) {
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

// Lock-free fixed thread pool implementation
class LockFreeFixedThreadPool extends LockFreeThreadPool {
    private final LockFreeQueue<Runnable> queue = new LockFreeQueue<>();
    
    LockFreeFixedThreadPool(int numThreads) {
        super(numThreads);
        initializeWorkers();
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
    
    @Override
    protected Worker createWorker(int index) {
        return new FixedWorker(index);
    }
    
    class FixedWorker extends Worker {
        FixedWorker(int index) {
            super(index);
        }
        
        @Override
        public void run() {
            while (!shutdown.get()) {
                Runnable task = queue.dequeue();
                
                if (task != null) {
                    task.run();
                } else {
                    Thread.yield();
                }
            }
        }
    }
}

// Lock-free work-stealing pool implementation  
class LockFreeWorkStealingPool extends LockFreeForkJoinPool {
    LockFreeWorkStealingPool(int numThreads) {
        super(numThreads);
    }
    
    // Inherits all functionality from LockFreeForkJoinPool
    // as work-stealing is the same mechanism
}