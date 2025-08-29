package lockbased.BarrierDemo;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class BarrierDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== BARRIER SYNCHRONIZATION DEMO ===");
        System.out.println("Coordinating multiple threads with barriers...\n");

        demonstrateCyclicBarrier();
        demonstrateCountDownLatch();
        demonstratePhaser();

        System.out.println("\nDemo completed - Barriers use locks internally for coordination!");
    }

    private static void demonstrateCyclicBarrier() throws Exception {
        System.out.println("1. CyclicBarrier - Multi-phase computation:");
        
        int numThreads = 4;
        CyclicBarrier barrier = new CyclicBarrier(numThreads, () -> {
            System.out.println("  *** All threads completed phase - barrier action executed ***");
        });

        AtomicInteger phaseCounter = new AtomicInteger(1);
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);

        for (int i = 0; i < numThreads; i++) {
            final int workerId = i;
            executor.submit(() -> {
                try {
                    for (int phase = 1; phase <= 3; phase++) {
                        // Simulate work
                        int workTime = 100 + (int)(Math.random() * 200);
                        System.out.printf("Worker-%d: Phase %d work (%dms)...%n", workerId, phase, workTime);
                        Thread.sleep(workTime);
                        
                        System.out.printf("Worker-%d: Completed phase %d, waiting at barrier%n", workerId, phase);
                        barrier.await(); // Wait for all threads
                        
                        System.out.printf("Worker-%d: Proceeding after barrier%n", workerId);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }

        Thread.sleep(2000); // Let it run
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println();
    }

    private static void demonstrateCountDownLatch() throws Exception {
        System.out.println("2. CountDownLatch - Service startup coordination:");
        
        int numServices = 5;
        CountDownLatch startupLatch = new CountDownLatch(numServices);
        CountDownLatch shutdownLatch = new CountDownLatch(1);

        // Start services
        for (int i = 0; i < numServices; i++) {
            final int serviceId = i;
            new Thread(() -> {
                try {
                    // Simulate service startup time
                    int startupTime = 200 + (int)(Math.random() * 300);
                    System.out.printf("Service-%d: Starting up (%dms)...%n", serviceId, startupTime);
                    Thread.sleep(startupTime);
                    
                    System.out.printf("Service-%d: Ready%n", serviceId);
                    startupLatch.countDown();
                    
                    // Wait for shutdown signal
                    shutdownLatch.await();
                    System.out.printf("Service-%d: Shutting down%n", serviceId);
                    
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "Service-" + i).start();
        }

        System.out.println("Main: Waiting for all services to start...");
        startupLatch.await();
        System.out.println("Main: All services started successfully!");

        Thread.sleep(500);
        
        System.out.println("Main: Initiating shutdown...");
        shutdownLatch.countDown();
        
        Thread.sleep(200);
        System.out.println();
    }

    private static void demonstratePhaser() throws Exception {
        System.out.println("3. Phaser - Dynamic party registration:");
        
        Phaser phaser = new Phaser(1); // Main thread registered
        
        // Start dynamic number of worker threads
        for (int i = 0; i < 3; i++) {
            final int workerId = i;
            phaser.register(); // Dynamic registration
            
            new Thread(() -> {
                try {
                    for (int phase = 0; phase < 3; phase++) {
                        System.out.printf("Worker-%d: Working on phase %d%n", workerId, phase);
                        Thread.sleep(100 + (int)(Math.random() * 200));
                        
                        System.out.printf("Worker-%d: Arriving at phase %d%n", workerId, phase);
                        phaser.arriveAndAwaitAdvance();
                        
                        System.out.printf("Worker-%d: Continuing after phase %d%n", workerId, phase);
                    }
                    
                    System.out.printf("Worker-%d: Deregistering from phaser%n", workerId);
                    phaser.arriveAndDeregister();
                    
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, "PhaserWorker-" + i).start();
        }

        // Main thread coordinates phases
        for (int phase = 0; phase < 3; phase++) {
            System.out.printf("Main: Phase %d - waiting for %d parties%n", phase, phaser.getRegisteredParties());
            phaser.arriveAndAwaitAdvance();
            System.out.printf("Main: Phase %d completed%n", phase);
        }

        // Wait for all workers to deregister
        while (phaser.getRegisteredParties() > 1) {
            Thread.sleep(50);
        }
        
        phaser.arriveAndDeregister(); // Main thread deregisters
        
        System.out.println("Main: All phases completed, phaser terminated: " + phaser.isTerminated());
    }
}