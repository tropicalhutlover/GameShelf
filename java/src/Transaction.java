public class Transaction {
    public String transactionId;
    public String userId;
    public String date;
    public String type;
    public double amount;
    public double balanceAfter;
    public String orderId;

    public Transaction(String transactionId, String userId, String date, String type,
                       double amount, double balanceAfter, String orderId) {
        this.transactionId = transactionId;
        this.userId = userId;
        this.date = date;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.orderId = orderId;
    }
}