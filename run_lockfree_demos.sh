#!/bin/bash

echo "🚫 === LOCK-FREE PATTERNS DEMO SUITE ==="
echo "Patterns that use NO LOCKS - only atomic operations, immutability, or thread isolation"
echo ""

# Compile all Java files
echo "Compiling lock-free demos..."
javac src/lockfree/*/*.java

if [ $? -ne 0 ]; then
    echo "❌ Compilation failed!"
    exit 1
fi
echo "✅ Compilation successful!"
echo ""

# Array of lock-free demos
demos=(
    "lockfree.Immutability.ImmutabilityDemo:Immutability (volatile references)"
    "lockfree.Confinement.ThreadConfinementDemo:Thread Confinement (ThreadLocal)"
    "lockfree.LockFreeAtomics.LockFreeAtomicsDemo:Lock-Free Atomics (CAS operations)"
    "lockfree.RingBuffer.RingBufferDemo:Ring Buffer (lock-free circular buffer)"
    "lockfree.CompletableFutureDemo.CompletableFutureDemo:CompletableFuture (volatile + CAS)"
    "lockfree.LockFreeForkJoin.LockFreeForkJoinDemo:Lock-Free Fork-Join (work-stealing deques)"
    "lockfree.LockFreeFixedPool.LockFreeFixedPoolDemo:Lock-Free Fixed Pool (Michael & Scott queue)"
    "lockfree.LockFreeWorkStealing.LockFreeWorkStealingDemo:Lock-Free Work-Stealing (enhanced with statistics)"
)

# Run each demo
for demo_info in "${demos[@]}"; do
    IFS=':' read -r demo_class demo_name <<< "$demo_info"
    echo "🚫 ----------------------------------------"
    echo "🚫 Running: $demo_name"
    echo "🚫 ----------------------------------------"
    java -cp src "$demo_class"
    echo ""
    echo "Press Enter to continue to next lock-free demo..."
    read
done

echo "🚫 All lock-free demos completed!"
echo "🚫 These patterns achieve thread safety without any locks!"