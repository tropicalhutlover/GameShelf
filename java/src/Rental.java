public class Rental {
    public String rentalId;
    public String orderId;
    public String userId;
    public String gameId;
    public String startDate;
    public String dueDate;
    public String returnDate;
    public String status;

    public Rental(String rentalId, String orderId, String userId, String gameId,
                  String startDate, String dueDate, String returnDate, String status) {
        this.rentalId = rentalId;
        this.orderId = orderId;
        this.userId = userId;
        this.gameId = gameId;
        this.startDate = startDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.status = status;
    }
}