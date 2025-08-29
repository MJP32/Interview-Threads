package potentially_lockfree.ProducerConsumer;

import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class ProducerConsumerDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== PRODUCER-CONSUMER PATTERN DEMO ===");
        System.out.println("Market data pipeline processing...\n");

        MarketDataPipeline pipeline = new MarketDataPipeline();
        pipeline.start();

        Thread.sleep(2000);

        pipeline.stop();
        
        System.out.printf("Processed %d ticks, Queue backlog: %d%n",
                pipeline.getProcessedCount(), pipeline.getQueueSize());
                
        System.out.println("\nDemo completed - BlockingQueue coordinates producer/consumer!");
    }
}

class MarketTick {
    final String symbol;
    final double price;
    final long timestamp;

    MarketTick(String symbol, double price) {
        this.symbol = symbol;
        this.price = price;
        this.timestamp = System.currentTimeMillis();
    }
}

class MarketDataPipeline {
    private final BlockingQueue<MarketTick> queue = new LinkedBlockingQueue<>(10000);
    private final AtomicLong processedCount = new AtomicLong();
    private volatile boolean running = false;
    private Thread producer;
    private Thread consumer;

    void start() {
        running = true;

        producer = new Thread(() -> {
            Random rand = new Random();
            while (running) {
                try {
                    MarketTick tick = new MarketTick("AAPL", 150 + rand.nextGaussian());
                    queue.put(tick);
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "Producer");

        consumer = new Thread(() -> {
            while (running) {
                try {
                    MarketTick tick = queue.take();
                    processedCount.incrementAndGet();
                    // Simulate processing
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "Consumer");

        producer.start();
        consumer.start();
        
        System.out.println("Pipeline started with producer and consumer threads");
    }

    void stop() throws InterruptedException {
        running = false;
        producer.interrupt();
        consumer.interrupt();
        producer.join();
        consumer.join();
        System.out.println("Pipeline stopped");
    }

    long getProcessedCount() { 
        return processedCount.get(); 
    }
    
    int getQueueSize() { 
        return queue.size(); 
    }
}