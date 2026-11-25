
public class Game {
    public String gameId;
    public String title;
    public String format;
    public double price;
    public boolean isRentable;
    public double rentalFee3;
    public double rentalFee7;
    public double rentalFee14;
    public int stock;
    public String status;

    public Game(String gameId, String title, String format, double price,
                boolean isRentable, double rentalFee3, double rentalFee7,
                double rentalFee14, int stock, String status) {
        this.gameId = gameId;
        this.title = title;
        this.format = format;
        this.price = price;
        this.isRentable = isRentable;
        this.rentalFee3 = rentalFee3;
        this.rentalFee7 = rentalFee7;
        this.rentalFee14 = rentalFee14;
        this.stock = stock;
        this.status = status;
    }

    public double getRentalFee(int days) {
        return switch (days) {
            case 3 -> rentalFee3;
            case 7 -> rentalFee7;
            case 14 -> rentalFee14;
            default -> throw new SystemException("Rental period must be 3, 7, or 14 days.");
        };
    }
}