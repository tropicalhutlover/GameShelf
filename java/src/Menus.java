import java.util.List;
import java.util.Scanner;

public class Menus {
    private static final String LINE = "============================================================";
    private final Logic logic;
    private final Scanner scanner;

    public Menus(Logic logic, Scanner scanner) {
        this.logic = logic;
        this.scanner = scanner;
    }

    private String prompt(String label) {
        System.out.print(label);
        if (!scanner.hasNextLine()) {
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    private void printHeading(String title) {
        System.out.println(LINE);
        System.out.println("  " + title);
        System.out.println(LINE);
    }

    private void pause() {
        System.out.print("Press Enter to continue...");
        if (scanner.hasNextLine()) {
            scanner.nextLine();
        }
    }

    private int readMenuChoice(int max) {
        while (true) {
            String raw = prompt("> ");
            try {
                int choice = Integer.parseInt(raw);
                if (choice < 0 || choice > max) {
                    System.out.println("Invalid choice. Enter a number from 0 to " + max + ".");
                } else {
                    return choice;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Enter a number.");
            }
        }
    }

    public void printBanner() {
        System.out.println("============================================================");
        System.out.println("\u001B[0;97m \u001B[0;96;46m▒▓▓██\u001B[0;37m  \u001B[0;97m  \u001B[0;96;46m▒▓▓█\u001B[0;37m   \u001B[0;96;46m░▒\u001B[0;97m    \u001B[0;96;46m█\u001B[0;96m█\u001B[0;37m \u001B[0;97m \u001B[0;96;46m▒▓▓██\u001B[0;37m  \u001B[0;96m▄\u001B[0;96;46m▓▓▓▓█\u001B[0;96m▄\u001B[0;37m \u001B[0;97m \u001B[0;96;46m▒\u001B[0;36m▌\u001B[0;97m \u001B[0;96m▐\u001B[0;96;46m█\u001B[0;37m  \u001B[0;97m \u001B[0;96;46m▒▓▓██\u001B[0;37m  \u001B[0;96;46m▒▒\u001B[0;37m      \u001B[0;97m \u001B[0;96;46m▒▓▓██\u001B[0;37m \u001B[0m");
        System.out.println("\u001B[0;96;46m░▒\u001B[0;97m   \u001B[0;96;46m██\u001B[0;37m \u001B[0;97m \u001B[0;96;46m░▒\u001B[0;97m  \u001B[0;96;46m▓█\u001B[0;37m  \u001B[0;97m \u001B[0;96;46m░▒\u001B[0;36m▌\u001B[0;96m▐\u001B[0;96;46m▓█\u001B[0;37m  \u001B[0;96;46m░▒\u001B[0;97m   \u001B[0;96;46m██\u001B[0;37m \u001B[0;96;46m▒▒\u001B[0;97m   \u001B[0;36m \u001B[0;96;46m█\u001B[0;37m \u001B[0;96;46m░░\u001B[0;97m   \u001B[0;96;46m██\u001B[0;37m \u001B[0;96;46m░▒\u001B[0;97m   \u001B[0;96;46m██\u001B[0;37m \u001B[0;96;46m░▒\u001B[0;37m      \u001B[0;96;46m░▒\u001B[0;97m   \u001B[0;96;46m██\u001B[0m");
        System.out.println("\u001B[0;96;46m░░\u001B[0;37m      \u001B[0;96;46m ░\u001B[0;97m    \u001B[0;96;46m▓█\u001B[0;37m \u001B[0;97m \u001B[0;96;46m░░\u001B[0;96m▐▌\u001B[0;96;46m▓▓\u001B[0;37m  \u001B[0;96;46m░░\u001B[0;36m▄▄\u001B[0;37m    \u001B[0;96;46m░▒\u001B[0;96m▄▄▄▄\u001B[0;37m  \u001B[0;96;46m ░\u001B[0;36m▄▄▄\u001B[0;96;46m▓█\u001B[0;37m \u001B[0;96;46m░░\u001B[0;36m▄▄\u001B[0;37m    \u001B[0;96;46m░░\u001B[0;37m      \u001B[0;96;46m░░\u001B[0;36m▄▄\u001B[0;37m   \u001B[0m");
        System.out.println("\u001B[0;96;46m ░\u001B[0;97m \u001B[0;96m▀▀\u001B[0;96;46m▓▓\u001B[0;37m \u001B[0;96;46m  ░░▒▒▓▓\u001B[0;37m \u001B[0;97m \u001B[0;96;46m ░\u001B[0;97m  \u001B[0;96;46m▒▓\u001B[0;37m  \u001B[0;96;46m ░\u001B[0;36m▀▀\u001B[0;37m    \u001B[0;36m \u001B[0;96m▀▀▀▀\u001B[0;96;46m▓▓\u001B[0;37m \u001B[0;96;46m  \u001B[0;36m▀▀▀\u001B[0;96;46m▓▓\u001B[0;37m \u001B[0;96;46m ░\u001B[0;36m▀▀\u001B[0;37m    \u001B[0;96;46m ░\u001B[0;37m      \u001B[0;96;46m ░\u001B[0;36m▀▀\u001B[0;37m   \u001B[0m");
        System.out.println("\u001B[0;96;46m  \u001B[0;97m   \u001B[0;96;46m▒▓\u001B[0;37m \u001B[0;96;46m  \u001B[0;97m    \u001B[0;96;46m▒▓\u001B[0;37m \u001B[0;97m \u001B[0;96;46m  \u001B[0;97m  \u001B[0;96;46m▒▒\u001B[0;37m  \u001B[0;96;46m  \u001B[0;97m   \u001B[0;96;46m▒▓\u001B[0;37m \u001B[0;36m█ \u001B[0;97m   \u001B[0;96;46m▒▓\u001B[0;37m \u001B[0;96;46m  \u001B[0;97m   \u001B[0;96;46m▒▓\u001B[0;37m \u001B[0;96;46m  \u001B[0;97m   \u001B[0;96;46m▒▓\u001B[0;37m \u001B[0;96;46m  \u001B[0;97m   \u001B[0;96;46m▒▓\u001B[0;37m \u001B[0;96;46m  \u001B[0;37m     \u001B[0m");
        System.out.println("\u001B[0;97m \u001B[0;96;46m  ░░▒\u001B[0;37m  \u001B[0;97m \u001B[0;96;46m  \u001B[0;97m  \u001B[0;96;46m░▒\u001B[0;37m  \u001B[0;96;46m  \u001B[0;97m    \u001B[0;96;46m▒▒\u001B[0;37m \u001B[0;97m \u001B[0;96;46m  ░░▒\u001B[0;37m  \u001B[0;36m▀\u001B[0;96;46m \u001B[0;36m█\u001B[0;96;46m░░▒\u001B[0;36m▀\u001B[0;37m \u001B[0;97m \u001B[0;96;46m \u001B[0;36m▌\u001B[0;97m \u001B[0;96m▐\u001B[0;96;46m▒\u001B[0;37m  \u001B[0;97m \u001B[0;96;46m  ░░▒\u001B[0;37m  \u001B[0;97m \u001B[0;96;46m  ░░▒\u001B[0;37m  \u001B[0;36m█\u001B[0;96;46m \u001B[0;37m     \u001B[0m");
        System.out.println();
        System.out.println("       [ DIGITAL  |  PHYSICAL  |  TABLETOP  SYSTEM ]");
        System.out.println("============================================================");
    }

    public void startMenu() {
        while (true) {
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("0. Exit");
            int choice = readMenuChoice(2);
            if (choice == 0) {
                System.out.println("Goodbye!");
                return;
            } else if (choice == 1) {
                handleLogin();
            } else if (choice == 2) {
                handleRegister();
            }
        }
    }

    private void handleLogin() {
        String username = prompt("Username: ");
        String password = prompt("Password: ");
        try {
            User user = logic.login(username, password);
            System.out.println("Welcome, " + user.fullName + "!");
            if ("admin".equals(user.role)) {
                adminMenu(user);
            } else {
                customerMenu(user);
            }
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void handleRegister() {
        String username = prompt("Username: ");
        String password = prompt("Password: ");
        String fullName = prompt("Full name: ");
        String email = prompt("Email: ");
        try {
            logic.register(username, password, fullName, email);
            System.out.println("Account created. You can now log in.");
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void customerMenu(User user) {
        while (true) {
            printHeading("CUSTOMER MENU");
            System.out.println("1. Browse Games");
            System.out.println("2. My Cart");
            System.out.println("3. My Wishlist");
            System.out.println("4. My Wallet");
            System.out.println("5. My Library");
            System.out.println("6. My Rentals");
            System.out.println("7. Order History");
            System.out.println("8. My Profile");
            System.out.println("0. Logout");
            int choice = readMenuChoice(8);
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                browseGames(user);
            } else {
                System.out.println("***PLACEHOLDER***");
                pause();
            }
        }
    }

    private void adminMenu(User admin) {
        while (true) {
            printHeading("ADMIN MENU");
            System.out.println("1. Manage Games");
            System.out.println("2. Restock");
            System.out.println("3. Update Order Status");
            System.out.println("4. Rental Management");
            System.out.println("5. Manage Customers");
            System.out.println("6. Sales and Rental Summary");
            System.out.println("0. Logout");
            int choice = readMenuChoice(6);
            if (choice == 0) {
                return;
            } else {
                System.out.println("***PLACEHOLDER***");
                pause();
            }
        }
    }

    private void browseGames(User user) {
        while (true) {
            List<Game> games = logic.getCatalogGames();
            System.out.printf("%-6s%-32s%-10s%-14s%s%n", "ID", "Title", "Format", "Price", "Status");
            for (Game g : games) {
                String title = g.title.length() > 32 ? g.title.substring(0, 29) + "..." : g.title;
                String priceStr = "PHP " + CsvUtil.formatDecimal(g.price);
                System.out.printf("%-6s%-32s%-10s%-14s%s%n", g.gameId, title, g.format, priceStr, g.status);
            }
            String input = prompt("Enter a game ID to view details (0 to go back): ");
            if ("0".equals(input)) {
                return;
            }
            try {
                Game game = logic.findVisibleGame(input);
                gameDetails(user, game);
            } catch (SystemException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void gameDetails(User user, Game g) {
        while (true) {
            System.out.println(g.gameId + "  " + g.title);
            System.out.println("Format : " + g.format);
            System.out.println("Price  : PHP " + CsvUtil.formatDecimal(g.price));
            if (g.isRentable) {
                System.out.println("Rent   : 3 days PHP " + CsvUtil.formatDecimal(g.rentalFee3)
                        + " | 7 days PHP " + CsvUtil.formatDecimal(g.rentalFee7)
                        + " | 14 days PHP " + CsvUtil.formatDecimal(g.rentalFee14));
            } else {
                System.out.println("Rent   : Not rentable");
            }
            if ("Digital".equals(g.format)) {
                System.out.println("Stock  : Digital (unlimited)");
            } else {
                System.out.println("Stock  : " + g.stock + " available");
            }
            System.out.println("Status : " + g.status);
            System.out.println("1. Buy");
            System.out.println("2. Rent");
            System.out.println("3. Add to wishlist");
            System.out.println("0. Back");

            int choice = readMenuChoice(3);
            if (choice == 0) {
                return;
            } else {
                System.out.println("***PLACEHOLDER***");
            }
        }
    }
}