package stock_market_app;

import org.junit.Test;
import static org.junit.Assert.*;

public class AppTest {
    @Test
    public void testStockPriceClass() {
        // Test the StockPrice data class
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        StockPrice sp = new StockPrice("^DJI", 35000.50, now);
        
        assertEquals("^DJI", sp.getTicker());
        assertEquals(35000.50, sp.getPrice(), 0.01);
        assertEquals(now, sp.getTimestamp());
    }
}
