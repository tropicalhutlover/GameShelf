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

    private boolean promptYesNo(String label) {
        while (true) {
            String ans = prompt(label);
            if ("y".equalsIgnoreCase(ans)) return true;
            if ("n".equalsIgnoreCase(ans)) return false;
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
            } else if (choice == 2) {
                myCart(user);
            } else if (choice == 3) {
                myWishlist(user);
            } else if (choice == 4) {
                myWallet(user);
            } else if (choice == 5) {
                myLibrary(user);
            } else if (choice == 6) {
                myRentals(user);
            } else if (choice == 7) {
                orderHistory(user);
            } else if (choice == 8) {
                myProfile(user);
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
            } else if (choice == 1) {
                manageGames();
            } else if (choice == 2) {
                handleRestock();
            } else if (choice == 3) {
                handleUpdateOrderStatus();
            } else if (choice == 4) {
                rentalManagement();
            } else if (choice == 5) {
                manageCustomers();
            } else if (choice == 6) {
                viewSalesAndRentalSummary();
            }
        }
    }

    private void manageGames() {
        while (true) {
            printHeading("MANAGE GAMES");
            System.out.println("1. View all games");
            System.out.println("2. Add a game");
            System.out.println("3. Edit a game");
            System.out.println("4. Delist a game");
            System.out.println("0. Back");
            int choice = readMenuChoice(4);
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                viewAllGames();
            } else if (choice == 2) {
                handleAddGame();
            } else if (choice == 3) {
                handleEditGame();
            } else if (choice == 4) {
                handleDelistGame();
            }
        }
    }

    private void viewAllGames() {
        List<Game> games = logic.getAllGames();
        System.out.printf("%-6s%-32s%-10s%-14s%-8s%s%n",
                "ID", "Title", "Format", "Price", "Stock", "Status");
        for (Game g : games) {
            String title = g.title.length() > 32 ? g.title.substring(0, 29) + "..." : g.title;
            String priceStr = "PHP " + CsvUtil.formatDecimal(g.price);
            String stockStr = "Digital".equals(g.format) ? "-" : String.valueOf(g.stock);
            System.out.printf("%-6s%-32s%-10s%-14s%-8s%s%n",
                    g.gameId, title, g.format, priceStr, stockStr, g.status);
        }
        pause();
    }

    private void handleAddGame() {
        try {
            String title = prompt("Title: ");
            logic.validateNoControlChars(title);
            if (title.isEmpty() || title.length() > 40) {
                throw new SystemException("Title must be 1-40 characters.");
            }

            String rawFormat = prompt("Format (1=Digital, 2=Physical, 3=Board): ");
            int fmtChoice;
            try {
                fmtChoice = Integer.parseInt(rawFormat);
            } catch (NumberFormatException e) {
                throw new SystemException("Invalid input. Enter a number.");
            }
            if (fmtChoice < 1 || fmtChoice > 3) {
                throw new SystemException("Invalid choice. Enter a number from 1 to 3.");
            }
            String format = switch (fmtChoice) {
                case 1 -> "Digital";
                case 2 -> "Physical";
                default -> "Board";
            };

            String rawPrice = prompt("Price: ");
            double price;
            try {
                price = Double.parseDouble(rawPrice);
            } catch (NumberFormatException e) {
                throw new SystemException("Invalid input. Enter a number.");
            }
            if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0) {
                throw new SystemException("Price must be greater than 0.");
            }

            boolean isRentable = false;
            double fee3 = 0.0;
            double fee7 = 0.0;
            double fee14 = 0.0;
            int stock = 0;

            if (!"Digital".equals(format)) {
                isRentable = promptYesNo("Rentable? (y/n) ");
                if (isRentable) {
                    fee3 = readRentalFee("Rental fee for 3 days: ");
                    fee7 = readRentalFee("Rental fee for 7 days: ");
                    fee14 = readRentalFee("Rental fee for 14 days: ");
                    if (fee3 > fee7 || fee7 > fee14) {
                        throw new SystemException("Rental fees must not decrease: 3 days <= 7 days <= 14 days.");
                    }
                }
                String rawStock = prompt("Starting stock: ");
                try {
                    stock = Integer.parseInt(rawStock);
                } catch (NumberFormatException e) {
                    throw new SystemException("Stock must be a whole number of 0 or more.");
                }
                if (stock < 0) {
                    throw new SystemException("Stock must be a whole number of 0 or more.");
                }
            }

            Game created = logic.addGame(title, format, price, isRentable, fee3, fee7, fee14, stock);
            System.out.println("Game " + created.gameId + " added.");
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private double readRentalFee(String label) {
        String raw = prompt(label);
        double fee;
        try {
            fee = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new SystemException("Rental fees must be 0 or more.");
        }
        if (Double.isNaN(fee) || Double.isInfinite(fee) || fee < 0) {
            throw new SystemException("Rental fees must be 0 or more.");
        }
        return fee;
    }

    private void handleEditGame() {
        String id = prompt("Game ID: ");
        try {
            Game g = logic.requireGameById(id);

            String rawTitle = prompt("Title [" + g.title + "]: ");
            String newTitle = rawTitle.isEmpty() ? g.title : rawTitle;
            logic.validateNoControlChars(newTitle);
            if (newTitle.length() > 40) {
                throw new SystemException("Title must be 1-40 characters.");
            }

            String rawPrice = prompt("Price [" + CsvUtil.formatDecimal(g.price) + "]: ");
            double newPrice = g.price;
            if (!rawPrice.isEmpty()) {
                try {
                    newPrice = Double.parseDouble(rawPrice);
                } catch (NumberFormatException e) {
                    throw new SystemException("Invalid input. Enter a number.");
                }
                if (Double.isNaN(newPrice) || Double.isInfinite(newPrice) || newPrice <= 0) {
                    throw new SystemException("Price must be greater than 0.");
                }
            }

            boolean newRentable = false;
            double newFee3 = 0.0;
            double newFee7 = 0.0;
            double newFee14 = 0.0;

            if (!"Digital".equals(g.format)) {
                String currentRentable = g.isRentable ? "y" : "n";
                while (true) {
                    String rawRent = prompt("Rentable? (y/n) [" + currentRentable + "]: ");
                    if (rawRent.isEmpty()) {
                        newRentable = g.isRentable;
                        break;
                    } else if ("y".equalsIgnoreCase(rawRent)) {
                        newRentable = true;
                        break;
                    } else if ("n".equalsIgnoreCase(rawRent)) {
                        newRentable = false;
                        break;
                    }
                }

                if (newRentable) {
                    newFee3 = readOptionalRentalFee("Rental fee for 3 days [" + CsvUtil.formatDecimal(g.rentalFee3) + "]: ", g.rentalFee3);
                    newFee7 = readOptionalRentalFee("Rental fee for 7 days [" + CsvUtil.formatDecimal(g.rentalFee7) + "]: ", g.rentalFee7);
                    newFee14 = readOptionalRentalFee("Rental fee for 14 days [" + CsvUtil.formatDecimal(g.rentalFee14) + "]: ", g.rentalFee14);
                    if (newFee3 > newFee7 || newFee7 > newFee14) {
                        throw new SystemException("Rental fees must not decrease: 3 days <= 7 days <= 14 days.");
                    }
                }
            }

            logic.editGame(g, newTitle, newPrice, newRentable, newFee3, newFee7, newFee14);
            System.out.println("Game " + g.gameId + " updated.");
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private double readOptionalRentalFee(String label, double currentVal) {
        String raw = prompt(label);
        if (raw.isEmpty()) {
            return currentVal;
        }
        double fee;
        try {
            fee = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new SystemException("Rental fees must be 0 or more.");
        }
        if (Double.isNaN(fee) || Double.isInfinite(fee) || fee < 0) {
            throw new SystemException("Rental fees must be 0 or more.");
        }
        return fee;
    }

    private void handleDelistGame() {
        String id = prompt("Game ID: ");
        try {
            Game g = logic.requireGameById(id);
            if ("Delisted".equals(g.status)) {
                throw new SystemException("Game is already delisted.");
            }
            if (promptYesNo("Delist " + g.title + "? (y/n) ")) {
                logic.delistGame(g);
                System.out.println("Game " + g.gameId + " delisted.");
            }
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void handleRestock() {
        String id = prompt("Game ID: ");
        try {
            Game g = logic.requireGameById(id);
            if ("Digital".equals(g.format)) {
                throw new SystemException("Digital games do not use stock.");
            }
            if ("Delisted".equals(g.status)) {
                throw new SystemException("Delisted games cannot be restocked.");
            }
            String rawCopies = prompt("Copies to add: ");
            int copies;
            try {
                copies = Integer.parseInt(rawCopies);
            } catch (NumberFormatException e) {
                throw new SystemException("Copies must be a whole number of 1 or more.");
            }
            logic.restockGame(g, copies);
            System.out.println(g.title + " restocked. Stock is now " + g.stock + ".");
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void handleUpdateOrderStatus() {
        while (true) {
            List<Order> pending = logic.getPendingOrders();
            if (pending.isEmpty()) {
                System.out.println("No orders need updating.");
                pause();
                return;
            }

            System.out.printf("%-6s%-12s%-14s%-11s%s%n",
                    "ID", "Date", "Customer", "Method", "Status");
            for (Order o : pending) {
                String username = logic.getUsernameById(o.userId);
                System.out.printf("%-6s%-12s%-14s%-11s%s%n",
                        o.orderId, o.orderDate, username, o.deliveryMethod, o.status);
            }

            String input = prompt("Order ID (0 to go back): ");
            if ("0".equals(input)) {
                return;
            }

            try {
                Order order = logic.requirePendingOrder(input);
                String nextStatus = logic.getNextOrderStatus(order);
                if (promptYesNo("Mark order " + order.orderId + " as '" + nextStatus + "'? (y/n) ")) {
                    logic.advanceOrderStatus(order);
                    System.out.println("Order " + order.orderId + " updated to " + order.status + ".");
                }
            } catch (SystemException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void rentalManagement() {
        while (true) {
            printHeading("RENTAL MANAGEMENT");
            System.out.println("1. View active and overdue rentals");
            System.out.println("2. Mark a rental as returned");
            System.out.println("0. Back");
            int choice = readMenuChoice(2);
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                viewUnreturnedRentals();
            } else if (choice == 2) {
                handleMarkRentalReturned();
            }
        }
    }

    private void viewUnreturnedRentals() {
        List<Rental> rentals = logic.getUnreturnedRentals();
        if (rentals.isEmpty()) {
            System.out.println("No active or overdue rentals.");
        } else {
            System.out.printf("%-6s%-14s%-20s%-12s%s%n",
                    "ID", "Customer", "Game", "Due", "Status");
            for (Rental r : rentals) {
                String username = logic.getUsernameById(r.userId);
                Game g = logic.findGameByIdIncludingDelisted(r.gameId);
                String title = (g != null) ? g.title : r.gameId;
                if (title.length() > 19) {
                    title = title.substring(0, 16) + "...";
                }
                String status = logic.getEffectiveRentalStatus(r);
                System.out.printf("%-6s%-14s%-20s%-12s%s%n",
                        r.rentalId, username, title, r.dueDate, status);
            }
        }
        pause();
    }

    private void handleMarkRentalReturned() {
        String id = prompt("Rental ID: ");
        try {
            Rental r = logic.requireRentalById(id);
            if ("Returned".equals(r.status) || (r.returnDate != null && !r.returnDate.isEmpty())) {
                throw new SystemException("This rental has already been returned.");
            }
            if (promptYesNo("Mark rental " + r.rentalId + " as returned? (y/n) ")) {
                logic.markRentalReturned(r);
                System.out.println("Rental " + r.rentalId + " marked as returned.");
            }
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void manageCustomers() {
        while (true) {
            printHeading("MANAGE CUSTOMERS");
            System.out.println("1. View customers");
            System.out.println("2. View a customer's rentals");
            System.out.println("3. Deactivate a customer");
            System.out.println("0. Back");
            int choice = readMenuChoice(3);
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                viewCustomers();
            } else if (choice == 2) {
                handleViewCustomerRentals();
            } else if (choice == 3) {
                handleDeactivateCustomer();
            }
        }
    }

    private void viewCustomers() {
        List<User> customers = logic.getCustomers();
        System.out.printf("%-6s%-14s%-23s%-14s%s%n",
                "ID", "Username", "Full name", "Wallet", "Status");
        for (User u : customers) {
            String fullName = u.fullName.length() > 22
                    ? u.fullName.substring(0, 19) + "..."
                    : u.fullName;
            String walletStr = "PHP " + CsvUtil.formatDecimal(u.walletBalance);
            System.out.printf("%-6s%-14s%-23s%-14s%s%n",
                    u.userId, u.username, fullName, walletStr, u.status);
        }
        pause();
    }

    private void handleViewCustomerRentals() {
        String id = prompt("Customer ID: ");
        try {
            User customer = logic.requireCustomerById(id);
            List<Rental> rentals = logic.getUserRentals(customer.userId);
            if (rentals.isEmpty()) {
                System.out.println("You have no rentals.");
            } else {
                System.out.printf("%-6s%-26s%-12s%-12s%-12s%s%n",
                        "ID", "Game", "Rented", "Due", "Returned", "Status");
                for (Rental r : rentals) {
                    Game g = logic.findGameByIdIncludingDelisted(r.gameId);
                    String title = (g != null) ? g.title : r.gameId;
                    if (title.length() > 25) {
                        title = title.substring(0, 22) + "...";
                    }
                    String returned = (r.returnDate == null || r.returnDate.isEmpty()) ? "-" : r.returnDate;
                    String status = logic.getEffectiveRentalStatus(r);
                    System.out.printf("%-6s%-26s%-12s%-12s%-12s%s%n",
                            r.rentalId, title, r.startDate, r.dueDate, returned, status);
                }
            }
            pause();
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void handleDeactivateCustomer() {
        String id = prompt("Customer ID: ");
        try {
            User customer = logic.requireCustomerById(id);
            if ("Deactivated".equals(customer.status)) {
                throw new SystemException("This account is already deactivated.");
            }
            if (promptYesNo("Deactivate " + customer.username + "? (y/n) ")) {
                logic.deactivateCustomer(customer);
                System.out.println("Account " + customer.userId + " deactivated.");
            }
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void viewSalesAndRentalSummary() {
        Logic.SalesRentalSummary s = logic.getSalesAndRentalSummary();
        System.out.println("SALES AND RENTAL SUMMARY");
        System.out.println("Orders placed          : " + s.ordersPlaced);
        System.out.println("Sales (purchases)      : PHP " + CsvUtil.formatDecimal(s.salesTotal));
        System.out.println("Rental income          : PHP " + CsvUtil.formatDecimal(s.rentalIncome));
        System.out.println("Total income           : PHP " + CsvUtil.formatDecimal(s.totalIncome));
        System.out.println("Active rentals         : " + s.activeRentals);
        System.out.println("Overdue rentals        : " + s.overdueRentals);
        System.out.println("Returned rentals       : " + s.returnedRentals);
        pause();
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
            } else if (choice == 1) {
                try {
                    int qty = 1;
                    if (!"Digital".equals(g.format)) {
                        String rawQty = prompt("Quantity: ");
                        try {
                            qty = Integer.parseInt(rawQty);
                        } catch (NumberFormatException e) {
                            throw new SystemException("Invalid quantity. Enter a whole number of 1 or more.");
                        }
                    }
                    logic.addToCart(user, g.gameId, "BUY", 0, qty);
                    System.out.println("Added to your cart.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            } else if (choice == 2) {
                try {
                    if ("Digital".equals(g.format)) {
                        throw new SystemException("Digital games cannot be rented.");
                    }
                    if (!g.isRentable) {
                        throw new SystemException("This game is not available for rent.");
                    }
                    if (logic.hasOverdueRental(user.userId)) {
                        throw new SystemException("You have an overdue rental. Return it before renting again.");
                    }
                    String rawDays = prompt("Rental period (3, 7, or 14 days): ");
                    int days;
                    try {
                        days = Integer.parseInt(rawDays);
                    } catch (NumberFormatException e) {
                        throw new SystemException("Rental period must be 3, 7, or 14 days.");
                    }
                    if (days != 3 && days != 7 && days != 14) {
                        throw new SystemException("Rental period must be 3, 7, or 14 days.");
                    }
                    String rawQty = prompt("Quantity: ");
                    int qty;
                    try {
                        qty = Integer.parseInt(rawQty);
                    } catch (NumberFormatException e) {
                        throw new SystemException("Invalid quantity. Enter a whole number of 1 or more.");
                    }
                    logic.addToCart(user, g.gameId, "RENT", days, qty);
                    System.out.println("Added to your cart.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            } else if (choice == 3) {
                try {
                    logic.addToWishlist(user, g.gameId);
                    System.out.println("Added to your wishlist.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    private void myWallet(User user) {
        while (true) {
            System.out.println("MY WALLET");
            System.out.println("Balance: PHP " + CsvUtil.formatDecimal(user.walletBalance));
            System.out.println();
            System.out.println("1. Add funds");
            System.out.println("2. Transaction history");
            System.out.println("0. Back");
            int choice = readMenuChoice(2);
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                String raw = prompt("Amount to add: ");
                try {
                    double amount = Double.parseDouble(raw);
                    logic.addFunds(user, amount);
                    System.out.println("Added PHP " + CsvUtil.formatDecimal(amount)
                            + " to your wallet. New balance: PHP "
                            + CsvUtil.formatDecimal(user.walletBalance) + ".");
                } catch (NumberFormatException e) {
                    System.out.println("Invalid amount. Enter a number greater than 0.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            } else if (choice == 2) {
                List<Transaction> txs = logic.getUserTransactions(user.userId);
                if (txs.isEmpty()) {
                    System.out.println("No transactions yet.");
                } else {
                    System.out.printf("%-12s%-10s%-14s%-14s%s%n",
                            "Date", "Type", "Amount", "Balance", "Order");
                    for (Transaction t : txs) {
                        System.out.printf("%-12s%-10s%-14s%-14s%s%n",
                                t.date,
                                t.type,
                                "PHP " + CsvUtil.formatDecimal(t.amount),
                                "PHP " + CsvUtil.formatDecimal(t.balanceAfter),
                                t.orderId);
                    }
                }
                pause();
            }
        }
    }

    private void myLibrary(User user) {
        System.out.println("MY LIBRARY");
        List<Logic.LibraryEntry> entries = logic.getUserLibrary(user.userId);
        if (entries.isEmpty()) {
            System.out.println("You do not own any digital games yet.");
        } else {
            System.out.printf("%-6s%-32s%s%n", "ID", "Title", "Purchased");
            for (Logic.LibraryEntry entry : entries) {
                String title = entry.title.length() > 32
                        ? entry.title.substring(0, 29) + "..."
                        : entry.title;
                System.out.printf("%-6s%-32s%s%n", entry.gameId, title, entry.purchasedDate);
            }
        }
        pause();
    }

    private void orderHistory(User user) {
        while (true) {
            System.out.println("ORDER HISTORY");
            List<Order> orders = logic.getUserOrders(user.userId);
            if (orders.isEmpty()) {
                System.out.println("You have no orders yet.");
                pause();
                return;
            }
            System.out.printf("%-6s%-12s%-11s%-14s%s%n",
                    "ID", "Date", "Method", "Total", "Status");
            for (Order o : orders) {
                System.out.printf("%-6s%-12s%-11s%-14s%s%n",
                        o.orderId,
                        o.orderDate,
                        o.deliveryMethod,
                        "PHP " + CsvUtil.formatDecimal(o.total),
                        o.status);
            }
            String input = prompt("Enter an order ID to view its items (0 to go back): ");
            if ("0".equals(input)) {
                return;
            }
            try {
                Order order = logic.findUserOrder(user.userId, input);
                List<OrderItem> items = logic.getOrderItems(order.orderId);
                System.out.println("Order " + order.orderId + " (" + order.deliveryMethod + ") - " + order.status);
                System.out.printf("%-27s%-14s%-5s%s%n", "Game", "Type", "Qty", "Line Total");
                for (OrderItem item : items) {
                    Game g = logic.findGameByIdIncludingDelisted(item.gameId);
                    String title = (g != null) ? g.title : item.gameId;
                    if (title.length() > 26) {
                        title = title.substring(0, 23) + "...";
                    }
                    String type = "RENT".equals(item.mode)
                            ? "Rent " + item.rentalDays + " days"
                            : "Buy";
                    System.out.printf("%-27s%-14s%-5dPHP %s%n",
                            title, type, item.quantity, CsvUtil.formatDecimal(item.lineTotal));
                }
                pause();
            } catch (SystemException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void myProfile(User user) {
        while (true) {
            System.out.println("MY PROFILE");
            System.out.println("Username : " + user.username);
            System.out.println("Full name: " + user.fullName);
            System.out.println("Email    : " + user.email);
            System.out.println();
            System.out.println("1. Edit full name");
            System.out.println("2. Edit email");
            System.out.println("0. Back");
            int choice = readMenuChoice(2);
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                String newName = prompt("Full name: ");
                try {
                    logic.updateFullName(user, newName);
                    System.out.println("Profile updated.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            } else if (choice == 2) {
                String newEmail = prompt("Email: ");
                try {
                    logic.updateEmail(user, newEmail);
                    System.out.println("Profile updated.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    private void myCart(User user) {
        while (true) {
            List<CartItem> items = logic.getUserCart(user.userId);
            if (items.isEmpty()) {
                System.out.println("Your cart is empty.");
                return;
            }
            System.out.println("MY CART");
            System.out.printf("%-3s%-27s%-14s%-5s%s%n", "#", "Game", "Type", "Qty", "Amount");
            double subtotal = 0.0;
            for (int i = 0; i < items.size(); i++) {
                CartItem item = items.get(i);
                Game g = logic.findGameByIdIncludingDelisted(item.gameId);
                String title = (g != null) ? g.title : item.gameId;
                if (title.length() > 26) {
                    title = title.substring(0, 23) + "...";
                }
                String type = "RENT".equals(item.mode)
                        ? "Rent " + item.rentalDays + " days"
                        : "Buy";
                double lineTotal = logic.getCartItemLineTotal(item);
                subtotal += lineTotal;
                System.out.printf("%-3d%-27s%-14s%-5dPHP %s%n",
                        i + 1, title, type, item.quantity, CsvUtil.formatDecimal(lineTotal));
            }
            System.out.println("Subtotal: PHP " + CsvUtil.formatDecimal(subtotal));
            System.out.println("Total   : PHP " + CsvUtil.formatDecimal(subtotal));
            System.out.println();
            System.out.println("1. Remove an item");
            System.out.println("2. Checkout");
            System.out.println("0. Back");

            int choice = readMenuChoice(2);
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                String raw = prompt("Item number to remove: ");
                try {
                    int idx = Integer.parseInt(raw);
                    logic.removeFromCart(user, idx);
                    System.out.println("Item removed.");
                } catch (NumberFormatException e) {
                    System.out.println("Invalid item number.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            } else if (choice == 2) {
                handleCheckout(user, subtotal);
                return;
            }
        }
    }

    private void handleCheckout(User user, double total) {
        List<CartItem> items = logic.getUserCart(user.userId);
        if (items.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }

        String method = "Email";
        String address = "N/A";
        if (logic.cartHasPhysicalOrBoard(user.userId)) {
            System.out.println("Delivery method:");
            System.out.println("1. Pick-up");
            System.out.println("2. Delivery");
            int dChoice;
            while (true) {
                String raw = prompt("> ");
                try {
                    dChoice = Integer.parseInt(raw);
                    if (dChoice == 1 || dChoice == 2) break;
                    System.out.println("Invalid choice. Enter a number from 0 to 2.");
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input. Enter a number.");
                }
            }
            if (dChoice == 1) {
                method = "Pick-up";
            } else {
                method = "Delivery";
                address = prompt("Delivery address: ");
                if (address.isEmpty()) {
                    System.out.println("A delivery address is required.");
                    return;
                }
            }
        }

        System.out.println("Total to pay: PHP " + CsvUtil.formatDecimal(total)
                + " (wallet balance: PHP " + CsvUtil.formatDecimal(user.walletBalance) + ")");
        String confirm;
        while (true) {
            confirm = prompt("Confirm payment? (y/n) ");
            if ("y".equalsIgnoreCase(confirm) || "n".equalsIgnoreCase(confirm)) break;
        }
        if ("n".equalsIgnoreCase(confirm)) {
            System.out.println("Checkout cancelled.");
            return;
        }

        try {
            List<Order> created = logic.checkout(user, method, address);
            for (Order o : created) {
                System.out.println("Order " + o.orderId + " placed (" + o.deliveryMethod
                        + "). Status: " + o.status + ".");
                System.out.println("Total paid: PHP " + CsvUtil.formatDecimal(o.total) + ".");
            }
        } catch (SystemException e) {
            System.out.println(e.getMessage());
        }
    }

    private void myWishlist(User user) {
        while (true) {
            List<Game> games = logic.getUserWishlistGames(user.userId);
            if (games.isEmpty()) {
                System.out.println("Your wishlist is empty.");
                return;
            }
            System.out.println("MY WISHLIST");
            System.out.printf("%-3s%-27s%-10s%s%n", "#", "Game", "Format", "Price");
            for (int i = 0; i < games.size(); i++) {
                Game g = games.get(i);
                String title = g.title.length() > 26 ? g.title.substring(0, 23) + "..." : g.title;
                System.out.printf("%-3d%-27s%-10sPHP %s%n",
                        i + 1, title, g.format, CsvUtil.formatDecimal(g.price));
            }
            System.out.println();
            System.out.println("1. Remove an item");
            System.out.println("2. Move an item to cart");
            System.out.println("0. Back");

            int choice = readMenuChoice(2);
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                String raw = prompt("Item number to remove: ");
                try {
                    int idx = Integer.parseInt(raw);
                    logic.removeFromWishlist(user, idx);
                    System.out.println("Removed from your wishlist.");
                } catch (NumberFormatException e) {
                    System.out.println("Invalid item number.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            } else if (choice == 2) {
                String raw = prompt("Item number to move to cart: ");
                try {
                    int idx = Integer.parseInt(raw);
                    logic.moveWishlistToCart(user, idx);
                    System.out.println("Moved to your cart.");
                } catch (NumberFormatException e) {
                    System.out.println("Invalid item number.");
                } catch (SystemException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    private void myRentals(User user) {
        System.out.println("MY RENTALS");
        List<Rental> rentals = logic.getUserRentals(user.userId);
        if (rentals.isEmpty()) {
            System.out.println("You have no rentals.");
        } else {
            System.out.printf("%-6s%-26s%-12s%-12s%-12s%s%n",
                    "ID", "Game", "Rented", "Due", "Returned", "Status");
            for (Rental r : rentals) {
                Game g = logic.findGameByIdIncludingDelisted(r.gameId);
                String title = (g != null) ? g.title : r.gameId;
                if (title.length() > 25) {
                    title = title.substring(0, 22) + "...";
                }
                String returned = (r.returnDate == null || r.returnDate.isEmpty()) ? "-" : r.returnDate;
                String status = logic.getEffectiveRentalStatus(r);
                System.out.printf("%-6s%-26s%-12s%-12s%-12s%s%n",
                        r.rentalId, title, r.startDate, r.dueDate, returned, status);
            }
        }
        pause();
    }
}