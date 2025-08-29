package potentially_lockfree.ForkJoinDemo;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class ForkJoinDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== FORK/JOIN WORK-STEALING DEMO ===");
        System.out.println("Parallel computation using work-stealing queues...\n");

        ForkJoinPool forkJoinPool = new ForkJoinPool();
        
        // Large array sum using divide-and-conquer
        int arraySize = 10_000_000;
        long[] numbers = new long[arraySize];
        for (int i = 0; i < arraySize; i++) {
            numbers[i] = i + 1;
        }

        System.out.println("1. Parallel array sum using Fork/Join:");
        long startTime = System.nanoTime();
        
        SumTask sumTask = new SumTask(numbers, 0, arraySize);
        Long result = forkJoinPool.invoke(sumTask);
        
        long endTime = System.nanoTime();
        
        System.out.printf("Sum of %d numbers: %d%n", arraySize, result);
        System.out.printf("Time taken: %.2f ms%n", (endTime - startTime) / 1_000_000.0);
        System.out.printf("Parallelism level: %d%n", forkJoinPool.getParallelism());
        System.out.printf("Work stealing queue size: %d%n%n", forkJoinPool.getQueuedTaskCount());

        // Fibonacci computation
        System.out.println("2. Parallel Fibonacci computation:");
        int fibInput = 35;
        startTime = System.nanoTime();
        
        FibonacciTask fibTask = new FibonacciTask(fibInput);
        Long fibResult = forkJoinPool.invoke(fibTask);
        
        endTime = System.nanoTime();
        
        System.out.printf("Fibonacci(%d) = %d%n", fibInput, fibResult);
        System.out.printf("Time taken: %.2f ms%n%n", (endTime - startTime) / 1_000_000.0);

        // Matrix multiplication
        System.out.println("3. Parallel matrix multiplication:");
        int matrixSize = 500;
        double[][] matrixA = generateMatrix(matrixSize);
        double[][] matrixB = generateMatrix(matrixSize);
        double[][] result2D = new double[matrixSize][matrixSize];
        
        startTime = System.nanoTime();
        
        MatrixMultiplyTask matrixTask = new MatrixMultiplyTask(matrixA, matrixB, result2D, 0, matrixSize);
        forkJoinPool.invoke(matrixTask);
        
        endTime = System.nanoTime();
        
        System.out.printf("Matrix %dx%d multiplication completed%n", matrixSize, matrixSize);
        System.out.printf("Time taken: %.2f ms%n", (endTime - startTime) / 1_000_000.0);
        System.out.printf("Sample result[0][0]: %.2f%n%n", result2D[0][0]);

        forkJoinPool.shutdown();
        
        System.out.println("Demo completed - Fork/Join uses lock-free work-stealing queues!");
    }

    private static double[][] generateMatrix(int size) {
        double[][] matrix = new double[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = Math.random();
            }
        }
        return matrix;
    }
}

class SumTask extends RecursiveTask<Long> {
    private static final int THRESHOLD = 10000;
    private final long[] array;
    private final int start;
    private final int end;

    SumTask(long[] array, int start, int end) {
        this.array = array;
        this.start = start;
        this.end = end;
    }

    @Override
    protected Long compute() {
        if (end - start <= THRESHOLD) {
            // Sequential computation for small ranges
            long sum = 0;
            for (int i = start; i < end; i++) {
                sum += array[i];
            }
            return sum;
        } else {
            // Split the task
            int middle = start + (end - start) / 2;
            SumTask leftTask = new SumTask(array, start, middle);
            SumTask rightTask = new SumTask(array, middle, end);
            
            leftTask.fork(); // Submit left task to work-stealing queue
            Long rightResult = rightTask.compute(); // Compute right task directly
            Long leftResult = leftTask.join(); // Wait for left task result
            
            return leftResult + rightResult;
        }
    }
}

class FibonacciTask extends RecursiveTask<Long> {
    private final int n;

    FibonacciTask(int n) {
        this.n = n;
    }

    @Override
    protected Long compute() {
        if (n <= 1) {
            return (long) n;
        }
        
        if (n < 10) {
            // Sequential computation for small numbers to avoid overhead
            return fibSequential(n);
        }

        FibonacciTask f1 = new FibonacciTask(n - 1);
        FibonacciTask f2 = new FibonacciTask(n - 2);
        
        f1.fork();
        Long result2 = f2.compute();
        Long result1 = f1.join();
        
        return result1 + result2;
    }

    private long fibSequential(int n) {
        if (n <= 1) return n;
        long a = 0, b = 1;
        for (int i = 2; i <= n; i++) {
            long temp = a + b;
            a = b;
            b = temp;
        }
        return b;
    }
}

class MatrixMultiplyTask extends RecursiveAction {
    private static final int THRESHOLD = 50;
    private final double[][] matrixA;
    private final double[][] matrixB;
    private final double[][] result;
    private final int startRow;
    private final int endRow;

    MatrixMultiplyTask(double[][] matrixA, double[][] matrixB, double[][] result, int startRow, int endRow) {
        this.matrixA = matrixA;
        this.matrixB = matrixB;
        this.result = result;
        this.startRow = startRow;
        this.endRow = endRow;
    }

    @Override
    protected void compute() {
        if (endRow - startRow <= THRESHOLD) {
            // Sequential matrix multiplication
            for (int i = startRow; i < endRow; i++) {
                for (int j = 0; j < matrixB[0].length; j++) {
                    double sum = 0;
                    for (int k = 0; k < matrixA[0].length; k++) {
                        sum += matrixA[i][k] * matrixB[k][j];
                    }
                    result[i][j] = sum;
                }
            }
        } else {
            // Split the task
            int middle = startRow + (endRow - startRow) / 2;
            MatrixMultiplyTask upperTask = new MatrixMultiplyTask(matrixA, matrixB, result, startRow, middle);
            MatrixMultiplyTask lowerTask = new MatrixMultiplyTask(matrixA, matrixB, result, middle, endRow);
            
            invokeAll(upperTask, lowerTask);
        }
    }
}