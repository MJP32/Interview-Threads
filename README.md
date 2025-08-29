# Thread Safety Patterns Demo

This repository demonstrates 8 essential thread safety patterns used in concurrent Java applications. Each pattern is implemented as a standalone demo class with its own main method, making it easy to understand and experiment with different concurrency approaches.

## Patterns Overview

| Pattern | Use Case | Key Benefits |
|---------|----------|--------------|
| **Immutability** | Safe data sharing | No synchronization needed |
| **Thread Confinement** | Isolated thread state | Zero contention |
| **Synchronization** | Coordinated access | Simple correctness guarantee |
| **Lock-Free Atomics** | High-performance counters | Maximum throughput |
| **Copy-On-Write** | Read-heavy workloads | Excellent read performance |
| **Producer-Consumer** | Pipeline processing | Natural flow control |
| **Ring Buffer** | Ultra-low latency | Minimal allocation overhead |
| **Optimistic Locking** | Low-contention updates | Reduced blocking |

## Running the Demos

Each demo can be run independently:

```bash
# Compile all demos
javac src/*/*.java

# Run individual demos
java -cp src Immutability.ImmutabilityDemo
java -cp src Confinement.ThreadConfinementDemo
java -cp src Synchronization.SynchronizationDemo
java -cp src LockFreeAtomics.LockFreeAtomicsDemo
java -cp src CopyOnWrite.CopyOnWriteDemo
java -cp src ProducerConsumer.ProducerConsumerDemo
java -cp src RingBuffer.RingBufferDemo
java -cp src OptimisticLocking.OptimisticLockingDemo
```

## Pattern Details

### 1. Immutability Pattern
**Location**: `src/Immutability/ImmutabilityDemo.java`

**Concept**: Multiple threads safely update market data without locks

**How it Works**:
- Uses immutable `MarketData` objects that never change after creation
- Updates create new objects instead of modifying existing ones
- `volatile` reference ensures visibility of latest data
- Thread-safe by construction - no synchronization needed

**Key Classes**:
- `MarketData` (immutable) - Contains bid/ask prices with timestamp
- `MarketDataFeed` - Manages volatile reference to latest data

**When to Use**: When data can be modeled as immutable snapshots

### 2. Thread Confinement Pattern
**Location**: `src/Confinement/ThreadConfinementDemo.java`

**Concept**: Each thread has its own formatter and accumulator

**How it Works**:
- `ThreadLocal` variables provide each thread with isolated storage
- No sharing means no synchronization required
- Each thread operates on its own private data structures
- Perfect for thread-specific utilities and caches

**Key Classes**:
- `OrderProcessor` - Uses ThreadLocal for DecimalFormat and List accumulator
- `ProcessOrder` - Simple order data structure

**When to Use**: When threads can work independently on separate data

### 3. Synchronization Pattern
**Location**: `src/Synchronization/SynchronizationDemo.java`

**Concept**: Compares coarse vs fine-grained locking performance

**How it Works**:
- **Coarse-grained**: Single lock protects entire data structure
- **Fine-grained**: Multiple locks (lock striping) for different data segments
- Demonstrates performance impact of lock granularity
- Shows how lock contention affects throughput

**Key Classes**:
- `PositionManager` - Uses single lock (coarse-grained)
- `OrderBook` - Uses striped locks (fine-grained)
- `Position`, `BookOrder` - Data structures

**When to Use**: When you need guaranteed consistency with acceptable performance cost

### 4. Lock-Free Atomics Pattern
**Location**: `src/LockFreeAtomics/LockFreeAtomicsDemo.java`

**Concept**: High-performance trade statistics tracking

**How it Works**:
- Uses atomic variables (`AtomicLong`, `LongAdder`) for lock-free operations
- CPU-level compare-and-swap operations ensure atomicity
- No thread blocking, maximum throughput potential
- Ideal for counters and simple aggregations

**Key Classes**:
- `TradingStats` - Lock-free statistics with AtomicLong counters
- `Trade` - Trade data structure

**When to Use**: High-frequency updates to simple numeric data

### 5. Copy-On-Write Pattern
**Location**: `src/CopyOnWrite/CopyOnWriteDemo.java`

**Concept**: Efficient read-heavy workload handling

**How it Works**:
- Reads access current data structure without locking
- Writes create complete copy of data structure
- Updates are atomic reference swaps
- Optimized for scenarios with many readers, few writers

**Key Classes**:
- `SymbolWatchlist` - Copy-on-write list implementation

**When to Use**: Read-heavy workloads where writes are infrequent

### 6. Producer-Consumer Pattern
**Location**: `src/ProducerConsumer/ProducerConsumerDemo.java`

**Concept**: Market data pipeline with BlockingQueue

**How it Works**:
- `BlockingQueue` coordinates between producers and consumers
- Automatic blocking when queue is empty (consumers) or full (producers)
- Natural backpressure mechanism
- Thread-safe coordination without explicit synchronization

**Key Classes**:
- `MarketDataPipeline` - Manages producer/consumer threads
- `MarketTick` - Market data message

**When to Use**: Pipeline processing with natural flow control needs

### 7. Ring Buffer Pattern
**Location**: `src/RingBuffer/RingBufferDemo.java`

**Concept**: Ultra-low latency lock-free message passing

**How it Works**:
- Fixed-size circular buffer with atomic head/tail pointers
- Lock-free operations using compare-and-swap
- Pre-allocated memory reduces garbage collection pressure
- Optimized for high-frequency, low-latency messaging

**Key Classes**:
- `LockFreeRingBuffer` - Lock-free circular buffer implementation

**When to Use**: Ultra-low latency requirements, high-frequency messaging

### 8. Optimistic Locking Pattern
**Location**: `src/OptimisticLocking/OptimisticLockingDemo.java`

**Concept**: Concurrent updates with version control

**How it Works**:
- Each data item has a version number
- Updates succeed only if version hasn't changed
- Failed updates retry with exponential backoff
- Reduces blocking compared to pessimistic locking

**Key Classes**:
- `OptimisticOrderManager` - Version-based order management
- `VersionedOrder` - Order with version number
- `Order` - Basic order data

**When to Use**: Low-contention scenarios where conflicts are rare

## Performance Characteristics

| Pattern | Throughput | Latency | Memory | Complexity |
|---------|------------|---------|---------|------------|
| Immutability | Medium | Low | High* | Low |
| Thread Confinement | High | Very Low | Medium | Low |
| Synchronization | Low-Medium | Medium-High | Low | Medium |
| Lock-Free Atomics | Very High | Low | Low | Medium |
| Copy-On-Write | High (reads) | Low (reads) | High* | Medium |
| Producer-Consumer | Medium | Medium | Medium | Low |
| Ring Buffer | Very High | Very Low | Low | High |
| Optimistic Locking | High | Low-Medium | Low | High |

*Memory usage depends on update frequency and object lifecycle

## Choosing the Right Pattern

**For Maximum Performance**: Lock-Free Atomics, Ring Buffer
**For Simplicity**: Immutability, Thread Confinement
**For Read-Heavy Loads**: Copy-On-Write
**For Pipeline Processing**: Producer-Consumer
**For Low Contention**: Optimistic Locking
**For Strong Consistency**: Synchronization

## Additional Resources

- [Java Concurrency in Practice](https://jcip.net/)
- [The Art of Multiprocessor Programming](https://www.amazon.com/Art-Multiprocessor-Programming-Revised-Reprint/dp/0123973376)
- [Mechanical Sympathy Blog](https://mechanical-sympathy.blogspot.com/)
- [LMAX Disruptor](https://lmax-exchange.github.io/disruptor/)

## Contributing

Feel free to submit improvements, additional patterns, or performance optimizations via pull requests.