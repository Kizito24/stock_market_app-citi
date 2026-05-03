package stock_market_app;

import java.time.LocalDateTime;

public class StockPrice {
    private String ticker;
    private double price;
    private LocalDateTime timestamp;
    
    public StockPrice(String ticker, double price, LocalDateTime timestamp) {
        this.ticker = ticker;
        this.price = price;
        this.timestamp = timestamp;
    }
    
    public String getTicker() {
        return ticker;
    }
    
    public double getPrice() {
        return price;
    }
    
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
    
    @Override
    public String toString() {
        return "StockPrice{" +
                "ticker='" + ticker + '\'' +
                ", price=" + price +
                ", timestamp=" + timestamp +
                '}';
    }
}
