public class OrderItem {
    public String orderId;
    public String gameId;
    public String mode;
    public int rentalDays;
    public int quantity;
    public double lineTotal;

    public OrderItem(String orderId, String gameId, String mode, int rentalDays,
                     int quantity, double lineTotal) {
        this.orderId = orderId;
        this.gameId = gameId;
        this.mode = mode;
        this.rentalDays = rentalDays;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
    }
}