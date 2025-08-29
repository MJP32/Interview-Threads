#!/bin/bash

echo "⚖️  === COMPREHENSIVE THREAD SAFETY PATTERNS DEMO SUITE ==="
echo "Lock-Free vs Lock-Based vs Implementation-Dependent Patterns"
echo ""

# Compile all Java files
echo "Compiling all demos..."
javac src/*/*/*/*.java

if [ $? -ne 0 ]; then
    echo "❌ Compilation failed!"
    exit 1
fi
echo "✅ Compilation successful!"
echo ""

echo "🚫 === LOCK-FREE PATTERNS ==="
echo "These patterns use NO LOCKS and rely on atomic operations, immutability, or thread isolation."
echo ""

# Lock-free demos
lockfree_demos=(
    "lockfree.Immutability.ImmutabilityDemo:Immutability Pattern"
    "lockfree.Confinement.ThreadConfinementDemo:Thread Confinement Pattern"
    "lockfree.LockFreeAtomics.LockFreeAtomicsDemo:Lock-Free Atomics Pattern"
    "lockfree.RingBuffer.RingBufferDemo:Ring Buffer Pattern"
    "lockfree.CompletableFutureDemo.CompletableFutureDemo:CompletableFuture Pattern"
    "lockfree.LockFreeForkJoin.LockFreeForkJoinDemo:Lock-Free Fork-Join Pattern"
    "lockfree.LockFreeFixedPool.LockFreeFixedPoolDemo:Lock-Free Fixed Pool Pattern"
    "lockfree.LockFreeWorkStealing.LockFreeWorkStealingDemo:Lock-Free Work-Stealing Pattern"
)

for demo_info in "${lockfree_demos[@]}"; do
    IFS=':' read -r demo_class demo_name <<< "$demo_info"
    echo "🚫 ----------------------------------------"
    echo "🚫 $demo_name (LOCK-FREE)"
    echo "🚫 ----------------------------------------"
    java -cp src "$demo_class"
    echo ""
    echo "Press Enter to continue..."
    read
done

echo ""
echo "🔒 === LOCK-BASED PATTERNS ==="
echo "These patterns use EXPLICIT LOCKS or BLOCKING synchronization."
echo ""

# Lock-based demos
lockbased_demos=(
    "lockbased.Synchronization.SynchronizationDemo:Synchronization Pattern"
    "lockbased.CopyOnWrite.CopyOnWriteDemo:Copy-On-Write Pattern"
    "lockbased.ReadWriteLockDemo.ReadWriteLockDemo:Read/Write Lock Pattern"
    "lockbased.BarrierDemo.BarrierDemo:Barrier Synchronization Pattern"
    "lockbased.SemaphoreDemo.SemaphoreDemo:Semaphore Pattern"
    "lockbased.StampedLockDemo.StampedLockDemo:Stamped Lock Pattern"
    "lockbased.OptimisticLocking.OptimisticLockingDemo:Optimistic Locking Pattern"
)

for demo_info in "${lockbased_demos[@]}"; do
    IFS=':' read -r demo_class demo_name <<< "$demo_info"
    echo "🔒 ----------------------------------------"
    echo "🔒 $demo_name (LOCK-BASED)"
    echo "🔒 ----------------------------------------"
    java -cp src "$demo_class"
    echo ""
    echo "Press Enter to continue..."
    read
done

echo ""
echo "⚖️  === IMPLEMENTATION-DEPENDENT PATTERNS ==="
echo "These patterns CAN BE lock-free depending on implementation details."
echo ""

# Potentially lock-free demos
potentially_demos=(
    "potentially_lockfree.ForkJoinDemo.ForkJoinDemo:Fork/Join Framework"
    "potentially_lockfree.ThreadPoolDemo.ThreadPoolDemo:Thread Pool Comparison"
    "potentially_lockfree.ProducerConsumer.ProducerConsumerDemo:Producer-Consumer Pattern"
)

for demo_info in "${potentially_demos[@]}"; do
    IFS=':' read -r demo_class demo_name <<< "$demo_info"
    echo "⚖️  ----------------------------------------"
    echo "⚖️  $demo_name (IMPLEMENTATION-DEPENDENT)"
    echo "⚖️  ----------------------------------------"
    java -cp src "$demo_class"
    echo ""
    echo "Press Enter to continue..."
    read
done

echo "🎉 === ALL DEMOS COMPLETED! ==="
echo ""
echo "📊 Summary:"
echo "🚫 Lock-Free: ${#lockfree_demos[@]} patterns (maximum performance)"
echo "🔒 Lock-Based: ${#lockbased_demos[@]} patterns (simpler reasoning)"  
echo "⚖️  Depends: ${#potentially_demos[@]} patterns (implementation-specific)"
echo ""
echo "🎯 Key Takeaway: Choose lock-free for performance, lock-based for simplicity!"