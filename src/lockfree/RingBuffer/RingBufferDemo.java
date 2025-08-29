package lockfree.RingBuffer;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class RingBufferDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== LOCK-FREE RING BUFFER DEMO ===");
        System.out.println("Ultra-low latency message passing...\n");

        LockFreeRingBuffer buffer = new LockFreeRingBuffer(1024);
        int numProducers = 3;
        int numConsumers = 2;
        int messagesPerProducer = 1000;

        AtomicLong produced = new AtomicLong();
        AtomicLong consumed = new AtomicLong();
        AtomicLong failed = new AtomicLong();

        ExecutorService executor = Executors.newFixedThreadPool(numProducers + numConsumers);
        CountDownLatch latch = new CountDownLatch(numProducers + numConsumers);

        for (int i = 0; i < numProducers; i++) {
            final int producerId = i;
            executor.submit(() -> {
                for (int j = 0; j < messagesPerProducer; j++) {
                    String msg = "P" + producerId + "-M" + j;
                    while (!buffer.offer(msg)) {
                        failed.incrementAndGet();
                        Thread.yield();
                    }
                    produced.incrementAndGet();
                }
                latch.countDown();
            });
        }

        for (int i = 0; i < numConsumers; i++) {
            executor.submit(() -> {
                while (consumed.get() < numProducers * messagesPerProducer) {
                    Object msg = buffer.poll();
                    if (msg != null) {
                        consumed.incrementAndGet();
                    } else {
                        Thread.yield();
                    }
                }
                latch.countDown();
            });
        }

        latch.await();
        executor.shutdown();

        System.out.printf("Produced: %d, Consumed: %d, Retries: %d%n",
                produced.get(), consumed.get(), failed.get());
                
        System.out.println("\nDemo completed - Lock-free ring buffer for ultra-low latency!");
    }
}

class LockFreeRingBuffer {
    private final int capacity;
    private final Object[] buffer;
    private final AtomicLong writePosition = new AtomicLong(-1);
    private final AtomicLong readPosition = new AtomicLong(0);

    LockFreeRingBuffer(int capacity) {
        this.capacity = Integer.highestOneBit(capacity);
        this.buffer = new Object[this.capacity];
    }

    boolean offer(Object item) {
        long currentWrite = writePosition.get();
        long nextWrite = currentWrite + 1;

        if (nextWrite - readPosition.get() > capacity) {
            return false;
        }

        if (writePosition.compareAndSet(currentWrite, nextWrite)) {
            int index = (int) (nextWrite & (capacity - 1));
            buffer[index] = item;
            return true;
        }

        return false;
    }

    Object poll() {
        long currentRead = readPosition.get();

        if (currentRead > writePosition.get()) {
            return null;
        }

        if (readPosition.compareAndSet(currentRead, currentRead + 1)) {
            int index = (int) (currentRead & (capacity - 1));
            Object item = buffer[index];
            buffer[index] = null;
            return item;
        }

        return null;
    }
    
    int size() {
        long write = writePosition.get();
        long read = readPosition.get();
        return (int) Math.max(0, write - read + 1);
    }
}