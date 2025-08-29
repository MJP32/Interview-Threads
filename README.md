# Thread Safety Patterns Demo - Lock-Free vs Lock-Based

This repository demonstrates concurrency patterns in Java, organized by their lock usage characteristics. Understanding whether a pattern is truly lock-free is crucial for performance-critical applications.

## 🚫 **Lock-Free Patterns** (src/lockfree/)

Patterns that use **no locks** and rely on atomic operations, immutability, or thread isolation.

| Pattern | Implementation | Key Technique |
|---------|----------------|---------------|
| **Immutability** | `ImmutabilityDemo.java` | Immutable objects + volatile references |
| **Thread Confinement** | `ThreadConfinementDemo.java` | ThreadLocal storage |  
| **Lock-Free Atomics** | `LockFreeAtomicsDemo.java` | AtomicLong, LongAdder with CAS |
| **Ring Buffer** | `RingBufferDemo.java` | CAS-based circular buffer |
| **CompletableFuture** | `CompletableFutureDemo.java` | Volatile fields + CAS operations |
| **Lock-Free Fork-Join** | `LockFreeForkJoinDemo.java` | Work-stealing deques with CAS operations |
| **Lock-Free Fixed Pool** | `LockFreeFixedPoolDemo.java` | Michael & Scott lock-free queue |
| **Lock-Free Work-Stealing** | `LockFreeWorkStealingDemo.java` | Enhanced work-stealing with steal detection |

### Why These Are Lock-Free:
- **Immutability**: No synchronization needed since data never changes
- **Thread Confinement**: No sharing means no synchronization required  
- **Atomics**: Hardware-level compare-and-swap operations
- **Ring Buffer**: Lock-free algorithms using atomic pointers
- **CompletableFuture**: Uses volatile + CAS internally
- **Lock-Free Fork-Join**: Work-stealing deques using Chase-Lev algorithm
- **Lock-Free Fixed Pool**: Michael & Scott queue algorithm with CAS operations
- **Lock-Free Work-Stealing**: Enhanced work-stealing with statistics and load balancing

## 🔒 **Lock-Based Patterns** (src/lockbased/)

Patterns that use **explicit locks** or **blocking synchronization**.

| Pattern | Implementation | Locking Mechanism |
|---------|----------------|-------------------|
| **Synchronization** | `SynchronizationDemo.java` | synchronized blocks |
| **Copy-On-Write** | `CopyOnWriteDemo.java` | synchronized methods |
| **Optimistic Locking** | `OptimisticLockingDemo.java` | ConcurrentHashMap (uses locks) |
| **Read/Write Locks** | `ReadWriteLockDemo.java` | ReentrantReadWriteLock |
| **Barriers** | `BarrierDemo.java` | CountDownLatch, CyclicBarrier, Phaser |
| **Semaphores** | `SemaphoreDemo.java` | Semaphore with internal locks |
| **Stamped Locks** | `StampedLockDemo.java` | StampedLock (still a lock) |

### Why These Use Locks:
- **Copy-On-Write**: Uses `synchronized` for write operations
- **Optimistic Locking**: ConcurrentHashMap uses segment locks internally
- **Barriers/Semaphores**: Use locks and condition variables internally
- **StampedLock**: Despite "optimistic" reads, it's still lock-based

## ⚖️ **Potentially Lock-Free** (src/potentially_lockfree/)

Patterns that **can be** lock-free depending on implementation details.

| Pattern | Implementation | Lock-Free Conditions |
|---------|----------------|----------------------|
| **Fork/Join Framework** | `ForkJoinDemo.java` | Uses work-stealing queues (CAS-based) |
| **Thread Pools** | `ThreadPoolDemo.java` | ForkJoinPool is lock-free, others aren't |
| **Producer-Consumer** | `ProducerConsumerDemo.java` | Depends on queue implementation |

### Implementation Dependency:
- **ForkJoinPool**: Work-stealing deques use CAS operations
- **FixedThreadPool**: Uses BlockingQueue (lock-based)
- **Producer-Consumer**: Lock-free if using lock-free queues

## 🏃‍♂️ Quick Start

```bash
# Compile all demos
javac src/*/*/*/*.java

# Run lock-free demos
java -cp src lockfree.Immutability.ImmutabilityDemo
java -cp src lockfree.Confinement.ThreadConfinementDemo
java -cp src lockfree.LockFreeAtomics.LockFreeAtomicsDemo
java -cp src lockfree.RingBuffer.RingBufferDemo
java -cp src lockfree.CompletableFutureDemo.CompletableFutureDemo
java -cp src lockfree.LockFreeForkJoin.LockFreeForkJoinDemo
java -cp src lockfree.LockFreeFixedPool.LockFreeFixedPoolDemo
java -cp src lockfree.LockFreeWorkStealing.LockFreeWorkStealingDemo

# Run lock-based demos  
java -cp src lockbased.Synchronization.SynchronizationDemo
java -cp src lockbased.CopyOnWrite.CopyOnWriteDemo
java -cp src lockbased.ReadWriteLockDemo.ReadWriteLockDemo
java -cp src lockbased.BarrierDemo.BarrierDemo
java -cp src lockbased.SemaphoreDemo.SemaphoreDemo
java -cp src lockbased.StampedLockDemo.StampedLockDemo
java -cp src lockbased.OptimisticLocking.OptimisticLockingDemo

# Run potentially lock-free demos
java -cp src potentially_lockfree.ForkJoinDemo.ForkJoinDemo
java -cp src potentially_lockfree.ThreadPoolDemo.ThreadPoolDemo
java -cp src potentially_lockfree.ProducerConsumer.ProducerConsumerDemo
```

## 📊 Performance Characteristics

### Lock-Free Patterns
| Pattern | Throughput | Latency | Scalability | Memory |
|---------|------------|---------|-------------|--------|
| Immutability | ⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐ |
| Thread Confinement | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐ |
| Lock-Free Atomics | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| Ring Buffer | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| CompletableFuture | ⭐⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐ |
| Lock-Free Fork-Join | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐ |
| Lock-Free Fixed Pool | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| Lock-Free Work-Stealing | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐ |

### Lock-Based Patterns  
| Pattern | Throughput | Latency | Scalability | Memory |
|---------|------------|---------|-------------|--------|
| Synchronization | ⭐⭐ | ⭐⭐ | ⭐⭐ | ⭐⭐⭐⭐ |
| Copy-On-Write | ⭐⭐⭐⭐ (reads) | ⭐⭐⭐⭐ (reads) | ⭐⭐⭐ | ⭐⭐ |
| Read/Write Locks | ⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐⭐⭐ |
| Barriers | ⭐⭐ | ⭐⭐ | ⭐⭐ | ⭐⭐⭐⭐ |
| Semaphores | ⭐⭐ | ⭐⭐ | ⭐⭐ | ⭐⭐⭐⭐ |
| Stamped Locks | ⭐⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐⭐⭐ |

## 🎯 Pattern Selection Guide

### Choose Lock-Free When:
- **Ultra-low latency** is critical
- **Maximum throughput** required
- **Predictable performance** needed
- Working with **simple data structures**

### Choose Lock-Based When:  
- **Complex coordination** required
- **Strong consistency** guarantees needed
- **Simplicity** over performance
- Working with **legacy code**

### Real-World Examples:

**Lock-Free Good For:**
- High-frequency trading systems
- Real-time gaming engines  
- Embedded systems
- Performance counters/metrics

**Lock-Based Good For:**
- Database transactions
- Web application state
- Configuration management
- Complex business logic

## 🔬 Advanced Topics

### ABA Problem
Lock-free algorithms can suffer from the ABA problem. Our demos show mitigation strategies:
- **Versioning** (OptimisticLocking)  
- **Hazard pointers** (advanced technique)

### Memory Ordering
Lock-free code must consider:
- **Volatile semantics** (visibility guarantees)
- **CAS operations** (atomic read-modify-write)
- **Memory barriers** (ordering guarantees)

### Debugging Lock-Free Code
- Use **stress testing** with high thread counts
- Monitor for **live-lock** and **starvation**
- Profile **CAS failure rates**

## 📚 Further Reading

- [Java Memory Model](http://www.cs.umd.edu/~pugh/java/memoryModel/)
- [The Art of Multiprocessor Programming](https://www.amazon.com/Art-Multiprocessor-Programming-Revised-Reprint/dp/0123973376)
- [Mechanical Sympathy Blog](https://mechanical-sympathy.blogspot.com/)
- [JEP 266: More Concurrency Updates](https://openjdk.org/jeps/266)

## 🤝 Contributing

Improvements welcome! Focus areas:
- Additional lock-free algorithms
- Performance benchmarking
- Memory usage analysis
- Platform-specific optimizations