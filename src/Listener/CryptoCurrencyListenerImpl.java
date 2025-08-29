package Listener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CryptoCurrencyListenerImpl implements CryptoCurrencyListener {
    private final String currencyCode;
    private int price;
    private final List<String> commandsHistory;
    public CryptoCurrencyListenerImpl(String cryptoCurrency) {
        this.currencyCode = cryptoCurrency;
        this.price = 0;
        this.commandsHistory = new ArrayList<>();
    }

    @Override
    public void increase(int amount) {
        this.price += amount;
    }

    @Override
    public void decrease(int amount) {
        this.price -= amount;
        if (this.price < 0) {
            this.price = 0;
        }
    }

    @Override
    public void updatePrice(String action, int amount, LocalDateTime currentTime) {
        // Store history in the format "action amount"
        commandsHistory.add(action + " " + amount);

        if ("increase".equalsIgnoreCase(action)) {
            increase(amount);
        } else if ("decrease".equalsIgnoreCase(action)) {
            decrease(amount);
        }
    }

    @Override
    public String getCurrencyCode() {
        return currencyCode;
    }

    @Override
    public Integer getPrice() {
        return price;
    }

    @Override
    public List<String> getCommandsHistory() {
        return new ArrayList<>(commandsHistory);
    }


}
