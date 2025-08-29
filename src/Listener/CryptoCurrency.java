package Listener;

import java.time.LocalDateTime;

public class CryptoCurrency {
    public static void main(String[] args) {
        CryptoCurrencyManager manager = new CryptoCurrencyManager();

        // Create listeners
        CryptoCurrencyListener btc = new CryptoCurrencyListenerImpl("BTC");
        CryptoCurrencyListener eth = new CryptoCurrencyListenerImpl("ETH");
        CryptoCurrencyListener doge = new CryptoCurrencyListenerImpl("DOGECOIN");

        // Register listeners
        manager.registerListener(btc);
        manager.registerListener(eth);
        manager.registerListener(doge);

        // Update prices
        LocalDateTime now = LocalDateTime.now();
        manager.updatePrice("BTC", "increase", 100, now);
        manager.updatePrice("BTC", "increase", 200, now);
        manager.updatePrice("BTC", "increase", 100, now);
        manager.updatePrice("BTC", "decrease", 50, now);
        manager.updatePrice("BTC", "increase", 100, now);
        manager.updatePrice("DOGECOIN", "increase", 100, now);

        // Print results
        System.out.println("Current Price : " + btc.getCurrencyCode() + "="+ btc.getPrice());
        System.out.println("History : " + btc.getCommandsHistory());
        System.out.println("Current Price : " +eth.getCurrencyCode() + "="+eth.getPrice());
        System.out.println("History : " + eth.getCommandsHistory());
        System.out.println("Current Price : " + doge.getCurrencyCode() +"="+ doge.getPrice());
        System.out.println("History : " + doge.getCommandsHistory());
    }
}
