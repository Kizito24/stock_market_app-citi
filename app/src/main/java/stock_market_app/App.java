package stock_market_app;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Queue;
import java.util.LinkedList;
import java.util.Map;
import yahoofinance.Stock;
import yahoofinance.YahooFinance;

public class App {
    private static final int BASE_RETRY_DELAY = 5000; // 5 seconds initial retry
    private static final int MAX_RETRY_DELAY = 120000; // 2 minutes max
    private static final int QUERY_INTERVAL = 60000; // 60 seconds between batch queries
    private static final int RATE_LIMIT_WAIT = 180000; // 3 minutes after 429
    private static final int MAX_RETRIES = 3;
    private static final String[] STOCK_SYMBOLS = {"^DJI", "^GSPC", "^IXIC", "AAPL"}; // DJIA, S&P 500, Nasdaq, Apple
    
    public static void main(String[] args) {
        // Create a queue to store stock prices and timestamps
        Queue<StockPrice> stockPrices = new LinkedList<>();
        
        // DateTimeFormatter for timestamps
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        
        System.out.println("Stock Market Application - Multi-Stock Price Tracker");
        System.out.println("Tracking symbols: " + String.join(", ", STOCK_SYMBOLS));
        System.out.println("Query interval: " + (QUERY_INTERVAL / 1000) + " seconds");
        System.out.println("Press Ctrl+C to stop the application.\n");
        
        // Query stocks with improved retry logic
        int queryCount = 0;
        int retryDelay = BASE_RETRY_DELAY;
        int consecutiveErrors = 0;
        
        while (true) {
            try {
                // Query multiple stocks in a single batch request (more efficient)
                Map<String, Stock> stocks = YahooFinance.get(STOCK_SYMBOLS);
                
                if (stocks != null && !stocks.isEmpty()) {
                    LocalDateTime timestamp = LocalDateTime.now();
                    boolean hasValidData = false;
                    
                    queryCount++;
                    consecutiveErrors = 0;
                    retryDelay = BASE_RETRY_DELAY; // Reset retry delay on success
                    
                    System.out.println("\n✓ Query #" + queryCount + " - Timestamp: " + timestamp.format(formatter));
                    
                    // Process each stock in the batch
                    for (String symbol : STOCK_SYMBOLS) {
                        Stock stock = stocks.get(symbol);
                        if (stock != null && stock.getQuote() != null && stock.getQuote().getPrice() != null) {
                            double price = stock.getQuote().getPrice().doubleValue();
                            
                            // Create a new StockPrice object and add to queue
                            StockPrice stockPrice = new StockPrice(symbol, price, timestamp);
                            stockPrices.add(stockPrice);
                            
                            System.out.println("  " + symbol + ": $" + String.format("%.2f", price));
                            hasValidData = true;
                        } else {
                            System.out.println("  " + symbol + ": [No data]");
                        }
                    }
                    
                    if (hasValidData) {
                        System.out.println("Queue size: " + stockPrices.size());
                        System.out.println("Waiting " + (QUERY_INTERVAL / 1000) + " seconds before next query...");
                        Thread.sleep(QUERY_INTERVAL);
                    } else {
                        System.out.println("⚠ No valid data retrieved");
                        consecutiveErrors++;
                        if (consecutiveErrors < MAX_RETRIES) {
                            System.out.println("Retrying in " + (retryDelay / 1000) + " seconds...");
                            Thread.sleep(retryDelay);
                            retryDelay = Math.min(retryDelay * 2, MAX_RETRY_DELAY);
                        } else {
                            System.out.println("Max retries exceeded. Waiting " + (RATE_LIMIT_WAIT / 1000) + 
                                             " seconds before resuming normal queries...");
                            Thread.sleep(RATE_LIMIT_WAIT);
                            consecutiveErrors = 0;
                            retryDelay = BASE_RETRY_DELAY;
                        }
                    }
                } else {
                    System.out.println("⚠ Error: Could not retrieve stock data (null response)");
                    consecutiveErrors++;
                    if (consecutiveErrors < MAX_RETRIES) {
                        System.out.println("Retrying in " + (retryDelay / 1000) + " seconds...");
                        Thread.sleep(retryDelay);
                        retryDelay = Math.min(retryDelay * 2, MAX_RETRY_DELAY);
                    } else {
                        System.out.println("Max retries exceeded. Waiting " + (RATE_LIMIT_WAIT / 1000) + 
                                         " seconds before resuming normal queries...");
                        Thread.sleep(RATE_LIMIT_WAIT);
                        consecutiveErrors = 0;
                        retryDelay = BASE_RETRY_DELAY;
                    }
                }
                
            } catch (IOException e) {
                String errorMsg = e.getMessage();
                consecutiveErrors++;
                
                // Check if it's a rate limit error (429)
                if (errorMsg != null && errorMsg.contains("429")) {
                    System.out.println("⛔ Rate limit (429) detected!");
                    System.out.println("Backing off for " + (RATE_LIMIT_WAIT / 1000) + " seconds...");
                    try {
                        Thread.sleep(RATE_LIMIT_WAIT);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    consecutiveErrors = 0;
                    retryDelay = BASE_RETRY_DELAY;
                } else {
                    System.out.println("⚠ IOException: " + errorMsg);
                    if (consecutiveErrors < MAX_RETRIES) {
                        System.out.println("Retry attempt " + consecutiveErrors + "/" + MAX_RETRIES + 
                                         " - waiting " + (retryDelay / 1000) + " seconds...");
                        try {
                            Thread.sleep(retryDelay);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                        retryDelay = Math.min(retryDelay * 2, MAX_RETRY_DELAY);
                    } else {
                        System.out.println("Max retries exceeded. Waiting " + (RATE_LIMIT_WAIT / 1000) + 
                                         " seconds before resuming...");
                        try {
                            Thread.sleep(RATE_LIMIT_WAIT);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                        consecutiveErrors = 0;
                        retryDelay = BASE_RETRY_DELAY;
                    }
                }
            } catch (InterruptedException e) {
                System.out.println("\n✓ Application interrupted gracefully");
                System.out.println("Total successful queries: " + queryCount);
                System.out.println("Final queue size: " + stockPrices.size());
                if (stockPrices.size() > 0) {
                    System.out.println("\nStored prices:");
                    for (StockPrice sp : stockPrices) {
                        System.out.println("  " + sp);
                    }
                }
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}
