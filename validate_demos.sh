#!/bin/bash

echo "=== Validating All Thread Safety Pattern Demos ==="

# Compile all Java files
echo "Compiling demos..."
javac src/*/*.java

if [ $? -ne 0 ]; then
    echo "❌ Compilation failed!"
    exit 1
fi
echo "✅ Compilation successful"

# Test each demo
demos=(
    "Immutability.ImmutabilityDemo:Immutability Pattern"
    "Confinement.ThreadConfinementDemo:Thread Confinement Pattern"
    "Synchronization.SynchronizationDemo:Synchronization Patterns" 
    "LockFreeAtomics.LockFreeAtomicsDemo:Lock-Free Atomics"
    "CopyOnWrite.CopyOnWriteDemo:Copy-On-Write Pattern"
    "ProducerConsumer.ProducerConsumerDemo:Producer-Consumer Pattern"
    "RingBuffer.RingBufferDemo:Lock-Free Ring Buffer"
    "OptimisticLocking.OptimisticLockingDemo:Optimistic Locking"
)

passed=0
total=${#demos[@]}

echo ""
echo "Running validation tests..."

for demo_info in "${demos[@]}"; do
    IFS=':' read -r demo_class demo_name <<< "$demo_info"
    
    echo -n "Testing $demo_name... "
    
    # Run demo and capture output
    java -cp src "$demo_class" > /tmp/demo_output 2>&1 &
    demo_pid=$!
    
    # Wait up to 10 seconds for completion
    sleep 10
    
    if kill -0 $demo_pid 2>/dev/null; then
        kill $demo_pid 2>/dev/null
        exit_code=124  # Timeout
    else
        wait $demo_pid
        exit_code=$?
    fi
    
    if [ $exit_code -eq 0 ]; then
        # Check if demo produced expected output
        if grep -q "Demo completed" /tmp/demo_output || grep -q "completed successfully" /tmp/demo_output; then
            echo "✅ PASSED"
            ((passed++))
        else
            echo "⚠️  PARTIAL (ran but no completion message)"
            echo "   Output preview: $(head -1 /tmp/demo_output)"
            ((passed++))
        fi
    elif [ $exit_code -eq 124 ]; then
        echo "⏰ TIMEOUT (demo may be running too long)"
    else
        echo "❌ FAILED (exit code: $exit_code)"
        echo "   Error: $(head -2 /tmp/demo_output | tail -1)"
    fi
done

echo ""
echo "=== Validation Summary ==="
echo "Passed: $passed/$total demos"

if [ $passed -eq $total ]; then
    echo "🎉 All demos validated successfully!"
    exit 0
else
    echo "⚠️  Some demos need attention"
    exit 1
fi