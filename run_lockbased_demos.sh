#!/bin/bash

echo "🔒 === LOCK-BASED PATTERNS DEMO SUITE ==="
echo "Patterns that use EXPLICIT LOCKS or BLOCKING synchronization"
echo ""

# Compile all Java files
echo "Compiling lock-based demos..."
javac src/lockbased/*/*.java

if [ $? -ne 0 ]; then
    echo "❌ Compilation failed!"
    exit 1
fi
echo "✅ Compilation successful!"
echo ""

# Array of lock-based demos
demos=(
    "lockbased.Synchronization.SynchronizationDemo:Synchronization (synchronized blocks)"
    "lockbased.CopyOnWrite.CopyOnWriteDemo:Copy-On-Write (synchronized methods)"
    "lockbased.ReadWriteLockDemo.ReadWriteLockDemo:Read/Write Locks (ReentrantReadWriteLock)"
    "lockbased.BarrierDemo.BarrierDemo:Barriers (CountDownLatch, CyclicBarrier, Phaser)"
    "lockbased.SemaphoreDemo.SemaphoreDemo:Semaphores (resource pool management)"
    "lockbased.StampedLockDemo.StampedLockDemo:Stamped Locks (optimistic reads, still locks)"
    "lockbased.OptimisticLocking.OptimisticLockingDemo:Optimistic Locking (ConcurrentHashMap uses locks)"
)

# Run each demo
for demo_info in "${demos[@]}"; do
    IFS=':' read -r demo_class demo_name <<< "$demo_info"
    echo "🔒 ----------------------------------------"
    echo "🔒 Running: $demo_name"
    echo "🔒 ----------------------------------------"
    java -cp src "$demo_class"
    echo ""
    echo "Press Enter to continue to next lock-based demo..."
    read
done

echo "🔒 All lock-based demos completed!"
echo "🔒 These patterns use locks/blocking for thread coordination!"