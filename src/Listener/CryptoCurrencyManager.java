package Listener;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

//
public class CryptoCurrencyManager {
    private final Map<String, List<CryptoCurrencyListener>> listeners;

    public CryptoCurrencyManager() {
        this.listeners = new ConcurrentHashMap<>();
    }

    public void registerListener(CryptoCurrencyListener listener) {
        String currencyCode = listener.getCurrencyCode();
        listeners.computeIfAbsent(currencyCode, k -> new CopyOnWriteArrayList<>())
                .add(listener);
    }

    public void updatePrice(String cryptoCurrency, String action, int amount, LocalDateTime currentTime) {
        List<CryptoCurrencyListener> currencyListeners = listeners.get(cryptoCurrency);
        if (currencyListeners != null) {
            for (CryptoCurrencyListener listener : currencyListeners) {
                listener.updatePrice(action, amount, currentTime);
            }
        }
    }
}