package Listener;

import java.time.LocalDateTime;
import java.util.List;

interface CryptoCurrencyListener {
    public void increase(int amount);
    public void decrease(int amount);
    public void updatePrice(String action, int amount, LocalDateTime currentTime);
    public String getCurrencyCode();
    public Integer getPrice();
    public List<String> getCommandsHistory();


}
