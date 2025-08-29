# Thread Safety Patterns - Quick Reference

## 🏃‍♂️ Quick Start

```bash
# Compile all
javac src/*/*.java

# Run all demos
./run_all_demos.sh

# Run specific demo
java -cp src Immutability.ImmutabilityDemo
```

## 🎯 Pattern Cheat Sheet

### When to Use Each Pattern

| **Scenario** | **Best Pattern** | **Why** |
|--------------|------------------|---------|
| Sharing read-only data | **Immutability** | No locks needed |
| Thread-specific caches | **Thread Confinement** | Zero contention |
| High-frequency counters | **Lock-Free Atomics** | Maximum throughput |
| Read >> Write workloads | **Copy-On-Write** | Excellent read perf |
| Data pipeline | **Producer-Consumer** | Natural flow control |
| Ultra-low latency | **Ring Buffer** | Lock-free + pre-allocated |
| Rare conflicts | **Optimistic Locking** | Less blocking |
| Need strong consistency | **Synchronization** | Simple correctness |

### Performance Quick Guide

| **Pattern** | **🚀 Throughput** | **⚡ Latency** | **💾 Memory** |
|-------------|-------------------|----------------|----------------|
| Immutability | ⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐ |
| Thread Confinement | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐ |
| Synchronization | ⭐⭐ | ⭐⭐ | ⭐⭐⭐⭐ |
| Lock-Free Atomics | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| Copy-On-Write | ⭐⭐⭐⭐ (reads) | ⭐⭐⭐⭐ (reads) | ⭐⭐ |
| Producer-Consumer | ⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐⭐ |
| Ring Buffer | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| Optimistic Locking | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ |

## 🔧 Implementation Quick Tips

### Immutability
```java
// Make class final, fields final
final class Data {
    final String value;
    Data withNewValue(String v) { return new Data(v); }
}
volatile Data current; // For visibility
```

### Thread Confinement
```java
ThreadLocal<Formatter> formatter = 
    ThreadLocal.withInitial(() -> new Formatter());
```

### Lock-Free Atomics
```java
AtomicLong counter = new AtomicLong();
counter.incrementAndGet(); // Lock-free increment
```

### Copy-On-Write
```java
volatile List<String> list = new ArrayList<>();
synchronized void add(String item) {
    List<String> newList = new ArrayList<>(list);
    newList.add(item);
    list = newList; // Atomic update
}
```

### Producer-Consumer
```java
BlockingQueue<Task> queue = new LinkedBlockingQueue<>();
queue.put(task); // Producer
Task task = queue.take(); // Consumer
```

### Ring Buffer
```java
// Power-of-2 size for fast modulo
int capacity = 1024;
AtomicLong writePos = new AtomicLong();
AtomicLong readPos = new AtomicLong();
```

### Optimistic Locking
```java
class Versioned<T> {
    final T data;
    final long version;
}
// CAS update with version check
```

## ⚠️ Common Pitfalls

- **Immutability**: Memory overhead from object creation
- **Thread Confinement**: Data must truly be confined
- **Synchronization**: Deadlock potential with multiple locks
- **Atomics**: ABA problem with references
- **Copy-On-Write**: Memory spikes during writes
- **Producer-Consumer**: Queue sizing and backpressure
- **Ring Buffer**: Power-of-2 sizing requirement
- **Optimistic**: Starvation under high contention