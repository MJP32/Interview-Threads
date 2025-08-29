# Thread Safety Patterns - Quick Reference

## 🏃‍♂️ Quick Start

```bash
# Compile all
javac src/*/*/*/*.java

# Run by category
./run_lockfree_demos.sh     # Lock-free patterns
./run_lockbased_demos.sh    # Lock-based patterns  
./run_all_demos.sh          # Everything
```

## 🚫 Lock-Free vs 🔒 Lock-Based Classification

### ✅ **TRUE Lock-Free Patterns**
- **Immutability** - No locks needed (data never changes)
- **Thread Confinement** - No sharing (ThreadLocal)
- **Lock-Free Atomics** - Hardware CAS operations
- **Ring Buffer** - CAS-based circular buffer
- **CompletableFuture** - Volatile + CAS internally
- **Lock-Free Fork-Join** - Work-stealing deques with CAS operations
- **Lock-Free Fixed Pool** - Michael & Scott lock-free queue algorithm  
- **Lock-Free Work-Stealing** - Enhanced work-stealing with steal detection

### ❌ **Lock-Based Patterns**  
- **Synchronization** - `synchronized` blocks
- **Copy-On-Write** - `synchronized` methods
- **Read/Write Locks** - ReentrantReadWriteLock
- **Barriers** - CountDownLatch, CyclicBarrier
- **Semaphores** - Internal locks + blocking
- **Stamped Locks** - Still a lock mechanism
- **Optimistic Locking** - ConcurrentHashMap uses locks

### ⚖️ **Implementation Dependent**
- **Fork/Join** - Work-stealing (lock-free) vs traditional pools
- **Thread Pools** - ForkJoinPool vs FixedThreadPool
- **Producer-Consumer** - Depends on queue type

## 🎯 Pattern Selection Matrix

| **Scenario** | **Lock-Free Choice** | **Lock-Based Choice** |
|--------------|---------------------|----------------------|
| **Read-only data** | Immutability | Copy-On-Write |
| **Thread isolation** | Thread Confinement | - |
| **High-freq counters** | Lock-Free Atomics | Synchronized |
| **Ultra-low latency** | Ring Buffer | - |
| **Async processing** | CompletableFuture | Barriers |
| **Resource pools** | - | Semaphores |
| **Reader-heavy** | Immutability | Read/Write Locks |
| **Complex coordination** | - | Barriers/Semaphores |

## 🚀 Performance Quick Guide

### Lock-Free Performance (⭐ = Better)
| Pattern | Throughput | Latency | Scalability |
|---------|------------|---------|-------------|
| Thread Confinement | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ |
| Lock-Free Atomics | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| Ring Buffer | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| Immutability | ⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ |
| CompletableFuture | ⭐⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐⭐⭐ |
| Lock-Free Fork-Join | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ |
| Lock-Free Fixed Pool | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| Lock-Free Work-Stealing | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ |

### Lock-Based Performance
| Pattern | Throughput | Latency | When to Use |
|---------|------------|---------|-------------|
| Stamped Locks | ⭐⭐⭐⭐ | ⭐⭐⭐ | Read-heavy with occasional writes |
| Read/Write Locks | ⭐⭐⭐ | ⭐⭐⭐ | Clear read/write separation |
| Copy-On-Write | ⭐⭐⭐⭐ (reads) | ⭐⭐⭐⭐ (reads) | Very rare writes |
| Synchronization | ⭐⭐ | ⭐⭐ | Simple coordination |
| Barriers/Semaphores | ⭐⭐ | ⭐⭐ | Complex synchronization |

## 🔧 Implementation Cheat Sheet

### Lock-Free Patterns
```java
// Immutability
final class Data {
    final String value;
    Data withChange(String v) { return new Data(v); }
}
volatile Data current; // Atomic reference swap

// Thread Confinement  
ThreadLocal<StringBuilder> buffer = ThreadLocal.withInitial(StringBuilder::new);

// Lock-Free Atomics
AtomicLong counter = new AtomicLong();
counter.compareAndSet(expected, newValue); // CAS operation

// Ring Buffer (simplified)
AtomicLong writePos = new AtomicLong();
AtomicLong readPos = new AtomicLong(); 
// Use CAS for position updates

// CompletableFuture
CompletableFuture.supplyAsync(() -> compute())
    .thenApply(this::transform)
    .thenAccept(this::process);
```

### Lock-Based Patterns
```java
// Synchronization
synchronized(lock) { /* critical section */ }

// Read/Write Locks
ReadWriteLock rwLock = new ReentrantReadWriteLock();
rwLock.readLock().lock();   // Multiple readers
rwLock.writeLock().lock();  // Exclusive writer

// Barriers
CountDownLatch latch = new CountDownLatch(N);
latch.countDown(); // Each thread
latch.await();     // Wait for all

// Semaphores
Semaphore sem = new Semaphore(permits);
sem.acquire(); // May block
sem.release(); // Release permit

// Stamped Locks
StampedLock sl = new StampedLock();
long stamp = sl.tryOptimisticRead(); // Lock-free attempt
if (!sl.validate(stamp)) {
    // Fall back to pessimistic read
    stamp = sl.readLock();
}
```

## ⚠️ Common Gotchas

### Lock-Free Pitfalls
- **ABA Problem**: Value changes A→B→A, CAS succeeds incorrectly
- **Live Lock**: Threads keep retrying, no progress
- **Memory Ordering**: Volatile/CAS don't guarantee ordering of other operations
- **Complexity**: Much harder to debug and reason about

### Lock-Based Pitfalls  
- **Deadlock**: Thread A waits for B, B waits for A
- **Priority Inversion**: Low priority thread blocks high priority
- **Lock Contention**: All threads fighting for same lock
- **Context Switching**: OS overhead from blocking

## 🧪 Testing Strategies

### Lock-Free Testing
```bash
# Stress test with many threads
java -cp src lockfree.LockFreeAtomics.LockFreeAtomicsDemo

# Look for:
# - Live lock (threads spinning)
# - ABA problems (incorrect results)
# - Performance degradation under contention
```

### Lock-Based Testing
```bash
# Test for deadlocks
java -cp src lockbased.ReadWriteLockDemo.ReadWriteLockDemo

# Look for:
# - Deadlock detection
# - Fair vs unfair lock behavior  
# - Performance under different read/write ratios
```

## 📊 When to Use What

### Ultra-High Performance (Finance, Gaming)
✅ **Lock-Free**: Ring Buffer, Atomics, Thread Confinement  
❌ **Avoid**: Any blocking operations

### Web Applications  
✅ **Lock-Based**: Copy-On-Write, Read/Write Locks  
⚖️ **Mixed**: CompletableFuture for async processing

### Embedded/Real-Time Systems
✅ **Lock-Free**: Immutability, Thread Confinement  
❌ **Avoid**: Anything that can block unpredictably

### Enterprise Applications
✅ **Lock-Based**: Barriers, Semaphores for coordination  
✅ **Lock-Free**: Atomics for metrics/counters

## 🔗 Quick Links

- **All Demos**: `./run_all_demos.sh`
- **Validation**: `./validate_demos.sh`  
- **Performance**: Compare lock-free vs lock-based versions
- **Deep Dive**: See main README.md for detailed explanations