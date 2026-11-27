public class CartItem {
    public String userId;
    public String gameId;
    public String mode;
    public int rentalDays;
    public int quantity;

    public CartItem(String userId, String gameId, String mode, int rentalDays, int quantity) {
        this.userId = userId;
        this.gameId = gameId;
        this.mode = mode;
        this.rentalDays = rentalDays;
        this.quantity = quantity;
    }
}