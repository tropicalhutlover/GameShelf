import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class Storage {
    private static final String DATA_DIR = "data";

    public List<User> users = new ArrayList<>();
    public List<Game> games = new ArrayList<>();
    public List<CartItem> cart = new ArrayList<>();
    public List<WishlistItem> wishlist = new ArrayList<>();
    public List<Order> orders = new ArrayList<>();
    public List<OrderItem> orderItems = new ArrayList<>();
    public List<Rental> rentals = new ArrayList<>();
    public List<Transaction> transactions = new ArrayList<>();

    public void loadAll() {
        users = loadUsers();
        games = loadGames();
        cart = loadCart();
        wishlist = loadWishlist();
        orders = loadOrders();
        orderItems = loadOrderItems();
        rentals = loadRentals();
        transactions = loadTransactions();
    }

    private List<String> readLines(String filename) {
        String pathStr = DATA_DIR + "/" + filename;
        Path path = Paths.get(DATA_DIR, filename);
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new SystemException("Data file not found: " + pathStr, true);
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            if (content.startsWith("\uFEFF")) {
                content = content.substring(1);
            }
            String[] rawLines = content.split("\\r?\\n");
            List<String> lines = new ArrayList<>();
            for (String line : rawLines) {
                if (!line.isEmpty()) {
                    lines.add(line);
                }
            }
            if (lines.isEmpty()) {
                throw new SystemException("Data file is damaged: " + pathStr + " (line 1)", true);
            }
            return lines;
        } catch (IOException e) {
            throw new SystemException("Data file is damaged: " + pathStr + " (line 1)", true);
        }
    }

    private SystemException damaged(String filename, int lineNum) {
        return new SystemException("Data file is damaged: " + DATA_DIR + "/" + filename + " (line " + lineNum + ")", true);
    }

    private boolean parseStrictBoolean(String val, String filename, int lineNum) {
        if ("true".equals(val)) return true;
        if ("false".equals(val)) return false;
        throw damaged(filename, lineNum);
    }

    private List<User> loadUsers() {
        String file = "users.csv";
        List<String> lines = readLines(file);
        List<User> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 8) throw damaged(file, lineNum);
                double balance = Double.parseDouble(cols.get(6));
                if (balance < 0) throw damaged(file, lineNum);
                String role = cols.get(5);
                String status = cols.get(7);
                if (!role.equals("user") && !role.equals("admin")) throw damaged(file, lineNum);
                if (!status.equals("Active") && !status.equals("Deactivated")) throw damaged(file, lineNum);
                list.add(new User(cols.get(0), cols.get(1), cols.get(2), cols.get(3),
                        cols.get(4), role, balance, status));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private List<Game> loadGames() {
        String file = "games.csv";
        List<String> lines = readLines(file);
        List<Game> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 10) throw damaged(file, lineNum);
                String format = cols.get(2);
                if (!format.equals("Digital") && !format.equals("Physical") && !format.equals("Board")) {
                    throw damaged(file, lineNum);
                }
                double price = Double.parseDouble(cols.get(3));
                boolean isRentable = parseStrictBoolean(cols.get(4), file, lineNum);
                double fee3 = Double.parseDouble(cols.get(5));
                double fee7 = Double.parseDouble(cols.get(6));
                double fee14 = Double.parseDouble(cols.get(7));
                int stock = Integer.parseInt(cols.get(8));
                String status = cols.get(9);
                if (!status.equals("Available") && !status.equals("Out of Stock") && !status.equals("Delisted")) {
                    throw damaged(file, lineNum);
                }
                list.add(new Game(cols.get(0), cols.get(1), format, price, isRentable,
                        fee3, fee7, fee14, stock, status));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private List<CartItem> loadCart() {
        String file = "cart.csv";
        List<String> lines = readLines(file);
        List<CartItem> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 5) throw damaged(file, lineNum);
                String mode = cols.get(2);
                if (!mode.equals("BUY") && !mode.equals("RENT")) throw damaged(file, lineNum);
                int rentalDays = Integer.parseInt(cols.get(3));
                if (mode.equals("BUY") && rentalDays != 0) throw damaged(file, lineNum);
                if (mode.equals("RENT") && rentalDays != 3 && rentalDays != 7 && rentalDays != 14) {
                    throw damaged(file, lineNum);
                }
                int quantity = Integer.parseInt(cols.get(4));
                if (quantity < 1) throw damaged(file, lineNum);
                list.add(new CartItem(cols.get(0), cols.get(1), mode, rentalDays, quantity));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private List<WishlistItem> loadWishlist() {
        String file = "wishlist.csv";
        List<String> lines = readLines(file);
        List<WishlistItem> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 2) throw damaged(file, lineNum);
                if (cols.get(0).isEmpty() || cols.get(1).isEmpty()) throw damaged(file, lineNum);
                list.add(new WishlistItem(cols.get(0), cols.get(1)));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private List<Order> loadOrders() {
        String file = "orders.csv";
        List<String> lines = readLines(file);
        List<Order> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 7) throw damaged(file, lineNum);
                String method = cols.get(3);
                if (!method.equals("Email") && !method.equals("Pick-up") && !method.equals("Delivery")) {
                    throw damaged(file, lineNum);
                }
                double total = Double.parseDouble(cols.get(5));
                if (total < 0) throw damaged(file, lineNum);
                String status = cols.get(6);
                if (!status.equals("Processing") && !status.equals("Ready for Pick-up")
                        && !status.equals("Out for Delivery") && !status.equals("Completed")) {
                    throw damaged(file, lineNum);
                }
                list.add(new Order(cols.get(0), cols.get(1), cols.get(2), method,
                        cols.get(4), total, status));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private List<OrderItem> loadOrderItems() {
        String file = "order_items.csv";
        List<String> lines = readLines(file);
        List<OrderItem> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 6) throw damaged(file, lineNum);
                String mode = cols.get(2);
                if (!mode.equals("BUY") && !mode.equals("RENT")) throw damaged(file, lineNum);
                int rentalDays = Integer.parseInt(cols.get(3));
                if (mode.equals("BUY") && rentalDays != 0) throw damaged(file, lineNum);
                if (mode.equals("RENT") && rentalDays != 3 && rentalDays != 7 && rentalDays != 14) {
                    throw damaged(file, lineNum);
                }
                int quantity = Integer.parseInt(cols.get(4));
                if (quantity < 1) throw damaged(file, lineNum);
                double lineTotal = Double.parseDouble(cols.get(5));
                if (lineTotal < 0) throw damaged(file, lineNum);
                list.add(new OrderItem(cols.get(0), cols.get(1), mode, rentalDays, quantity, lineTotal));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private List<Rental> loadRentals() {
        String file = "rentals.csv";
        List<String> lines = readLines(file);
        List<Rental> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 8) throw damaged(file, lineNum);
                String status = cols.get(7);
                if (!status.equals("Active") && !status.equals("Overdue") && !status.equals("Returned")) {
                    throw damaged(file, lineNum);
                }
                list.add(new Rental(cols.get(0), cols.get(1), cols.get(2), cols.get(3),
                        cols.get(4), cols.get(5), cols.get(6), status));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private List<Transaction> loadTransactions() {
        String file = "transactions.csv";
        List<String> lines = readLines(file);
        List<Transaction> list = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int lineNum = i + 1;
            try {
                List<String> cols = CsvUtil.parseLine(lines.get(i));
                if (cols.size() != 7) throw damaged(file, lineNum);
                String type = cols.get(3);
                if (!type.equals("TOP_UP") && !type.equals("PURCHASE") && !type.equals("RENTAL")) {
                    throw damaged(file, lineNum);
                }
                double amount = Double.parseDouble(cols.get(4));
                double balanceAfter = Double.parseDouble(cols.get(5));
                if (amount <= 0 || balanceAfter < 0) throw damaged(file, lineNum);
                list.add(new Transaction(cols.get(0), cols.get(1), cols.get(2), type,
                        amount, balanceAfter, cols.get(6)));
            } catch (SystemException e) {
                throw e;
            } catch (Exception e) {
                throw damaged(file, lineNum);
            }
        }
        return list;
    }

    private void writeLines(String filename, List<String> lines) {
        Path target = Paths.get(DATA_DIR, filename);
        Path temp = Paths.get(DATA_DIR, filename + ".tmp");
        String content = String.join("\n", lines) + "\n";
        try {
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write data file: " + filename, e);
        }
    }

    public void saveUsers() {
        List<String> lines = new ArrayList<>();
        lines.add("user_id,username,password,full_name,email,role,wallet_balance,status");
        for (User u : users) {
            lines.add(CsvUtil.toLine(
                    u.userId, u.username, u.password, u.fullName, u.email,
                    u.role, CsvUtil.formatDecimal(u.walletBalance), u.status
            ));
        }
        writeLines("users.csv", lines);
    }

    public void saveGames() {
        List<String> lines = new ArrayList<>();
        lines.add("game_id,title,format,price,is_rentable,rental_fee_3,rental_fee_7,rental_fee_14,stock,status");
        for (Game g : games) {
            lines.add(CsvUtil.toLine(
                    g.gameId, g.title, g.format, CsvUtil.formatDecimal(g.price),
                    String.valueOf(g.isRentable), CsvUtil.formatDecimal(g.rentalFee3),
                    CsvUtil.formatDecimal(g.rentalFee7), CsvUtil.formatDecimal(g.rentalFee14),
                    String.valueOf(g.stock), g.status
            ));
        }
        writeLines("games.csv", lines);
    }

    public void saveCart() {
        List<String> lines = new ArrayList<>();
        lines.add("user_id,game_id,mode,rental_days,quantity");
        for (CartItem c : cart) {
            lines.add(CsvUtil.toLine(
                    c.userId, c.gameId, c.mode,
                    String.valueOf(c.rentalDays), String.valueOf(c.quantity)
            ));
        }
        writeLines("cart.csv", lines);
    }

    public void saveWishlist() {
        List<String> lines = new ArrayList<>();
        lines.add("user_id,game_id");
        for (WishlistItem w : wishlist) {
            lines.add(CsvUtil.toLine(w.userId, w.gameId));
        }
        writeLines("wishlist.csv", lines);
    }

    public void saveOrders() {
        List<String> lines = new ArrayList<>();
        lines.add("order_id,user_id,order_date,delivery_method,delivery_address,total,status");
        for (Order o : orders) {
            lines.add(CsvUtil.toLine(
                    o.orderId, o.userId, o.orderDate, o.deliveryMethod,
                    o.deliveryAddress, CsvUtil.formatDecimal(o.total), o.status
            ));
        }
        writeLines("orders.csv", lines);
    }

    public void saveOrderItems() {
        List<String> lines = new ArrayList<>();
        lines.add("order_id,game_id,mode,rental_days,quantity,line_total");
        for (OrderItem oi : orderItems) {
            lines.add(CsvUtil.toLine(
                    oi.orderId, oi.gameId, oi.mode,
                    String.valueOf(oi.rentalDays), String.valueOf(oi.quantity),
                    CsvUtil.formatDecimal(oi.lineTotal)
            ));
        }
        writeLines("order_items.csv", lines);
    }

    public void saveRentals() {
        List<String> lines = new ArrayList<>();
        lines.add("rental_id,order_id,user_id,game_id,start_date,due_date,return_date,status");
        for (Rental r : rentals) {
            lines.add(CsvUtil.toLine(
                    r.rentalId, r.orderId, r.userId, r.gameId,
                    r.startDate, r.dueDate, r.returnDate, r.status
            ));
        }
        writeLines("rentals.csv", lines);
    }

    public void saveTransactions() {
        List<String> lines = new ArrayList<>();
        lines.add("transaction_id,user_id,date,type,amount,balance_after,order_id");
        for (Transaction t : transactions) {
            lines.add(CsvUtil.toLine(
                    t.transactionId, t.userId, t.date, t.type,
                    CsvUtil.formatDecimal(t.amount), CsvUtil.formatDecimal(t.balanceAfter), t.orderId
            ));
        }
        writeLines("transactions.csv", lines);
    }
}