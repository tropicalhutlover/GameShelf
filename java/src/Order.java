public class Order {
    public String orderId;
    public String userId;
    public String orderDate;
    public String deliveryMethod;
    public String deliveryAddress;
    public double total;
    public String status;

    public Order(String orderId, String userId, String orderDate, String deliveryMethod,
                 String deliveryAddress, double total, String status) {
        this.orderId = orderId;
        this.userId = userId;
        this.orderDate = orderDate;
        this.deliveryMethod = deliveryMethod;
        this.deliveryAddress = deliveryAddress;
        this.total = total;
        this.status = status;
    }
}