
public class User {
    public String userId;
    public String username;
    public String password;
    public String fullName;
    public String email;
    public String role;
    public double walletBalance;
    public String status;

    public User(String userId, String username, String password, String fullName,
                String email, String role, double walletBalance, String status) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.walletBalance = walletBalance;
        this.status = status;
    }
}