package lockfree.Immutability;

import java.util.concurrent.CountDownLatch;

public class ImmutabilityDemo {

    public static void main(String[] args) throws Exception {
        System.out.println("=== IMMUTABILITY PATTERN DEMO ===");
        System.out.println("Multiple threads updating market data safely...\n");

        MarketDataFeed feed = new MarketDataFeed();
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(3);

        for (int i = 0; i < 3; i++) {
            final int threadId = i;
            new Thread(() -> {
                try {
                    startLatch.await();
                    for (int j = 0; j < 5; j++) {
                        double bid = 100 + threadId + j * 0.1;
                        double ask = bid + 0.05;
                        feed.updatePrices(bid, ask);
                        System.out.printf("Thread-%d updated: bid=%.2f, ask=%.2f%n",
                                threadId, bid, ask);
                        Thread.sleep(10);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    endLatch.countDown();
                }
            }).start();
        }

        startLatch.countDown();
        endLatch.await();

        MarketData finalData = feed.getLatest();
        System.out.printf("\nFinal market data: %s%n", finalData);
        System.out.println("\nDemo completed - immutable objects ensure thread safety!");
    }
}

final class MarketData {
    final String symbol;
    final double bidPrice;
    final double askPrice;
    final long timestamp;

    MarketData(String symbol, double bidPrice, double askPrice) {
        this.symbol = symbol;
        this.bidPrice = bidPrice;
        this.askPrice = askPrice;
        this.timestamp = System.nanoTime();
    }

    MarketData withNewPrices(double bid, double ask) {
        return new MarketData(symbol, bid, ask);
    }

    @Override
    public String toString() {
        return String.format("%s [bid=%.2f, ask=%.2f]", symbol, bidPrice, askPrice);
    }
}

class MarketDataFeed {
    private volatile MarketData latestData = new MarketData("AAPL", 100.0, 100.05);

    void updatePrices(double bid, double ask) {
        latestData = latestData.withNewPrices(bid, ask);
    }

    MarketData getLatest() {
        return latestData;
    }
}