#!/bin/bash

echo "=== Thread Safety Patterns Demo Suite ==="
echo "Compiling all demos..."

# Compile all Java files
javac src/*/*.java

if [ $? -ne 0 ]; then
    echo "Compilation failed!"
    exit 1
fi

echo "Compilation successful!"
echo ""

# Array of demos to run
demos=(
    "Immutability.ImmutabilityDemo"
    "Confinement.ThreadConfinementDemo" 
    "Synchronization.SynchronizationDemo"
    "LockFreeAtomics.LockFreeAtomicsDemo"
    "CopyOnWrite.CopyOnWriteDemo"
    "ProducerConsumer.ProducerConsumerDemo"
    "RingBuffer.RingBufferDemo"
    "OptimisticLocking.OptimisticLockingDemo"
)

# Run each demo
for demo in "${demos[@]}"; do
    echo "----------------------------------------"
    echo "Running: $demo"
    echo "----------------------------------------"
    java -cp src "$demo"
    echo ""
    echo "Press Enter to continue to next demo..."
    read
done

echo "All demos completed!"